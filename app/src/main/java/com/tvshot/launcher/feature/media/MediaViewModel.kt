package com.tvshot.launcher.feature.media

import android.os.Environment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.feature.player.PdfLogic
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.media.ContinueWatching
import com.tvshot.launcher.core.data.media.EntrySort
import com.tvshot.launcher.core.data.media.FileNames
import com.tvshot.launcher.core.data.media.FileOpControl
import com.tvshot.launcher.core.data.media.FileOpException
import com.tvshot.launcher.core.data.media.FileOperations
import com.tvshot.launcher.core.data.media.JavaFileOperations
import com.tvshot.launcher.core.data.media.GalleryLogic
import com.tvshot.launcher.core.data.media.GalleryPlaylist
import com.tvshot.launcher.core.data.media.GalleryScanner
import com.tvshot.launcher.core.data.media.MediaBrowser
import com.tvshot.launcher.core.data.media.PositionBook
import com.tvshot.launcher.core.system.StorageReader
import com.tvshot.launcher.core.system.storage.StorageMonitor
import com.tvshot.launcher.core.system.storage.StoragePermissionState
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Файл, який треба відкрити у плеєрі. */
/** [gallery]: ◀/▶ у переглядачі йдуть по всій галереї ([GalleryPlaylist]), а не по папці. */
data class MediaOpenTarget(
    val kind: MediaKind,
    val path: String,
    val sort: EntrySort = EntrySort.NameAsc,
    val gallery: Boolean = false,
)

/**
 * Браузер медіа: томи (збираються лише в [observeVolumes], тобто на STARTED), лінива листинг
 * однієї папки, фільтр, сортування, навігація всередині тому.
 */
