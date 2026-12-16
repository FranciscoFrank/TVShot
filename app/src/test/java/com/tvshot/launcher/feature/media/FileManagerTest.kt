package com.tvshot.launcher.feature.media

import com.tvshot.launcher.core.data.media.MediaEntry
import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.media.MediaType
import com.tvshot.launcher.core.i18n.TestDateNames
import com.tvshot.launcher.core.i18n.UiText
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FileManagerTest {
    private val apk = MediaEntry("SmartTube.APK", "/u/SmartTube.APK", false, 2048, 0, MediaType.Other)
    private val pdf = MediaEntry("Курсова.pdf", "/u/Курсова.pdf", false, 2048, 0, MediaType.Other)

    @Test
    fun pdfShowsInAllFilterBecauseItHasOwnViewer() {
        val item = pdf.toItem()!!
        assertEquals(MediaKind.File, item.kind)
        assertEquals(sizeText(2048), item.meta)
        assertEquals(0L, item.metaDateMs)
    }

    @Test
    fun otherFilesShowOnlyWithFilesFilter() {
        assertNull(apk.toItem())
        val item = apk.toItem(allFiles = true)!!
        assertEquals(MediaKind.File, item.kind)
        assertFalse(MediaFilter.All.accepts(MediaKind.File))
        assertTrue(MediaFilter.Files.accepts(MediaKind.File))
        assertTrue(MediaFilter.Files.accepts(MediaKind.Video))
    }

    @Test
    fun filesFilterKeepsEverythingAndAllDropsFiles() {
        val items = listOf(
            MediaItem("a", "a.mp4", UiText.Empty, MediaKind.Video),
            MediaItem("b", "b.pdf", UiText.Empty, MediaKind.File),
        )
        assertEquals(2, filterItems(items, MediaFilter.Files).size)
        assertEquals(listOf("a"), filterItems(items, MediaFilter.All).map { it.id })
    }

    @Test
    fun metaKeepsModifiedDateForFilesFilter() {
        val dated = MediaEntry("a.apk", "/u/a.apk", false, 2048, 1_000L, MediaType.Other)
        val item = dated.toItem(allFiles = true)!!
        assertEquals(sizeText(2048), item.meta)
        assertEquals(1_000L, item.metaDateMs)
        assertEquals(0L, dated.copy(modifiedMs = 0).toItem(allFiles = true)!!.metaDateMs)
    }

    @Test
    fun modifiedLabelFollowsTheLanguage() {
        val ms = LocalDate.of(2026, 12, 3).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        assertEquals("03.12.2026", FileOpenLogic.modifiedLabel(ms, TestDateNames.uk, ZoneOffset.UTC))
        assertEquals("12/03/2026", FileOpenLogic.modifiedLabel(ms, TestDateNames.en, ZoneOffset.UTC))
        assertNull(FileOpenLogic.modifiedLabel(0, TestDateNames.uk, ZoneOffset.UTC))
    }

    @Test
    fun apkIsDetectedCaseInsensitively() {
        assertTrue(FileOpenLogic.isApk(apk.name))
        assertEquals(FileOpenLogic.APK_MIME, FileOpenLogic.knownMime(apk.name))
        assertNull(FileOpenLogic.knownMime("photo.raw"))
    }
}
