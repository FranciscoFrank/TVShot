package com.tvshot.launcher.feature.radio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomStationsTest {
    private val builtIn = RadioStations.all

    @Test
    fun validKeysAreTrimmedAndAccepted() {
        assertEquals(StationKeyResult.Valid("Radio_1-x"), CustomStations.validate("  Radio_1-x ", builtIn))
        assertEquals(StationKeyResult.Valid("Lux"), CustomStations.validate("https://tavr.tvstitch.com/Lux/", builtIn))
    }

    @Test
    fun badKeysAreRejected() {
        listOf("", "  ", "a", "дві", "has space", "a/b", "x".repeat(41), "a?b=1").forEach {
            assertTrue(it, CustomStations.validate(it, builtIn) is StationKeyResult.Invalid)
        }
    }

    @Test
    fun duplicatesAreRejectedIgnoringCase() {
        assertTrue(CustomStations.validate("hitfm", builtIn) is StationKeyResult.Invalid)
        val own = listOf(CustomStations.station("Lux"))
        assertTrue(CustomStations.validate("LUX", builtIn + own) is StationKeyResult.Invalid)
    }

    @Test
    fun monogramFromKey() {
        assertEquals("Hi", CustomStations.monogram("HitFM"))
        assertEquals("Lu", CustomStations.monogram("lux"))
        assertEquals("1a", CustomStations.monogram("1A"))
        assertEquals("_-", CustomStations.monogram("_-"))
    }

    @Test
    fun codecRoundTripDropsGarbageAndDuplicates() {
        val list = listOf(CustomStations.station("Lux"), CustomStations.station("Jazz_2"))
        assertEquals(list, CustomStations.decode(CustomStations.encode(list)))
        assertEquals(listOf("Lux"), CustomStations.decode("Lux\n\nbad key\nlux\n x").map { it.slug })
        assertTrue(CustomStations.decode(null).isEmpty())
        assertTrue(CustomStations.station("Lux").custom)
        assertEquals("https://tavr.tvstitch.com/Lux", CustomStations.station("Lux").url)
    }

    @Test
    fun audioResponseDetection() {
        assertTrue(CustomStations.isAudioResponse(200, "audio/mpeg"))
        assertTrue(CustomStations.isAudioResponse(200, "Audio/AAC"))
        assertFalse(CustomStations.isAudioResponse(200, "text/html"))
        assertFalse(CustomStations.isAudioResponse(200, null))
        assertFalse(CustomStations.isAudioResponse(400, "audio/mpeg"))
    }

    @Test
    fun navigationOverCombinedList() {
        val all = builtIn + CustomStations.station("Lux")
        assertEquals(all.first(), nextIn(all, "Lux"))
        assertEquals("Lux", previousIn(all, all.first().slug).slug)
        assertEquals(all.size - 1, indexIn(all, "Lux"))
    }
}
