package com.tvshot.launcher.feature.radio

import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioLogicTest {
    @Test
    fun stationsHaveUniqueSlugsAndHttpsUrls() {
        val all = RadioStations.all
        assertEquals(all.size, all.map { it.slug }.toSet().size)
        assertTrue(all.all { it.url == "https://tavr.tvstitch.com/${it.slug}" })
        assertTrue(all.all { it.name.isNotBlank() && it.genre.isNotBlank() && it.mono.isNotBlank() })
        assertEquals(setOf("HitFM", "RadioRelax", "KissFM", "NasheRadio", "RadioBayraktar", "RadioJazz", "MelodiaFM"), all.map { it.slug }.toSet())
    }

    @Test
    fun nextAndPreviousWrapAround() {
        val first = RadioStations.all.first()
        val last = RadioStations.all.last()
        assertEquals(first, RadioStations.next(last.slug))
        assertEquals(last, RadioStations.previous(first.slug))
        assertEquals(RadioStations.all[1], RadioStations.next(first.slug))
        assertNotEquals(first, RadioStations.next(first.slug))
    }

    @Test
    fun unknownSlugFallsBackToFirst() {
        assertEquals(0, RadioStations.indexOf("nope"))
        assertEquals(0, RadioStations.indexOf(null))
        assertNull(RadioStations.bySlug("nope"))
    }

    @Test
    fun phaseMapping() {
        assertEquals(RadioPhase.Error, radioPhase(true, Player.STATE_READY, true))
        assertEquals(RadioPhase.Paused, radioPhase(false, Player.STATE_READY, false))
        assertEquals(RadioPhase.Playing, radioPhase(false, Player.STATE_READY, true))
        assertEquals(RadioPhase.Loading, radioPhase(false, Player.STATE_BUFFERING, true))
        assertEquals(RadioPhase.Loading, radioPhase(false, Player.STATE_IDLE, true))
    }

    @Test
    fun icyTitleCleanup() {
        assertNull(cleanIcyTitle(null))
        assertNull(cleanIcyTitle("   "))
        assertNull(cleanIcyTitle("-"))
        assertNull(cleanIcyTitle(" - "))
        assertNull(cleanIcyTitle("null"))
        assertEquals("Океан Ельзи - Обійми", cleanIcyTitle("  Океан Ельзи - Обійми "))
        assertEquals("Song", cleanIcyTitle("'Song'"))
        assertNull(cleanIcyTitle("Kiss FM", "Kiss FM"))
        assertEquals("Ранкове шоу", cleanIcyTitle("Ранкове шоу", "Kiss FM"))
    }

    @Test
    fun errorMessagesDistinguishNetwork() {
        val net = radioErrorMessage(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)
        assertEquals(net, radioErrorMessage(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT))
        assertNotEquals(net, radioErrorMessage(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS))
        assertNotEquals(net, radioErrorMessage(PlaybackException.ERROR_CODE_UNSPECIFIED))
    }

    @Test
    fun cardSubtitle() {
        val a = RadioStations.all[0]
        val b = RadioStations.all[1]
        assertEquals("в ефірі", stationCardSubtitle(a, a, RadioPhase.Playing))
        assertEquals(a.genre, stationCardSubtitle(a, a, RadioPhase.Paused))
        assertEquals(b.genre, stationCardSubtitle(b, a, RadioPhase.Playing))
        assertEquals(a.genre, stationCardSubtitle(a, null, null))
    }

    @Test
    fun headlineAndLabels() {
        assertEquals("Океан Ельзи - Обійми", radioHeadline(RadioPhase.Playing, "Океан Ельзи - Обійми"))
        assertEquals("Пряма трансляція", radioHeadline(RadioPhase.Playing, null))
        assertEquals("Підключення…", radioHeadline(RadioPhase.Loading, "ignored"))
        assertEquals("Пауза", radioHeadline(RadioPhase.Paused, "ignored"))
        assertEquals("НАЖИВО", radioBadge(RadioPhase.Playing))
        assertEquals("ПОМИЛКА", radioBadge(RadioPhase.Error))
        assertEquals("Спробувати знову", radioPlayLabel(RadioPhase.Error))
        assertEquals("Пауза", radioPlayLabel(RadioPhase.Playing))
        assertEquals("Слухати", radioPlayLabel(null))
    }
}
