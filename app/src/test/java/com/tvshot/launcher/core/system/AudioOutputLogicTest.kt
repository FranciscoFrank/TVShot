package com.tvshot.launcher.core.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText

class AudioOutputLogicTest {
    @Test fun modeParsing() {
        assertEquals(DigitalOutput.Pcm, AudioOutputLogic.parseMode("0\n"))
        assertEquals(DigitalOutput.Hdmi, AudioOutputLogic.parseMode(" 2 "))
        assertNull(AudioOutputLogic.parseMode("9"))
        assertNull(AudioOutputLogic.parseMode(null))
        assertNull(AudioOutputLogic.parseMode("x"))
    }

    @Test fun capsFromBox() {
        val text = "CodingType MaxChannels SamplingFreq SampleSize\nPCM, 2 ch, 32/44.1/48 kHz,  16/20/24 bit\n"
        val caps = AudioOutputLogic.parseCaps(text)
        assertEquals(listOf(AudioCap("PCM", 2)), caps)
        assertEquals("PCM 2.0", UkText.of(AudioOutputLogic.capsLabel(caps)))
    }

    @Test fun capsMultiple() {
        val caps = AudioOutputLogic.parseCaps("Dolby Digital, 6 ch, 48 kHz\nPCM, 8 ch, 48 kHz")
        assertEquals("Dolby Digital 5.1 · PCM 7.1", UkText.of(AudioOutputLogic.capsLabel(caps)))
    }

    @Test fun capsEmpty() {
        assertNull(AudioOutputLogic.capsLabel(AudioOutputLogic.parseCaps("")))
        assertNull(AudioOutputLogic.capsLabel(AudioOutputLogic.parseCaps(null)))
    }

    @Test fun segments() {
        assertEquals(0, AudioOutputLogic.segmentOf(DigitalOutput.Pcm))
        assertEquals(0, AudioOutputLogic.segmentOf(null))
        assertEquals(1, AudioOutputLogic.segmentOf(DigitalOutput.Hdmi))
        assertEquals(1, AudioOutputLogic.segmentOf(DigitalOutput.Spdif))
    }

    @Test fun percent() {
        assertEquals(0, AudioOutputLogic.percent(0, 15))
        assertEquals(73, AudioOutputLogic.percent(11, 15))
        assertEquals(100, AudioOutputLogic.percent(15, 15))
        assertEquals(0, AudioOutputLogic.percent(3, 0))
    }

    @Test fun sampleRate() {
        assertEquals("48 кГц", UkText.of(AudioOutputLogic.sampleRate(48000)))
        assertEquals("44,1 кГц", UkText.of(AudioOutputLogic.sampleRate(44100)))
        assertNull(AudioOutputLogic.sampleRate(0))
        assertNull(AudioOutputLogic.sampleRate(null))
    }
}
