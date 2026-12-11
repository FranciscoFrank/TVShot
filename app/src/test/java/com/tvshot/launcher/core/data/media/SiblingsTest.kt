package com.tvshot.launcher.core.data.media

import org.junit.Assert.assertEquals
import org.junit.Test

class SiblingsTest {
    private fun e(name: String, type: MediaType, dir: Boolean = false, unsupported: Boolean = false) =
        MediaEntry(name, "/m/$name", dir, 1, 1, type, unsupported)

    private val all = listOf(
        e("Серія 10.mp4", MediaType.Video),
        e("Серія 2.mp4", MediaType.Video),
        e("track.mp3", MediaType.Music),
        e("Папка", MediaType.Other, dir = true),
        e("a.heic", MediaType.Photo, unsupported = true),
        e("b.jpg", MediaType.Photo),
    )

    @Test fun filtersByTypeAndSortsNaturally() {
        val r = siblingsOfType(all, MediaType.Video, "/m/Серія 10.mp4")
        assertEquals(listOf("Серія 2.mp4", "Серія 10.mp4"), r.entries.map { it.name })
        assertEquals(1, r.index)
    }

    @Test fun skipsUnsupportedPhotos() {
        assertEquals(listOf("b.jpg"), siblingsOfType(all, MediaType.Photo, "/m/b.jpg").entries.map { it.name })
    }

    @Test fun missingOpenedPathGivesZero() {
        assertEquals(0, siblingsOfType(all, MediaType.Music, "/m/none.mp3").index)
    }

    @Test fun followsBrowserSortOrder() {
        val songs = listOf(
            MediaEntry("Okean Elzy.mp3", "/m/o.mp3", false, 1, 100, MediaType.Music),
            MediaEntry("ВІЙ.mp3", "/m/v.mp3", false, 1, 200, MediaType.Music),
        )
        val r = siblingsOfType(songs, MediaType.Music, "/m/v.mp3", EntrySort.DateDesc)
        assertEquals(listOf("ВІЙ.mp3", "Okean Elzy.mp3"), r.entries.map { it.name })
        assertEquals(0, r.index)
    }
}
