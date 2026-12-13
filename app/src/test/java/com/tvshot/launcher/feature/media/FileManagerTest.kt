package com.tvshot.launcher.feature.media

import com.tvshot.launcher.core.data.media.MediaEntry
import com.tvshot.launcher.core.data.media.MediaType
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
        assertTrue(item.meta.startsWith("2"))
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
            MediaItem("a", "a.mp4", "", MediaKind.Video),
            MediaItem("b", "b.pdf", "", MediaKind.File),
        )
        assertEquals(2, filterItems(items, MediaFilter.Files).size)
        assertEquals(listOf("a"), filterItems(items, MediaFilter.All).map { it.id })
    }

    @Test
    fun metaHasSizeAndDate() {
        val ms = LocalDate.of(2026, 12, 3).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        assertEquals("2 КБ · 03.12.2026", FileOpenLogic.fileMeta("2 КБ", ms, ZoneOffset.UTC))
        assertEquals("2 КБ", FileOpenLogic.fileMeta("2 КБ", 0, ZoneOffset.UTC))
    }

    @Test
    fun apkIsDetectedCaseInsensitively() {
        assertTrue(FileOpenLogic.isApk(apk.name))
        assertEquals(FileOpenLogic.APK_MIME, FileOpenLogic.knownMime(apk.name))
        assertNull(FileOpenLogic.knownMime("photo.raw"))
    }
}
