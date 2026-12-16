package com.tvshot.launcher.core.data.media

import com.tvshot.launcher.core.i18n.TestDateNames
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GalleryLogicTest {
    private val utc = ZoneOffset.UTC

    private fun at(y: Int, m: Int, d: Int) = LocalDateTime.of(y, m, d, 12, 0).toInstant(utc).toEpochMilli()

    private fun photo(name: String, ms: Long) = GalleryPhoto(MediaEntry(name, "/u/$name", false, 1, 0, MediaType.Photo), ms)

    @Test
    fun parsesExifDates() {
        assertEquals(LocalDateTime.of(2026, 12, 3, 18, 41, 7).toInstant(utc).toEpochMilli(), GalleryLogic.parseExifDate("2026:12:03 18:41:07", utc))
        assertNull(GalleryLogic.parseExifDate("0000:00:00 00:00:00", utc))
        assertNull(GalleryLogic.parseExifDate("", utc))
        assertNull(GalleryLogic.parseExifDate(null, utc))
    }

    @Test
    fun groupsByMonthNewestFirst() {
        val sections = GalleryLogic.sections(
            listOf(photo("a", at(2026, 11, 2)), photo("b", at(2026, 12, 1)), photo("c", at(2026, 12, 20)), photo("d", at(2025, 1, 5))),
            utc,
        )
        assertEquals(listOf("Грудень 2026", "Листопад 2026", "Січень 2025"), sections.map { TestDateNames.uk.monthYear(it.month, it.year) })
        assertEquals(listOf("c", "b"), sections.first().photos.map { it.name })
    }

    @Test
    fun skipsServiceFolders() {
        assertTrue(GalleryLogic.skipDir(".thumbnails"))
        assertTrue(GalleryLogic.skipDir("Android"))
        assertTrue(GalleryLogic.skipDir("LOST.DIR"))
        assertFalse(GalleryLogic.skipDir("DCIM"))
    }
}
