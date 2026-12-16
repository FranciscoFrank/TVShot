package com.tvshot.launcher.feature.media

import com.tvshot.launcher.feature.player.sampleRateLabel
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaDetailsFormatTest {
    private fun raw(vararg parts: String): UiText? = when (parts.size) {
        2 -> UiText.res(R.string.media_meta_join2, UiText.Raw(parts[0]), UiText.Raw(parts[1]))
        else -> UiText.res(R.string.media_meta_join3, UiText.Raw(parts[0]), UiText.Raw(parts[1]), UiText.Raw(parts[2]))
    }

    @Test
    fun videoShowsResolutionCodecAndDuration() {
        assertEquals(raw("1920×1080", "H.264", "1:02:03"), MediaDetailsFormat.video(1920, 1080, "H.264", 3_723_000))
        assertEquals(raw("1280×720", "4:05"), MediaDetailsFormat.video(1280, 720, null, 245_000))
        assertNull(MediaDetailsFormat.video(0, 0, null, 0))
    }

    @Test
    fun audioShowsDurationCodecAndRate() {
        assertEquals(
            UiText.res(R.string.media_meta_join3, UiText.Raw("4:39"), UiText.Raw("MP3"), sampleRateLabel(48_000)!!),
            MediaDetailsFormat.audio("MP3", 48_000, 279_000),
        )
        assertEquals(
            UiText.res(R.string.media_meta_join2, UiText.Raw("FLAC"), sampleRateLabel(44_100)!!),
            MediaDetailsFormat.audio("FLAC", 44_100, 0),
        )
    }

    @Test
    fun photoShowsResolutionAndSize() {
        val size = sizeText(2_516_582)
        assertEquals(UiText.res(R.string.media_meta_join2, UiText.Raw("4000×3000"), size), MediaDetailsFormat.photo(4000, 3000, size))
        assertEquals(size, MediaDetailsFormat.photo(-1, -1, size))
    }
}
