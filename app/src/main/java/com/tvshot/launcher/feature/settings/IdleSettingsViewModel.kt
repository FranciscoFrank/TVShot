package com.tvshot.launcher.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.media.parentWithinRoot
import com.tvshot.launcher.core.system.IdleTimeout
import com.tvshot.launcher.core.system.storage.volumeDisplayNames
import com.tvshot.launcher.core.system.storage.volumePathLabel
import com.tvshot.launcher.feature.idle.IdleSettingsState
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.core.i18n.UiText

/** Системний тайм-аут заставки: [value] `null` = ще не прочитано; [writable] = є `WRITE_SETTINGS`. */
data class TimeoutState(val value: IdleTimeout? = null, val writable: Boolean = false)

/** Налаштування заставки (LN-12.4) і вибір папки з фото (LN-12.7). Запис не блокує UI. */
class IdleSettingsViewModel(private val graph: AppGraph) : ViewModel() {
    private val store = graph.idleSettings

    val settings: StateFlow<IdleSettingsState> = store.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), IdleSettingsState())

    fun update(transform: (IdleSettingsState) -> IdleSettingsState) {
        viewModelScope.launch { store.update(transform) }
    }

    // -- «Вмикати через» (LN-12.12) ------------------------------------------------------------

    private val _timeout = MutableStateFlow(TimeoutState())

    /** Системний тайм-аут заставки; читається з IO під час відкриття екрана. */
    val timeout: StateFlow<TimeoutState> = _timeout

    init {
        viewModelScope.launch {
            _timeout.value = withContext(Dispatchers.IO) {
                TimeoutState(graph.screensaver.timeout(), graph.screensaver.canWrite())
            }
        }
    }

    /** Записує тайм-аут. Повертає через [onDenied], якщо дозволу немає: тоді відкриваємо систему. */
    fun setTimeout(value: IdleTimeout, onDenied: () -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { graph.screensaver.setTimeout(value) }
            if (ok) _timeout.value = TimeoutState(value, writable = true) else onDenied()
        }
    }

    // -- вибір папки --------------------------------------------------------------------------

    private val _picker = MutableStateFlow<FolderPickerState?>(null)

    /** `null` = вибір папки закрито. */
    val picker: StateFlow<FolderPickerState?> = _picker

    private var rootPath: String? = null
    private var pickerJob: Job? = null

    fun openPicker() {
        rootPath = null
        showVolumes()
    }

    fun openFolder(path: String) {
        if (rootPath == null) rootPath = path
        showFolder(path)
    }

    /** Back: вгору, на «Накопичувачі», далі закриття. Повертає `true`, якщо вибір папки був відкритий. */
    fun pickerBack(): Boolean {
        val current = _picker.value ?: return false
        val path = current.currentPath
        val root = rootPath
        when {
            path == null -> _picker.value = null
            root == null -> showVolumes(focusPath = path)
            else -> {
                // Фокус стає на папку, з якої вийшли, а не на перший рядок.
                val parent = parentWithinRoot(root, path)
                if (parent == null) {
                    rootPath = null
                    showVolumes(focusPath = path)
                } else {
                    showFolder(parent, focusPath = path)
                }
            }
        }
        return true
    }

    fun choosePickedFolder() {
        val path = _picker.value?.currentPath ?: return
        _picker.value = null
        update { it.copy(photoFolder = path) }
    }

    /** Перечитати поточний каталог (наприклад, після видачі дозволу). */
    fun reloadPicker() {
        val p = _picker.value ?: return
        val path = p.currentPath
        if (path == null) showVolumes() else showFolder(path)
    }

    /** Корінь тому → людська назва («USB-накопичувач»), щоб не показувати UUID у шляху (LN-12.10). */
    private var rootNames: Map<String, UiText> = emptyMap()

    private fun showVolumes(focusPath: String? = null) {
        pickerJob?.cancel()
        _picker.value = FolderPickerState(loading = true)
        pickerJob = viewModelScope.launch {
            val volumes = withContext(Dispatchers.IO) { graph.storageMonitor.snapshot() }
            val names = volumeDisplayNames(volumes)
            rootNames = volumes.zip(names) { v, name -> v.root.path to name }.toMap()
            val rows = volumes.zip(names) { v, name -> FolderRow(name.asString(graph.resources), "", v.root.path) }
            _picker.value = FolderPickerState(rows = rows, focusPath = focusPath)
        }
    }

    private fun showFolder(path: String, focusPath: String? = null) {
        pickerJob?.cancel()
        val label = volumePathLabel(path, rootNames).asString(graph.resources)
        _picker.value = FolderPickerState(currentPath = path, currentLabel = label, loading = true)
        pickerJob = viewModelScope.launch {
            val rows = graph.mediaBrowser.list(File(path))
                .filter { it.isDirectory }
                .sortedBy { it.name.lowercase() }
                .map { FolderRow(it.name, "", it.path) }
            _picker.value = FolderPickerState(currentPath = path, currentLabel = label, rows = rows, focusPath = focusPath)
        }
    }

    companion object {
        fun factory(graph: AppGraph): ViewModelProvider.Factory = viewModelFactory {
            initializer { IdleSettingsViewModel(graph) }
        }
    }
}
