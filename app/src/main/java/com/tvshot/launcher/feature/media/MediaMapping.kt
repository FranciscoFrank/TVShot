package com.tvshot.launcher.feature.media

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.feature.player.PdfLogic
import com.tvshot.launcher.core.data.media.EntrySort
import com.tvshot.launcher.core.data.media.GallerySection
import com.tvshot.launcher.core.data.media.MediaEntry
import com.tvshot.launcher.core.data.media.MediaType
import com.tvshot.launcher.core.data.media.PlaybackRecord
import com.tvshot.launcher.core.data.media.PositionBook
import com.tvshot.launcher.core.data.media.TypeFilter
import com.tvshot.launcher.core.data.media.filterEntries
import com.tvshot.launcher.core.data.media.relativeSegments
import com.tvshot.launcher.core.data.media.sortEntries
import com.tvshot.launcher.core.system.storage.StoragePermissionState
import com.tvshot.launcher.core.system.storage.StorageVolume
import com.tvshot.launcher.core.system.storage.VolumeKind
import com.tvshot.launcher.core.system.storage.isLowSpace
import com.tvshot.launcher.core.system.storage.volumeDisplayNames
import java.io.File

const val INTERNAL_SOURCE_ID = "internal"

/** «Усі фото» (LN-28.2): не том, а зріз фото з усіх томів; шлях дорівнює id. */
const val GALLERY_SOURCE_ID = "gallery"

/** Внутрішня пам'ять: корінь `getExternalStorageDirectory` і її місце. */
data class InternalStorage(val root: File, val totalBytes: Long, val freeBytes: Long)

sealed interface MediaListing {
    data object Idle : MediaListing
    data object Loading : MediaListing
    data class Loaded(val entries: List<MediaEntry>) : MediaListing
    /** Галерея: фото з усіх томів, групи за місяцем зйомки (LN-28.2). */
    data class Gallery(val sections: List<GallerySection>) : MediaListing
    data object Error : MediaListing
}

/** Усе, з чого збирається [MediaUiState]; змінюється лише у ViewModel. */
data class MediaModel(
    val volumes: List<StorageVolume> = emptyList(),
    val internal: InternalStorage? = null,
    val nav: MediaNavState = MediaNavState(),
    val filter: MediaFilter = MediaFilter.All,
    val sort: SortOrder = SortOrder.DateDesc,
    val listing: MediaListing = MediaListing.Idle,
    val permission: StoragePermissionState = StoragePermissionState.NotAsked,
    val focusTick: Int = 0,
    val notice: UiText? = null,
    /** Позиції перегляду для смужок на картках відео (LN-10.3). */
    val positions: PositionBook = PositionBook.Empty,
    /** «Продовжити перегляд»: незавершені відео, файли яких на місці (LN-10.4). */
    val continueRecords: List<PlaybackRecord> = emptyList(),
    /** Файлові операції: діалог, буфер, прогрес (LN-28.4). */
    val fileOps: FileOpsModel = FileOpsModel(),
)

internal fun MediaFilter.toTypeFilter(): TypeFilter = when (this) {
    MediaFilter.All -> TypeFilter.All
    MediaFilter.Video -> TypeFilter.Video
    MediaFilter.Music -> TypeFilter.Music
    MediaFilter.Photo -> TypeFilter.Photo
    MediaFilter.Files -> TypeFilter.All
}

internal fun SortOrder.toEntrySort(): EntrySort = when (this) {
    SortOrder.DateDesc -> EntrySort.DateDesc
    SortOrder.DateAsc -> EntrySort.DateAsc
    SortOrder.NameAsc -> EntrySort.NameAsc
    SortOrder.NameDesc -> EntrySort.NameDesc
    SortOrder.SizeDesc -> EntrySort.SizeDesc
    SortOrder.SizeAsc -> EntrySort.SizeAsc
}

internal fun MediaEntry.toKind(): MediaKind? = when {
    isDirectory -> MediaKind.Folder
    else -> when (type) {
        MediaType.Video -> MediaKind.Video
        MediaType.Music -> MediaKind.Audio
        MediaType.Photo -> MediaKind.Photo
        MediaType.Other -> MediaKind.File
    }
}

