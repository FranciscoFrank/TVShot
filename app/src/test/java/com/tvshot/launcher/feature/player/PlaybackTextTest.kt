package com.tvshot.launcher.feature.player

import androidx.media3.common.PlaybackException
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

    @Test fun channels() {
        assertEquals("5.1", channelsLabel(6))
        assertEquals("2.0", channelsLabel(2))
        assertEquals(null, channelsLabel(0))
        assertEquals("3 к.", channelsLabel(3))
    }

    @Test fun metaFull() = assertEquals("Відео · 1080p · HEVC · 5.1", videoMeta("Відео", 1080, "video/hevc", 6))
    @Test fun metaSkipsUnknown() = assertEquals("Відео · H.264", videoMeta("Відео", 0, "video/avc", 0))
    @Test fun metaEmpty() = assertEquals("", videoMeta(null, 0, null, 0))

    @Test fun trackLabelUsesLanguageName() {
        assertEquals("Українська", trackLabel("uk", 1, Locale("uk")))
    }

    @Test fun trackLabelFallsBackToNumber() {
        assertEquals("Доріжка 2", trackLabel(null, 2, Locale("uk")))
        assertEquals("Доріжка 3", trackLabel("und", 3, Locale("uk")))
    }

    @Test fun audioValueJoins() {
        assertEquals("Українська · 5.1", audioValue("Українська", 6))
        assertEquals("Доріжка 1", audioValue("Доріжка 1", 0))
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
        assertEquals("Не вдалося відтворити файл.", generic)
    }

    @Test fun sampleRates() {
        assertEquals("44,1 кГц", sampleRateLabel(44_100))
        assertEquals("48 кГц", sampleRateLabel(48_000))
        assertEquals(null, sampleRateLabel(0))
    }

    @Test fun audioMeta() {
        assertEquals("FLAC · 44,1 кГц · 4 з 12", audioTechMeta("FLAC", 44_100, 4, 12))
        assertEquals("MP3 · 1 з 3", audioTechMeta("MP3", 0, 1, 3))
        assertEquals("2 з 5", audioTechMeta("", 0, 2, 5))
    }

    @Test fun miniSubtitleUsesFolderAndCodec() {
        assertEquals("Музика · FLAC", miniSubtitle("Музика", "FLAC · 44,1 кГц · 4 з 12"))
        assertEquals("MP3", miniSubtitle("", "MP3 · 1 з 3"))
    }
}
