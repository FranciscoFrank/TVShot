package com.tvshot.launcher.feature.settings

import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.backup.BackupDocument
import com.tvshot.launcher.core.data.backup.BackupFileRef
import com.tvshot.launcher.core.data.backup.BackupMerge
import com.tvshot.launcher.core.data.backup.BackupParseResult
import com.tvshot.launcher.core.data.backup.ExportResult
import com.tvshot.launcher.core.data.backup.treeLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.tvshot.launcher.core.i18n.asString

/** Усе, що VM віддає екрану «Резервна копія» (LN-16). */
data class BackupState(
    val status: ExportStatus = ExportStatus.Idle,
    /** Підпис вибраної папки на флешці або `null`. */
    val folder: String? = null,
    val hasUsb: Boolean = false,
    val files: List<BackupFile> = emptyList(),
    val changes: List<BackupChange> = emptyList(),
    val message: BackupMessage? = null,
    /** Треба відкрити системний вибір папки (споживається [BackupViewModel.pickLaunched]). */
    val pickRequested: Boolean = false,
)

private data class Local(
    val status: ExportStatus = ExportStatus.Idle,
    val selectedId: String? = null,
    val changes: List<BackupChange> = emptyList(),
    val pending: BackupDocument? = null,
    val message: BackupMessage? = null,
    val pickRequested: Boolean = false,
    /** Після вибору папки одразу зберегти копію («Зберегти»), а не лише змінити папку. */
    val exportAfterPick: Boolean = false,
)

private data class Sources(val hasUsb: Boolean, val tree: String?, val files: List<BackupFileRef>)

/** Експорт на флешку (SAF) й імпорт із переглядом змін. Блокуюче виконується в репозиторії на IO. */
@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModel(private val graph: AppGraph) : ViewModel() {
    private val repo = graph.backupRepository
    private val local = MutableStateFlow(Local())
    private val refresh = MutableStateFlow(0)

    // Холодний потік: приймач USB працює, лише поки екран збирає стан (WhileSubscribed).
    private val sources: StateFlow<Sources> = combine(graph.storageMonitor.volumes(), repo.tree, refresh) { v, t, _ -> v to t }
        .mapLatest { (volumes, tree) ->
            Sources(volumes.isNotEmpty(), tree, repo.list(tree, volumes.map { it.root }))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Sources(false, null, emptyList()))

    val state: StateFlow<BackupState> = combine(sources, local) { src, l ->
        BackupState(
            status = if (l.status == ExportStatus.Idle && !src.hasUsb && src.tree == null) ExportStatus.NoUsb else l.status,
            folder = src.tree?.let { treeLabel(DocumentsContract.getTreeDocumentId(it.toUri())).asString(graph.resources) },
            hasUsb = src.hasUsb,
            files = src.files.map { BackupFile(it.id, it.name, it.modifiedMillis, it.id == l.selectedId) },
            changes = l.changes,
            message = l.message,
            pickRequested = l.pickRequested,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BackupState())

    /** OK на «Зберегти»: у вибрану папку; без неї: вибір папки (є флешка) або `Download`. */
    fun export() {
        if (local.value.status == ExportStatus.Exporting) return
        viewModelScope.launch {
            val tree = repo.tree.first()
            val usb = withContext(Dispatchers.IO) { graph.storageMonitor.snapshot().isNotEmpty() }
            when {
                tree != null -> runExport(tree)
                usb -> local.update { it.copy(status = ExportStatus.Picking, pickRequested = true, exportAfterPick = true) }
                else -> runExport(null)
            }
        }
    }

    /** «Інша папка»: завжди відкриває вибір і лише змінює папку, без експорту. */
    fun changeFolder() {
        local.update { it.copy(status = ExportStatus.Picking, pickRequested = true, exportAfterPick = false) }
    }

    fun pickLaunched() = local.update { it.copy(pickRequested = false) }

    /** Результат вибору: `null` = скасовано. */
    fun onFolderPicked(uri: Uri?) {
        if (uri == null) {
            local.update { it.copy(status = ExportStatus.Idle) }
            return
        }
        viewModelScope.launch {
            try {
                repo.saveTree(uri)
            } catch (e: SecurityException) {
                local.update { it.copy(status = ExportStatus.Error("Не вдалося запам'ятати доступ до папки. Спробуйте обрати її ще раз.")) }
                return@launch
            }
            if (local.value.exportAfterPick) {
                runExport(uri.toString())
            } else {
                local.update { it.copy(status = ExportStatus.Idle) }
                refresh.update { it + 1 }
            }
        }
    }

    /** На приставці немає системного вибору папок: зберігаємо в `Download`. */
    fun onPickerUnavailable() {
        viewModelScope.launch { runExport(null) }
    }

    private suspend fun runExport(tree: String?) {
        local.update { it.copy(status = ExportStatus.Exporting, pickRequested = false) }
        val status = when (val r = repo.export(tree)) {
            is ExportResult.Saved -> ExportStatus.Done(r.where.asString(graph.resources), r.name)
            is ExportResult.Failed -> ExportStatus.Error(r.reason.asString(graph.resources))
        }
        local.update { it.copy(status = status) }
        refresh.update { it + 1 }
    }

    fun selectFile(id: String) {
        val ref = sources.value.files.firstOrNull { it.id == id } ?: return
        local.update { it.copy(selectedId = id, changes = emptyList(), pending = null, message = null) }
        viewModelScope.launch {
            val msg: BackupMessage?
            var changes = emptyList<BackupChange>()
            var pending: BackupDocument? = null
            when (val r = repo.read(ref)) {
                BackupParseResult.Invalid ->
                    msg = BackupMessage("Цей файл не схожий на копію TV-Shot або пошкоджений.", isError = true)
                is BackupParseResult.TooNew ->
                    msg = BackupMessage(
                        "Копію створено новішою версією TV-Shot (схема ${r.major}). Оновіть лаунчер, щоб її відновити.",
                        isError = true,
                    )
                is BackupParseResult.Ok -> {
                    val installed = graph.appRepository.apps.value.map { it.packageName }.toSet()
                    val incoming = BackupMerge.sanitize(r.document, installed.takeIf { it.isNotEmpty() })
                    val current = BackupMerge.sanitize(repo.snapshot(), null)
                    changes = BackupPreview.build(current, incoming)
                    if (changes.isEmpty()) {
                        msg = BackupMessage("У цій копії нічого не відрізняється від поточних налаштувань.", isError = false)
                    } else {
                        msg = null
                        pending = incoming
                    }
                }
            }
            local.update { if (it.selectedId == id) it.copy(changes = changes, pending = pending, message = msg) else it }
        }
    }

    fun apply() {
        val doc = local.value.pending ?: return
        viewModelScope.launch {
            repo.apply(doc)
            local.update {
                it.copy(
                    selectedId = null, changes = emptyList(), pending = null,
                    message = BackupMessage("Налаштування відновлено.", isError = false),
                )
            }
        }
    }

    fun cancel() = local.update { it.copy(selectedId = null, changes = emptyList(), pending = null, message = null) }

    companion object {
        fun factory(graph: AppGraph): ViewModelProvider.Factory = viewModelFactory {
            initializer { BackupViewModel(graph) }
        }
    }
}
