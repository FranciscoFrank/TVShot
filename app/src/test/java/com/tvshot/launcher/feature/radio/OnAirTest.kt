package com.tvshot.launcher.feature.radio

import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnAirTest {
    private val roks = """[{"stime":"14:28:59","time":"14:28","singer":"Rock-Weekend: Iron Butterfly","song":"In-A-Gadda-Da-Vida","artist_id":0,"video":"","cover":""},
        {"stime":"14:25:47","singer":"Deep Purple","song":"Soldier of Fortune","artist_id":37,"video":"uhvrvsiQqbI"}]"""
    private val hit = """[{"stime":"14:22:47","singer":"Хіт FM","song":"Тільки хіти!","song_id":"0","singer_id":0},
        {"stime":"14:19:20","singer":"Lady Gaga","song":"Abracadabra","song_id":3436,"singer_id":"1549"},
        {"stime":"14:15:46","singer":"Без Обмежень","song":"Дим"}]"""

    @Test
    fun parsesMixedIdTypesAndKeepsOrder() {
        val e = TavrMedia.parse(hit)
        assertEquals(3, e.size)
        assertEquals(TrackEntry("14:19:20", "Lady Gaga", "Abracadabra"), e[1])
        assertEquals("14:19", e[1].time)
    }

    @Test
    fun garbageParsesToEmpty() {
        assertTrue(TavrMedia.parse("<html>404</html>").isEmpty())
        assertTrue(TavrMedia.parse("{}").isEmpty())
        assertTrue(TavrMedia.parse("[1,\"x\",{\"singer\":\"a\"}]").isEmpty())
    }

    @Test
    fun trackStateTakesFirstEntryAndRecentFollows() {
        val state = TavrMedia.onAir(TavrMedia.parse(roks), "Radio ROKS")!!
        assertEquals("In-A-Gadda-Da-Vida", state.current?.song)
        assertFalse(state.isStationBreak)
        assertEquals(listOf("Soldier of Fortune"), state.recent.map { it.song })
    }

    @Test
    fun jingleBecomesStationBreakAndIsExcludedFromRecent() {
        val state = TavrMedia.onAir(TavrMedia.parse(hit), "Хіт FM")!!
        assertTrue(state.isStationBreak)
        assertNull(state.current)
        assertEquals(listOf("Abracadabra", "Дим"), state.recent.map { it.song })
    }

    @Test
    fun jingleInTheMiddleIsSkippedFromRecent() {
        val state = TavrMedia.onAir(TavrMedia.parse(hit.replace("Lady Gaga", "хіт fm")), "Хіт FM")!!
        assertEquals(listOf("Дим"), state.recent.map { it.song })
    }

    @Test
    fun knownStationSingersAreJingles() {
        val kiss = TrackEntry("14:17:03", "The Best Dance Radio", "KISSFM")
        assertTrue(TavrMedia.isStationBreak(kiss, "Kiss FM"))
        assertTrue(TavrMedia.isStationBreak(TrackEntry("1:00:00", "", "x"), "Kiss FM"))
        assertFalse(TavrMedia.isStationBreak(TrackEntry("1:00:00", "Osman", "Back"), "Kiss FM"))
    }

    @Test
    fun emptyResponseIsNoData() {
        assertNull(TavrMedia.onAir(emptyList(), "Хіт FM"))
    }

    @Test
    fun failuresHideTrackAfterThreeInARowAndResetOnSuccess() {
        var f = 0
        repeat(2) { f = TavrMedia.nextFailures(f, false) }
        assertFalse(TavrMedia.shouldHide(f))
        f = TavrMedia.nextFailures(f, false)
        assertTrue(TavrMedia.shouldHide(f))
        assertEquals(0, TavrMedia.nextFailures(f, true))
    }

    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun elapsedFromStartTime() {
        val now = 14 * 3_600_000L + 30 * 60_000L + 41_000L // 14:30:41 UTC
        assertEquals(102, TavrMedia.elapsedSeconds("14:28:59", now, utc))
        assertEquals(0, TavrMedia.elapsedSeconds("14:30:41", now, utc))
    }

    @Test
    fun elapsedCrossesMidnight() {
        val now = 2 * 60_000L // 00:02:00
        assertEquals(180, TavrMedia.elapsedSeconds("23:59:00", now, utc))
    }

    @Test
    fun elapsedRejectsBadOrStaleTimes() {
        val now = 12 * 3_600_000L
        assertNull(TavrMedia.elapsedSeconds("xx:yy", now, utc))
        assertNull(TavrMedia.elapsedSeconds("25:00:00", now, utc))
        assertNull(TavrMedia.elapsedSeconds("10:00:00", now, utc))
    }

    @Test
    fun elapsedUsesTheGivenZone() {
        val kyiv = TimeZone.getTimeZone("Europe/Kiev")
        val nowUtc = java.util.Calendar.getInstance(utc).apply { clear(); set(2026, java.util.Calendar.DECEMBER, 12, 12, 30, 0) }.timeInMillis // 14:30 Kyiv (winter)
        assertEquals(60, TavrMedia.elapsedSeconds("14:29:00", nowUtc, kyiv))
    }

    @Test
    fun formatsElapsed() {
        assertEquals("1:42", TavrMedia.formatElapsed(102))
        assertEquals("0:05", TavrMedia.formatElapsed(5))
        assertEquals("1:01:01", TavrMedia.formatElapsed(3661))
    }

    @Test
    fun builtInStationsHaveChannelsAndCustomOnesDoNot() {
        assertTrue(RadioStations.all.all { it.channel != null })
        assertNull(CustomStations.station("Lux").channel)
        assertEquals("https://o.tavr.media/hit", TavrMedia.url("hit"))
    }
}
