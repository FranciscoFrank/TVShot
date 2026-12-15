package com.tvshot.launcher.core.system

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SeasonTest {
    private fun on(y: Int, m: Int, d: Int) = seasonFor(LocalDate.of(y, m, d))

    @Test
    fun winterRunsFromDecemberFirstToLastDayOfFebruary() {
        assertEquals(Season.None, on(2026, 11, 30))
        assertEquals(Season.Winter, on(2026, 12, 1))
        assertEquals(Season.Winter, on(2026, 12, 31))
        assertEquals(Season.Winter, on(2027, 1, 1))
        assertEquals(Season.Winter, on(2027, 2, 28))
        assertEquals(Season.None, on(2027, 3, 1))
    }

    @Test
    fun leapYearFebruaryTwentyNinthIsStillWinter() {
        assertEquals(Season.Winter, on(2028, 2, 29))
        assertEquals(Season.None, on(2028, 3, 1))
        // 2027 не високосний: 28 лютого останній день, 1 березня вже ні.
        assertEquals(Season.Winter, on(2027, 2, 28))
        assertEquals(Season.None, on(2027, 3, 1))
    }

    @Test
    fun halloweenIsOctober25ThroughNovember1() {
        assertEquals(Season.None, on(2026, 10, 24))
        assertEquals(Season.Halloween, on(2026, 10, 25))
        assertEquals(Season.Halloween, on(2026, 10, 31))
        assertEquals(Season.Halloween, on(2026, 11, 1))
        assertEquals(Season.None, on(2026, 11, 2))
    }

    @Test
    fun summerIsJuneThroughAugust() {
        assertEquals(Season.None, on(2026, 5, 31))
        assertEquals(Season.Summer, on(2026, 6, 1))
        assertEquals(Season.Summer, on(2026, 7, 15))
        assertEquals(Season.Summer, on(2026, 8, 31))
        assertEquals(Season.None, on(2026, 9, 1))
    }

    @Test
    fun restOfTheYearHasNoDecor() {
        listOf(3 to 15, 4 to 10, 5 to 20, 9 to 30, 10 to 1, 10 to 24, 11 to 15).forEach { (m, d) ->
            assertEquals("$m-$d", Season.None, on(2026, m, d))
        }
    }

    @Test
    fun overrideParsesKnownValuesCaseInsensitively() {
        assertEquals(Season.Winter, SeasonOverride.parse("winter"))
        assertEquals(Season.Halloween, SeasonOverride.parse(" Halloween "))
        assertEquals(Season.Summer, SeasonOverride.parse("SUMMER"))
        assertEquals(Season.None, SeasonOverride.parse("none"))
    }

    @Test
    fun emptyOrUnknownOverrideMeansRealDate() {
        assertNull(SeasonOverride.parse(null))
        assertNull(SeasonOverride.parse(""))
        assertNull(SeasonOverride.parse("spring"))
    }

    @Test
    fun overrideWinsOverDate() {
        val july = LocalDate.of(2026, 7, 1)
        assertEquals(Season.Summer, SeasonOverride.resolve(july, ""))
        assertEquals(Season.Winter, SeasonOverride.resolve(july, "winter"))
        assertEquals(Season.None, SeasonOverride.resolve(july, "none"))
    }
}
