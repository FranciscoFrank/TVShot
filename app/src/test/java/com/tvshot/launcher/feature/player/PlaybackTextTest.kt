package com.tvshot.launcher.feature.player

import androidx.media3.common.PlaybackException
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PlaybackTextTest {
    @Test fun titleStripsExtension() = assertEquals("Відпустка 2025", titleFromFileName("Відпустка 2025.mkv"))
    @Test fun titleKeepsDotFiles() = assertEquals(".hidden", titleFromFileName(".hidden"))
    @Test fun titleKeepsInnerDots() = assertEquals("a.b", titleFromFileName("a.b.mp4"))

    @Test fun codecs() {
        assertEquals("HEVC", codecLabel("video/hevc"))
        assertEquals("H.264", codecLabel("video/avc"))
        assertEquals("VP9", codecLabel("video/x-vnd.on2.vp9"))
        assertEquals(null, codecLabel("video/unknown"))
        assertEquals(null, codecLabel(null))
    }

    private fun join(vararg parts: UiText): UiText = parts.reduce { a, b -> UiText.res(R.string.player_meta_join, a, b) }
    private fun raw(vararg parts: String): UiText = join(*parts.map { UiText.Raw(it) }.toTypedArray())

    @Test fun channels() {
        assertEquals(UiText.Raw("5.1"), channelsLabel(6))
        assertEquals(UiText.Raw("2.0"), channelsLabel(2))
        assertEquals(null, channelsLabel(0))
        assertEquals(UiText.res(R.string.player_channels_other, 3), channelsLabel(3))
    }

    @Test fun metaFull() = assertEquals(raw("Відео", "1080p", "HEVC", "5.1"), videoMeta(UiText.Raw("Відео"), 1080, "video/hevc", 6))
    @Test fun metaSkipsUnknown() = assertEquals(raw("Відео", "H.264"), videoMeta(UiText.Raw("Відео"), 0, "video/avc", 0))
    @Test fun metaEmpty() = assertEquals(UiText.Empty, videoMeta(null, 0, null, 0))

    @Test fun trackLabelUsesLanguageName() {
        assertEquals(UiText.Raw("Українська"), trackLabel("uk", 1, Locale("uk")))
    }

    @Test fun trackLabelFallsBackToNumber() {
        assertEquals(UiText.res(R.string.player_track_fallback, 2), trackLabel(null, 2, Locale("uk")))
        assertEquals(UiText.res(R.string.player_track_fallback, 3), trackLabel("und", 3, Locale("uk")))
    }

    @Test fun audioValueJoins() {
        assertEquals(raw("Українська", "5.1"), audioValue(UiText.Raw("Українська"), 6))
        assertEquals(UiText.Raw("Доріжка 1"), audioValue(UiText.Raw("Доріжка 1"), 0))
    }

    @Test fun cycle() {
        assertEquals(1, cycleIndex(0, 3))
        assertEquals(0, cycleIndex(2, 3))
        assertEquals(0, cycleIndex(0, 0))
    }

    @Test fun errorMessagesAreFriendlyAndDistinct() {
        val missing = playbackErrorMessage(PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND)
        val decoder = playbackErrorMessage(PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED)
        val generic = playbackErrorMessage(PlaybackException.ERROR_CODE_UNSPECIFIED)
        assertNotEquals(missing, decoder)
        assertNotEquals(decoder, generic)
        assertEquals(UiText.res(R.string.player_error_generic), generic)
    }

    @Test fun sampleRates() {
        assertEquals(UiText.res(R.string.player_sample_rate_tenths, 44.1), sampleRateLabel(44_100))
        assertEquals(UiText.res(R.string.player_sample_rate_whole, 48), sampleRateLabel(48_000))
        assertEquals(null, sampleRateLabel(0))
    }

    @Test fun audioMeta() {
        val number = { n: Int, total: Int -> UiText.res(R.string.player_track_number, n, total) }
        assertEquals(
            join(UiText.Raw("FLAC"), sampleRateLabel(44_100)!!, number(4, 12)),
            audioTechMeta("FLAC", 44_100, 4, 12),
        )
        assertEquals(join(UiText.Raw("MP3"), number(1, 3)), audioTechMeta("MP3", 0, 1, 3))
        assertEquals(number(2, 5), audioTechMeta("", 0, 2, 5))
    }

    @Test fun miniSubtitleUsesFolderAndCodec() {
        assertEquals(raw("Музика", "FLAC"), miniSubtitle(UiText.Raw("Музика"), "FLAC"))
        assertEquals(UiText.Raw("MP3"), miniSubtitle(UiText.Empty, "MP3"))
        assertEquals(UiText.Raw("Музика"), miniSubtitle(UiText.Raw("Музика"), ""))
    }
}
