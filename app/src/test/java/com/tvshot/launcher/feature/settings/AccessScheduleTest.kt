package com.tvshot.launcher.feature.settings

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessScheduleTest {
    // 2026-12-07 — понеділок.
    private fun at(day: Int, h: Int, m: Int = 0) = LocalDateTime.of(2026, 12, 7 + day, h, m)

    private val weekdayEvening = AccessSchedule.Default // Пн–Пт 16:00–20:00
    private val night = AccessSchedule(0b0010000, 22 * 60, 6 * 60) // лише Пт 22:00 — 06:00

    @Test
    fun simpleWindowBounds() {
        assertTrue(weekdayEvening.allows(at(0, 16)))
        assertTrue(weekdayEvening.allows(at(0, 19, 59)))
        assertFalse(weekdayEvening.allows(at(0, 15, 59)))
        assertFalse(weekdayEvening.allows(at(0, 20)))
        assertFalse(weekdayEvening.allows(at(5, 17)))
    }

    @Test
    fun windowUntilMidnightIsInclusiveOfLastMinute() {
        val s = AccessSchedule(0b1111111, 20 * 60, 24 * 60)
        assertFalse(s.crossesMidnight)
        assertTrue(s.allows(at(0, 23, 59)))
        assertFalse(s.allows(at(0, 19, 59)))
    }

    @Test
    fun crossingWindowSpansBothDays() {
        assertTrue(night.crossesMidnight)
        assertTrue(night.allows(at(4, 22)))
        assertTrue(night.allows(at(4, 23, 59)))
        assertTrue(night.allows(at(5, 0)))
        assertTrue(night.allows(at(5, 5, 59)))
        assertFalse(night.allows(at(5, 6)))
        assertFalse(night.allows(at(5, 22)))
    }

    @Test
    fun crossingWindowEarlyMorningBelongsToPreviousDay() {
        // Пт 04:00 належить вікну четверга, якого немає.
        assertFalse(night.allows(at(4, 4)))
        assertFalse(night.allows(at(4, 21, 59)))
    }

    @Test
    fun sundayWindowWrapsToMonday() {
        val s = AccessSchedule(0b1000000, 23 * 60, 2 * 60) // лише Нд
        assertTrue(s.allows(at(6, 23, 30)))
        assertTrue(s.allows(at(7, 1))) // понеділок 01:00
        assertFalse(s.allows(at(7, 2)))
    }

    @Test
    fun nextStartSameDayAndLater() {
        assertEquals(at(0, 16), weekdayEvening.nextStart(at(0, 9)))
        assertEquals(at(1, 16), weekdayEvening.nextStart(at(0, 16))) // вже почалося: наступний день
        assertEquals(at(1, 16), weekdayEvening.nextStart(at(0, 21)))
        assertEquals(at(7, 16), weekdayEvening.nextStart(at(4, 21))) // через вихідні
    }

    @Test
    fun nextStartWithoutDays() {
        assertNull(AccessSchedule(0, 16 * 60, 20 * 60).nextStart(at(0, 9)))
    }

    @Test
    fun shiftWrapsAndNeverCollapses() {
        val s = AccessSchedule(0b1, 23 * 60 + 30, 6 * 60)
        assertEquals(0, s.shiftStart(1).startMinutes)
        val tight = AccessSchedule(0b1, 8 * 60, 8 * 60 + 30)
        // Початок не може стати рівним кінцю: перескакує далі.
        assertEquals(9 * 60, tight.shiftStart(1).startMinutes)
        assertEquals(7 * 60 + 30, tight.shiftEnd(-1).endMinutes)
    }
}