class MediaViewModel(
    private val storage: StorageMonitor,
    private val browser: MediaBrowser,
    private val internalRoot: File,
    private val positions: Flow<PositionBook> = emptyFlow(),
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val ops: FileOperations = JavaFileOperations(),
    private val sortMemory: SortMemory = SortMemory.None,
) : ViewModel() {
    private val model = MutableStateFlow(MediaModel())

    init {
        // Порядок за замовчуванням з «Медіа і плеєр» (LN-33.6); до відповіді DataStore — типовий.
        viewModelScope.launch {
            val sort = sortMemory.initial() ?: return@launch
            model.update { it.copy(sort = sort) }
        }
    }
    private var listJob: Job? = null
    private var awaitingFirstVolumes = true
    private var preferredSourceId: String? = null

    /** Відкрито файл у плеєрі: наступний [open] — це повернення з плеєра, а не новий вхід. */
    private var returningFromPlayer = false

    val state: StateFlow<MediaUiState> = model
        .map(::buildMediaUiState)
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, buildMediaUiState(MediaModel()))

    /**
     * Новий вхід у Медіа: починаємо з рівня «Накопичувачі», відкриється [preferredSourceId]
     * (флешка з тоста), інакше перший знімний том.
     */
    fun open(preferredSourceId: String? = null) {
        if (returningFromPlayer && preferredSourceId == null) {
            // Після плеєра лишаємося в тій самій папці з тим самим фільтром і сортуванням,
            // а фокус повертається на картку відкритого файлу (CLAUDE.md §5).
            returningFromPlayer = false
            model.update { it.copy(focusTick = it.focusTick + 1) }
            return
        }
        returningFromPlayer = false
        listJob?.cancel()
        awaitingFirstVolumes = true
        this.preferredSourceId = preferredSourceId
        model.update {
            MediaModel(
                volumes = it.volumes,
                internal = it.internal,
                permission = it.permission,
                fileOps = FileOpsModel(advanced = it.fileOps.advanced),
            )
        }
    }

    /** Збирати в `repeatOnLifecycle(STARTED)`. */
    suspend fun observeVolumes() = coroutineScope {
        // Позиції перегляду теж лише поки екран видимий; після плеєра вони читаються заново.
        launch {
            positions.collect { book ->
                model.update { it.copy(positions = book) }
                refreshContinue()
            }
        }
        refreshInternal()
        // Галерею не переобходимо після переглядача: обхід усіх томів довгий.
        val current = model.value
        if (current.nav.path != null && current.listing !is MediaListing.Gallery) reload()
        storage.volumes().collect { volumes ->
            refreshInternal()
            browser.retainRoots(volumes.map { it.root } + internalRoot)
            model.update { it.copy(volumes = volumes) }
            // Вставили чи вийняли флешку: «Продовжити» перебирається заново.
            refreshContinue()
            val m = model.value
            val reconciled = MediaNav.reconcile(m.nav, m.sourceIds())
            if (reconciled != m.nav) {
                listJob?.cancel()
                model.update { it.copy(nav = reconciled, listing = MediaListing.Idle, focusTick = it.focusTick + 1) }
            }
            if (awaitingFirstVolumes) {
                awaitingFirstVolumes = false
                (volumes.firstOrNull { it.id == preferredSourceId } ?: volumes.firstOrNull())
                    ?.let { selectSource(it.id) }
            }
        }
    }

    /** Незавершені відео, файли яких на місці; диск читається з IO (LN-10.4). */
    private suspend fun refreshContinue() {
        val records = model.value.positions.all()
        val picked = withContext(io) {
            ContinueWatching.pick(records) { path ->
                File(path).takeIf { it.isFile }?.let { ContinueWatching.FileStat(it.length(), it.lastModified()) }
            }
        }
        model.update { it.copy(continueRecords = picked) }
    }

    private suspend fun refreshInternal() {
        val stats = withContext(io) { StorageReader.read(internalRoot) }
        model.update { it.copy(internal = stats?.let { s -> InternalStorage(internalRoot, s.totalBytes, s.freeBytes) }) }
    }

    fun setPermission(permission: StoragePermissionState) {
        val was = model.value.permission
        model.update { it.copy(permission = permission) }
        if (permission == StoragePermissionState.Granted && was != permission) reload()
    }

    fun selectSource(id: String) {
        val root = model.value.rootPathOf(id) ?: return
        model.update { it.copy(nav = MediaNav.openSource(id, root), notice = null) }
        reload()
    }

    fun setFilter(filter: MediaFilter) = model.update { it.copy(filter = filter) }

    fun nextSort() {
        model.update { it.copy(sort = it.sort.next()) }
        val sort = model.value.sort
        viewModelScope.launch { sortMemory.remember(sort) }
    }

    /** Папка відкривається всередині; для файлу повертає, що відкрити. HEIC лише пояснює. */
    fun onItem(path: String): MediaOpenTarget? {
        val m = model.value
        (m.listing as? MediaListing.Gallery)?.let { return openGalleryPhoto(it, path) }
        val entry = (m.listing as? MediaListing.Loaded)?.entries?.firstOrNull { it.path == path } ?: return null
        if (entry.isDirectory) {
            model.update { it.copy(nav = MediaNav.openFolder(it.nav, path), focusTick = it.focusTick + 1, notice = null) }
            reload()
            return null
        }
        if (entry.unsupported) {
            model.update { it.copy(notice = UiText.res(R.string.media_notice_heic)) }
            return null
        }
        val kind = entry.toKind() ?: return null
        if (kind == MediaKind.File && !PdfLogic.isPdf(path)) {
            // Інший застосунок чи встановлювач: після повернення фокус стане на цей файл.
            model.update { it.copy(nav = it.nav.copy(focusPath = path), notice = null) }
            return MediaOpenTarget(kind, path)
        }
        returningFromPlayer = true
        model.update { it.copy(nav = it.nav.copy(focusPath = path)) }
        return MediaOpenTarget(kind, path, m.sort.toEntrySort())
    }

    private fun openGalleryPhoto(listing: MediaListing.Gallery, path: String): MediaOpenTarget? {
        val photos = listing.sections.flatMap { it.photos }
        if (photos.none { it.path == path }) return null
        GalleryPlaylist.paths = photos.map { it.path }
        returningFromPlayer = true
        model.update { it.copy(nav = it.nav.copy(focusPath = path)) }
        return MediaOpenTarget(MediaKind.Photo, path, gallery = true)
    }

    /** Картка «Продовжити перегляд»: відео відкривається з позиції, папка лишається тією ж. */
    fun onContinue(path: String): MediaOpenTarget? {
        val record = model.value.continueRecords.firstOrNull { it.path == path } ?: return null
        returningFromPlayer = true
        model.update { it.copy(nav = it.nav.copy(focusPath = CONTINUE_FOCUS_PREFIX + record.path)) }
        return MediaOpenTarget(MediaKind.Video, record.path)
    }

    /** Пояснення під сіткою (не вдалося відкрити файл тощо). */
    fun showNotice(text: UiText) = model.update { it.copy(notice = text) }

    /** Повертає `true`, якщо треба вийти з Медіа. */
    fun onBack(): Boolean {
        val m = model.value
        val result = MediaNav.back(m.nav, m.rootPathOf(m.nav.sourceId))
        if (result.leave) return true
        if (m.nav.sourceId == GALLERY_SOURCE_ID && result.state.sourceId != GALLERY_SOURCE_ID) GalleryPlaylist.paths = emptyList()
        model.update {
            it.copy(
                nav = result.state,
                focusTick = it.focusTick + 1,
                notice = null,
                listing = if (result.state.path == null) MediaListing.Idle else it.listing,
            )
        }
        if (result.state.path == null) listJob?.cancel() else reload()
        return false
    }

    private fun reload() {
        listJob?.cancel()
        val m = model.value
        val path = m.nav.path
        if (path == null) {
            model.update { it.copy(listing = MediaListing.Idle) }
            return
        }
        if (m.permission != StoragePermissionState.Granted) return
        model.update { it.copy(listing = MediaListing.Loading) }
        listJob = viewModelScope.launch {
            if (m.nav.sourceId == GALLERY_SOURCE_ID) {
                val roots = m.galleryRoots()
                val sections = withContext(io) { GalleryLogic.sections(GalleryScanner.scan(roots), java.time.ZoneId.systemDefault()) }
                model.update { it.copy(listing = MediaListing.Gallery(sections)) }
                return@launch
            }
            val dir = File(path)
            val readable = withContext(io) { dir.isDirectory && dir.canRead() }
            val listing = if (readable) MediaListing.Loaded(browser.list(dir)) else MediaListing.Error
            model.update { it.copy(listing = listing) }
        }
    }

    // ---- Файлові операції (LN-28.4) ----

    private var opJob: Job? = null
    private val cancelFlag = AtomicBoolean(false)

    private fun updateOps(change: (FileOpsModel) -> FileOpsModel) = model.update { it.copy(fileOps = change(it.fileOps)) }

    fun setAdvanced(advanced: Boolean) = updateOps { it.copy(advanced = advanced) }

    private fun busy() = opJob?.isActive == true

    /** Довге OK на картці: меню дій. Лише для файлів справжньої папки (не галерея). */
    fun onItemMenu(path: String) {
        val m = model.value
        if (busy() || m.fileOps.dialog != null) return
        val entry = (m.listing as? MediaListing.Loaded)?.entries?.firstOrNull { it.path == path } ?: return
        updateOps { it.copy(dialog = FileDialog.Menu(path, entry.name, FileOpsLogic.menuActions(it.advanced))) }
    }

    fun onFileAction(action: FileAction) {
        val m = model.value
        val menu = m.fileOps.dialog as? FileDialog.Menu ?: return
        if (action !in menu.actions) return
        val entry = (m.listing as? MediaListing.Loaded)?.entries?.firstOrNull { it.path == menu.path } ?: return closeDialog(menu.path)
        when (action) {
            FileAction.Copy, FileAction.Move -> {
                updateOps { it.copy(dialog = null, clip = FileClip(menu.path, menu.name, move = action == FileAction.Move)) }
                refocus(menu.path)
            }
            FileAction.Rename -> updateOps { it.copy(dialog = FileDialog.NameInput(menu.path, UiText.Raw(menu.name), entry.isDirectory)) }
            FileAction.Delete -> updateOps { it.copy(dialog = FileDialog.ConfirmDelete(menu.path, menu.name, entry.isDirectory)) }
        }
    }

    fun onNewFolder() {
        val m = model.value
        if (busy() || m.fileOps.dialog != null || m.listing !is MediaListing.Loaded || m.nav.sourceId == GALLERY_SOURCE_ID) return
        updateOps { it.copy(dialog = FileDialog.NameInput(null, UiText.res(R.string.media_new_folder_default), folder = true)) }
    }

    fun dismissDialog() {
        val d = model.value.fileOps.dialog ?: return
        if (busy()) return
        closeDialog(
            when (d) {
                is FileDialog.Menu -> d.path
                is FileDialog.ConfirmDelete -> d.path
                is FileDialog.NameInput -> d.path
            },
        )
    }

    private fun closeDialog(focusPath: String?) {
        updateOps { it.copy(dialog = null) }
        refocus(focusPath)
    }

    /** Фокус після закриття діалогу: на картці [path], інакше на першій. */
    private fun refocus(path: String?) =
        model.update { it.copy(nav = it.nav.copy(focusPath = path ?: it.nav.focusPath), focusTick = it.focusTick + 1) }

    fun cancelClip() {
        updateOps { it.copy(clip = null) }
    }

    fun cancelOperation() = cancelFlag.set(true)

    fun confirmDelete() {
        val d = model.value.fileOps.dialog as? FileDialog.ConfirmDelete ?: return
        if (!model.value.fileOps.advanced) return
        val file = File(d.path)
        val next = FileOpsLogic.neighbor(state.value.items.map { it.id }, d.path)
        startOp(UiText.res(R.string.media_op_deleting), d.name, listOfNotNull(file.parentFile), next, clearClip = model.value.fileOps.clip?.path == d.path) { control ->
            ops.delete(file, control)
            null
        }
    }

    fun paste() {
        val m = model.value
        val clip = m.fileOps.clip ?: return
        val dirPath = m.nav.path ?: return
        if (m.listing !is MediaListing.Loaded || m.nav.sourceId == GALLERY_SOURCE_ID) return
        if (clip.move && !m.fileOps.advanced) return
        val src = File(clip.path)
        val dir = File(dirPath)
        startOp(UiText.res(if (clip.move) R.string.media_op_moving else R.string.media_op_copying), clip.name, listOfNotNull(dir, src.parentFile), null, clearClip = true) { control ->
            if (clip.move) ops.move(src, dir, control) else ops.copy(src, dir, control)
        }
    }

    /** Перейменування чи нова папка: швидко, без вікна прогресу; помилка лишається в діалозі. */
    fun submitName(text: String) {
        val m = model.value
        val d = m.fileOps.dialog as? FileDialog.NameInput ?: return
        if (busy()) return
        if (d.path != null && !m.fileOps.advanced) return
        val name = text.trim()
        FileNames.validate(name)?.let { err -> return updateOps { it.copy(dialog = d.copy(error = err)) } }
        val dir = File(m.nav.path ?: return)
        opJob = viewModelScope.launch {
            val result = runCatching {
                withContext(io) { if (d.path != null) ops.rename(File(d.path), name) else ops.createFolder(dir, name) }
            }
            val failure = result.exceptionOrNull()
            if (failure is CancellationException) throw failure
            if (failure != null) {
                updateOps { it.copy(dialog = d.copy(error = messageOf(failure))) }
            } else {
                finishOp(result.getOrThrow().path, listOf(dir), notice = null, clearClip = false)
            }
        }
    }

    private fun startOp(
        title: UiText,
        name: String,
        dirs: List<File>,
        focusAfter: String?,
        clearClip: Boolean,
        work: (FileOpControl) -> File?,
    ) {
        if (busy()) return
        cancelFlag.set(false)
        updateOps { it.copy(dialog = null, progress = FileProgress(title, name)) }
        opJob = viewModelScope.launch {
            // Коротка операція не мерехтить вікном: воно з'являється, якщо триває довше за 250 мс.
            val reveal = launch {
                delay(REVEAL_MS)
                updateOps { it.copy(progress = it.progress?.copy(visible = true)) }
            }
            var lastPush = 0L
            val control = FileOpControl(
                isCancelled = { cancelFlag.get() },
                onProgress = { p ->
                    val now = System.nanoTime()
                    if (now - lastPush >= PROGRESS_INTERVAL_NS || (p.totalBytes > 0 && p.doneBytes >= p.totalBytes)) {
                        lastPush = now
                        updateOps { it.copy(progress = it.progress?.copy(currentName = p.currentName, doneBytes = p.doneBytes, totalBytes = p.totalBytes)) }
                    }
                },
            )
            val result = runCatching { withContext(io) { work(control) } }
            reveal.cancel()
            val failure = result.exceptionOrNull()
            if (failure is CancellationException) throw failure
            finishOp(
                focusPath = result.getOrNull()?.path ?: focusAfter,
                dirs = dirs,
                notice = failure?.let(::messageOf),
                clearClip = clearClip && failure == null,
            )
        }
    }

    private fun finishOp(focusPath: String?, dirs: List<File>, notice: UiText?, clearClip: Boolean) {
        dirs.forEach(browser::invalidate)
        model.update {
            it.copy(
                fileOps = it.fileOps.copy(dialog = null, progress = null, clip = if (clearClip) null else it.fileOps.clip),
                nav = it.nav.copy(focusPath = focusPath),
                notice = notice,
                focusTick = it.focusTick + 1,
            )
        }
        reload()
    }

    private fun messageOf(e: Throwable): UiText =
        (e as? FileOpException)?.text
            ?: e.message?.let { UiText.res(R.string.media_error_operation_detail, it) }
            ?: UiText.res(R.string.media_error_operation)

    override fun onCleared() {
        GalleryPlaylist.paths = emptyList()
    }

    companion object {
        private const val REVEAL_MS = 250L
        private const val PROGRESS_INTERVAL_NS = 250_000_000L

        @Suppress("DEPRECATION")
        private fun externalRoot(): File = Environment.getExternalStorageDirectory()

        fun factory(graph: AppGraph): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MediaViewModel(
                    graph.storageMonitor, graph.mediaBrowser, externalRoot(), graph.playbackPositions.book,
                    sortMemory = SettingsSortMemory(graph.mediaSettings),
                )
            }
        }
    }
}
