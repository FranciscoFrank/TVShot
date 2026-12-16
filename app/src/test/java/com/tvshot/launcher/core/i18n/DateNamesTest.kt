package com.tvshot.launcher.core.i18n

import com.tvshot.launcher.core.system.ClockFormat
import com.tvshot.launcher.core.system.ClockOptions
import com.tvshot.launcher.core.system.DateFormatChoice
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

/** Dates in both UI languages (LN-37.3); Ukrainian must stay exactly as before the move to resources. */
class DateNamesTest {
    private val uk = TestDateNames.uk
    private val en = TestDateNames.en

    // Wednesday, 16 December 2026.
    private val wed = LocalDateTime.of(2026, 12, 16, 21, 5)

    @Test
    fun clockDate_ukrainian() {
        assertEquals("СЕРЕДА · 16 ГРУДНЯ", ClockFormat.format(wed, uk).date)
        assertEquals("СР, 16 ГРУД.", ClockFormat.format(wed, uk, ClockOptions(dateFormat = DateFormatChoice.Short)).date)
        assertEquals("16.12", ClockFormat.format(wed, uk, ClockOptions(dateFormat = DateFormatChoice.Numeric)).date)
        assertEquals("П’ЯТНИЦЯ · 1 ТРАВНЯ", ClockFormat.format(LocalDateTime.of(2026, 5, 1, 9, 0), uk).date)
    }

    @Test
    fun clockDate_english() {
        assertEquals("WEDNESDAY · DECEMBER 16", ClockFormat.format(wed, en).date)
        assertEquals("WED, DEC 16", ClockFormat.format(wed, en, ClockOptions(dateFormat = DateFormatChoice.Short)).date)
        assertEquals("12/16", ClockFormat.format(wed, en, ClockOptions(dateFormat = DateFormatChoice.Numeric)).date)
    }

    @Test
    fun settingsSamples() {
        assertEquals(
            listOf("Четвер · 3 грудня", "Чт, 3 груд.", "03.12"),
            DateFormatChoice.entries.map { ClockFormat.sample(it, uk) },
        )
        assertEquals(
            listOf("Thursday · December 3", "Thu, Dec 3", "12/03"),
            DateFormatChoice.entries.map { ClockFormat.sample(it, en) },
        )
    }

    @Test
    fun monthHeadingUsesStandaloneForm() {
        assertEquals("Грудень 2026", uk.monthYear(12, 2026))
        assertEquals("Листопад 2025", uk.monthYear(11, 2025))
        assertEquals("December 2026", en.monthYear(12, 2026))
    }

    @Test
    fun otherLayouts() {
        assertEquals("16.12.2026", uk.fullNumeric(16, 12, 2026))
        assertEquals("12/16/2026", en.fullNumeric(16, 12, 2026))
        assertEquals("5 грудня, 10:30", uk.dayMonthTime(5, 12, "10:30"))
        assertEquals("December 5, 10:30", en.dayMonthTime(5, 12, "10:30"))
        assertEquals("ср · 16 грудня", uk.long(3, 16, 12, shortWeekday = true))
        assertEquals("Wed · December 16", en.long(3, 16, 12, shortWeekday = true))
    }

    @Test
    fun outOfRangeIsClamped() {
        assertEquals("неділя", uk.weekday(9))
        assertEquals("Monday", en.weekday(0))
        assertEquals("Січень 2026", uk.monthYear(0, 2026))
    }
}
