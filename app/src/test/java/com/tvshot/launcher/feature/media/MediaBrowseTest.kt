package com.tvshot.launcher.feature.media

import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.media.MediaEntry
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.data.media.MediaType
import com.tvshot.launcher.core.data.media.PlaybackRecord
import com.tvshot.launcher.core.data.media.PositionBook
import com.tvshot.launcher.core.system.storage.StoragePermissionState
import com.tvshot.launcher.core.system.storage.StorageVolume
import com.tvshot.launcher.core.system.storage.VolumeKind
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaBrowseTest {
    private val root = "/storage/ABCD"

    @Test fun backFromNestedFolderGoesUpAndRemembersFocus() {
        val s = MediaNavState("usb", "$root/Фільми/2025")
        val r = MediaNav.back(s, root)
        assertFalse(r.leave)
        assertEquals("$root/Фільми", r.state.path)
        assertEquals("$root/Фільми/2025", r.state.focusPath)
    }

    @Test fun backFromVolumeRootGoesToSourcesThenLeaves() {
        val atRoot = MediaNavState("usb", root)
        val r1 = MediaNav.back(atRoot, root)
        assertFalse(r1.leave)
        assertNull(r1.state.sourceId)
        assertTrue(MediaNav.back(r1.state, null).leave)
    }

    @Test fun openFolderClearsFocusPath() {
        val s = MediaNav.openFolder(MediaNavState("usb", root, focusPath = "x"), "$root/A")
        assertEquals("$root/A", s.path)
        assertNull(s.focusPath)
    }

    @Test fun reconcileDropsMissingSource() {
        val s = MediaNavState("usb", root)
        assertEquals(MediaNavState(), MediaNav.reconcile(s, setOf("internal")))
        assertEquals(s, MediaNav.reconcile(s, setOf("usb")))
    }

    private fun entry(name: String, dir: Boolean = false, type: MediaType = MediaType.Other, size: Long = 0, unsupported: Boolean = false) =
        MediaEntry(name, "$root/$name", dir, size, 0L, type, unsupported)

    private val usb = StorageVolume("usb", File(root), VolumeKind.Usb, null, 32L shl 30, 10L shl 30)
    private fun model(listing: MediaListing, filter: MediaFilter = MediaFilter.All, permission: StoragePermissionState = StoragePermissionState.Granted) =
        MediaModel(
            volumes = listOf(usb),
            nav = MediaNavState("usb", root),
            listing = listing,
            filter = filter,
            permission = permission,
        )

    @Test fun mapsEntriesAndDropsOtherFiles() {
        val ui = buildMediaUiState(
            model(MediaListing.Loaded(listOf(entry("a.txt"), entry("Фільми", dir = true), entry("v.mkv", type = MediaType.Video, size = 2048)))),
        )
        assertEquals(MediaContent.Items, ui.content)
        assertEquals(listOf("Фільми", "v.mkv"), ui.items.map { it.name })
        assertEquals(MediaKind.Folder, ui.items[0].kind)
        assertEquals(sizeText(2048), ui.items[1].meta)
        assertEquals(UiText.res(R.string.media_kind_folder), ui.items[0].meta)
    }

    @Test fun heicIsMarkedUnsupported() {
        val ui = buildMediaUiState(model(MediaListing.Loaded(listOf(entry("p.heic", type = MediaType.Photo, unsupported = true)))))
        assertTrue(ui.items.single().unsupported)
        assertEquals(UiText.res(R.string.media_item_unsupported), ui.items.single().meta)
    }

    @Test fun filterEmptyMessage() {
        val ui = buildMediaUiState(model(MediaListing.Loaded(listOf(entry("v.mkv", type = MediaType.Video))), MediaFilter.Music))
        assertEquals(MediaContent.Empty, ui.content)
        assertEquals(UiText.res(R.string.media_empty_no_type), ui.emptyText)
    }

    @Test fun statesLoadingErrorPermission() {
        assertEquals(MediaContent.Loading, buildMediaUiState(model(MediaListing.Loading)).content)
        assertEquals(MediaContent.Error, buildMediaUiState(model(MediaListing.Error)).content)
        assertEquals(
            MediaContent.NeedsPermission,
            buildMediaUiState(model(MediaListing.Idle, permission = StoragePermissionState.DeniedPermanently)).content,
        )
        assertEquals(MediaContent.NoSource, buildMediaUiState(MediaModel(volumes = listOf(usb), permission = StoragePermissionState.Granted)).content)
    }

    @Test fun lowInternalSpaceWarns() {
        val internal = InternalStorage(File("/sdcard"), 4L shl 30, 400L shl 20)
        val m = MediaModel(
            internal = internal,
            nav = MediaNavState(INTERNAL_SOURCE_ID, "/sdcard"),
            listing = MediaListing.Loaded(emptyList()),
            permission = StoragePermissionState.Granted,
        )
        val ui = buildMediaUiState(m)
        assertTrue(ui.sources.single { !it.gallery }.lowSpace)
        assertTrue(ui.sources.last().gallery)
        assertEquals(UiText.res(R.string.media_warning_low_space, sizeText(400L shl 20)), ui.warning)
        val ok = buildMediaUiState(m.copy(internal = internal.copy(freeBytes = 2L shl 30)))
        assertFalse(ok.sources.single { !it.gallery }.lowSpace)
        assertNull(ok.warning)
    }

    @Test fun breadcrumbsUseVolumeNameAndFilter() {
        val ui = buildMediaUiState(
            model(MediaListing.Loaded(emptyList()), MediaFilter.Video).copy(nav = MediaNavState("usb", "$root/Фільми")),
        )
        assertEquals(
            listOf(UiText.Raw("USB-накопичувач"), UiText.Raw("Фільми"), UiText.res(R.string.media_filter_video)),
            ui.breadcrumbs,
        )
    }

    @Test fun sortCyclesThroughAllOrders() {
        var s = SortOrder.DateDesc
        repeat(SortOrder.entries.size) { s = s.next() }
        assertEquals(SortOrder.DateDesc, s)
    }

    @Test fun videoCardShowsSavedProgressOnlyWhileFileUnchanged() {
        val book = PositionBook.Empty.with(PlaybackRecord("$root/v.mkv", 100, 0L, 40_000, 100_000, 1))
        fun items(size: Long) = buildMediaUiState(
            model(MediaListing.Loaded(listOf(entry("v.mkv", type = MediaType.Video, size = size)))).copy(positions = book),
        ).items
        assertEquals(0.4f, items(100).single().progress!!, 0.0001f)
        assertNull(items(101).single().progress)
    }
}
