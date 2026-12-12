package com.tvshot.launcher.feature.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaDetailsFormatTest {
    @Test
    fun videoShowsResolutionCodecAndDuration() {
        assertEquals("1920×1080 · H.264 · 1:02:03", MediaDetailsFormat.video(1920, 1080, "H.264", 3_723_000))
        assertEquals("1280×720 · 4:05", MediaDetailsFormat.video(1280, 720, null, 245_000))
        assertNull(MediaDetailsFormat.video(0, 0, null, 0))
    }

    @Test
    fun audioShowsDurationCodecAndRate() {
        assertEquals("4:39 · MP3 · 48 кГц", MediaDetailsFormat.audio("MP3", 48_000, 279_000))
        assertEquals("FLAC · 44,1 кГц", MediaDetailsFormat.audio("FLAC", 44_100, 0))
    }

    @Test
    fun photoShowsResolutionAndSize() {
        assertEquals("4000×3000 · 2,4 МБ", MediaDetailsFormat.photo(4000, 3000, "2,4 МБ"))
        assertEquals("2,4 МБ", MediaDetailsFormat.photo(-1, -1, "2,4 МБ"))
    }
}