/**
 * Картка: id = шлях. Файли не медіа-типів (`Other`) видно лише з [allFiles] (фільтр «Файли»), крім PDF;
 * там у підписі ще й дата зміни.
 */
internal fun MediaEntry.toItem(positions: PositionBook = PositionBook.Empty, allFiles: Boolean = false): MediaItem? {
    val kind = toKind() ?: return null
    // PDF показує власний переглядач (LN-32), тож у «Усе» він поряд із медіа, а не лише у «Файлах».
    val viewable = kind == MediaKind.File && PdfLogic.isPdf(name)
    if (kind == MediaKind.File && !allFiles && !viewable) return null
    val meta = when {
        isDirectory -> UiText.res(R.string.media_kind_folder)
        allFiles || viewable -> sizeText(sizeBytes)
        unsupported -> UiText.res(R.string.media_item_unsupported)
        else -> sizeText(sizeBytes)
    }
    val dateMs = if (!isDirectory && (allFiles || viewable)) modifiedMs else 0L
    val progress = if (kind == MediaKind.Video) positions.progressFor(path, sizeBytes, modifiedMs) else null
    return MediaItem(id = path, name = name, meta = meta, kind = kind, metaDateMs = dateMs, progress = progress, unsupported = unsupported)
}

internal fun MediaModel.rootPathOf(sourceId: String?): String? = when (sourceId) {
    null -> null
    INTERNAL_SOURCE_ID -> internal?.root?.path
    GALLERY_SOURCE_ID -> GALLERY_SOURCE_ID.takeIf { hasStorage() }
    else -> volumes.firstOrNull { it.id == sourceId }?.root?.path
}

internal fun MediaModel.hasStorage(): Boolean = volumes.isNotEmpty() || internal != null

internal fun MediaModel.sourceIds(): Set<String> =
    volumes.map { it.id }.toSet() + listOfNotNull(internal?.let { INTERNAL_SOURCE_ID }, GALLERY_SOURCE_ID.takeIf { hasStorage() })

/** Корені, які обходить галерея: усі томи й внутрішня пам'ять. */
internal fun MediaModel.galleryRoots(): List<File> = volumes.map { it.root } + listOfNotNull(internal?.root)

private fun volumeSource(v: StorageVolume, name: String) = MediaSource(
    id = v.id,
    mono = UiText.Raw(if (v.kind == VolumeKind.Sd) "SD" else "USB"),
    usb = v.kind == VolumeKind.Usb,
    name = UiText.Raw(name),
    meta = storageMeta(v.totalBytes, v.freeBytes),
    usedFraction = usedFraction(v.totalBytes, v.freeBytes),
    removable = true,
)

internal fun MediaModel.sources(): List<MediaSource> {
    val out = volumes.zip(volumeDisplayNames(volumes)) { v, name -> volumeSource(v, name) }.toMutableList()
    internal?.let {
        val low = isLowSpace(it.freeBytes)
        out += MediaSource(
            id = INTERNAL_SOURCE_ID,
            mono = UiText.res(R.string.media_source_internal_mono),
            usb = false,
            name = UiText.res(R.string.media_source_internal),
            meta = if (low) UiText.res(R.string.media_storage_low_meta, sizeText(it.freeBytes)) else storageMeta(it.totalBytes, it.freeBytes),
            usedFraction = usedFraction(it.totalBytes, it.freeBytes),
            lowSpace = low,
        )
    }
    if (out.isNotEmpty()) {
        out += MediaSource(
            id = GALLERY_SOURCE_ID,
            mono = UiText.Empty,
            usb = false,
            name = UiText.res(R.string.media_source_gallery),
            meta = UiText.res(R.string.media_source_gallery_meta),
            gallery = true,
        )
    }
    return out
}

fun buildMediaUiState(m: MediaModel): MediaUiState {
    val sources = m.sources()
    val selected = sources.firstOrNull { it.id == m.nav.sourceId }
    val root = m.rootPathOf(m.nav.sourceId)
    val gallery = m.nav.sourceId == GALLERY_SOURCE_ID
    val breadcrumbs = if (selected == null || root == null || m.nav.path == null) {
        listOf(UiText.res(R.string.media_breadcrumb_sources))
    } else if (gallery) {
        listOf(selected.name)
    } else {
        buildBreadcrumbs(selected.name, relativeSegments(root, m.nav.path), m.filter)
    }
    var items = emptyList<MediaItem>()
    var sections = emptyList<GalleryUiSection>()
    var warning: UiText? = m.notice
    var emptyText = UiText.res(R.string.media_empty_default)
    val content = when {
        m.permission != StoragePermissionState.Granted -> MediaContent.NeedsPermission
        selected == null -> {
            emptyText = UiText.res(if (sources.isEmpty()) R.string.media_empty_no_sources else R.string.media_empty_pick_source)
            MediaContent.NoSource
        }
        else -> when (val l = m.listing) {
            MediaListing.Idle, MediaListing.Loading -> MediaContent.Loading
            MediaListing.Error -> MediaContent.Error
            is MediaListing.Loaded -> {
                val shown = sortEntries(filterEntries(l.entries, m.filter.toTypeFilter()), m.sort.toEntrySort())
                items = shown.mapNotNull { it.toItem(m.positions, allFiles = m.filter == MediaFilter.Files) }
                if (items.isEmpty()) {
                    if (m.filter != MediaFilter.All && l.entries.any { it.toItem(allFiles = true) != null }) emptyText = UiText.res(R.string.media_empty_no_type)
                    MediaContent.Empty
                } else MediaContent.Items
            }
            is MediaListing.Gallery -> {
                sections = l.sections.map { s -> GalleryUiSection(s.year, s.month, s.photos.mapNotNull { it.toItem() }) }
                items = sections.flatMap { it.items }
                emptyText = UiText.res(R.string.media_empty_no_photos)
                if (items.isEmpty()) MediaContent.Empty else MediaContent.Items
            }
        }
    }
    if (warning == null && selected?.lowSpace == true) {
        warning = UiText.res(R.string.media_warning_low_space, sizeText(m.internal?.freeBytes ?: 0L))
    }
    // Рядок «Продовжити» лише в корені накопичувача і там, де видно відео.
    val atRoot = root != null && m.nav.path == root && !gallery
    val continueItems = if (content == MediaContent.Items && atRoot && (m.filter == MediaFilter.All || m.filter == MediaFilter.Video)) {
        m.continueRecords.mapNotNull { r ->
            MediaEntry(File(r.path).name, r.path, false, r.sizeBytes, r.modifiedMs, MediaType.Video).toItem(m.positions)
        }
    } else {
        emptyList()
    }
    return MediaUiState(
        sources = sources,
        selectedSourceId = selected?.id.orEmpty(),
        network = emptyList(),
        filter = m.filter,
        breadcrumbs = breadcrumbs,
        summary = when {
            content != MediaContent.Items -> UiText.Empty
            gallery -> UiText.plural(R.plurals.media_gallery_summary, items.size)
            else -> itemsSummary(items.size, m.sort)
        },
        items = items,
        emptyText = emptyText,
        content = content,
        sort = m.sort,
        permission = m.permission,
        warning = warning,
        focusItemId = m.nav.focusPath,
        focusTick = m.focusTick,
        continueItems = continueItems,
        gallerySections = sections,
        fileOps = buildFileOpsUi(m, gallery),
    )
}

private fun buildFileOpsUi(m: MediaModel, gallery: Boolean): FileOpsUi {
    val inFolder = !gallery && m.permission == StoragePermissionState.Granted && m.listing is MediaListing.Loaded
    return FileOpsUi(
        dialog = m.fileOps.dialog,
        clip = m.fileOps.clip,
        canPaste = inFolder && m.fileOps.clip != null,
        canCreateFolder = inFolder,
        progress = m.fileOps.progress?.takeIf { it.visible },
    )
}
