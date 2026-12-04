package com.tvshot.launcher.feature.settings

import java.security.SecureRandom
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SectionsLogicTest {
    @Test
    fun schedule_defaultIsWeekdaysEvening() {
        val s = AccessSchedule.Default
        assertEquals("16:00 — 20:00", s.rangeLabel())
        assertEquals("Пн–Пт", s.daysLabel())
        assertTrue(s.hasDay(Weekday.Fri))
        assertFalse(s.hasDay(Weekday.Sat))
    }

    @Test
    fun schedule_toggleDayAndLabels() {
        var s = AccessSchedule.Default.toggleDay(Weekday.Sat).toggleDay(Weekday.Sun)
        assertEquals("щодня", s.daysLabel())
        s = s.toggleDay(Weekday.Mon)
        assertEquals("Вт–Нд", s.daysLabel())
        assertEquals("Сб, Нд", AccessSchedule(0b1100000, 0, 60).daysLabel())
        assertEquals("без днів", AccessSchedule(0, 0, 60).daysLabel())
    }

    @Test
    fun schedule_rangeStaysValid() {
        val s = AccessSchedule.Default
        val later = s.shiftStart(20)
        assertTrue(later.endMinutes - later.startMinutes >= AccessSchedule.STEP)
        val earlier = s.shiftEnd(-20)
        assertTrue(earlier.startMinutes < earlier.endMinutes)
        assertEquals("24:00", AccessSchedule.formatMinutes(24 * 60))
        assertEquals(0, AccessSchedule.Default.withStart(-100).startMinutes)
    }

    @Test
    fun schedule_allows() {
        val s = AccessSchedule.Default
        assertTrue(s.allows(Weekday.Mon, 16 * 60))
        assertFalse(s.allows(Weekday.Mon, 20 * 60))
        assertFalse(s.allows(Weekday.Sun, 17 * 60))
    }

    @Test
    fun diff_transitionsAndCounts() {
        assertEquals("Світла → Темна", BackupDiff.transition("Тема", "Світла", "Темна")?.value)
        assertNull(BackupDiff.transition("Тема", "Світла", "Світла"))
        assertEquals("3 → 5", BackupDiff.count("Приховані", 3, 5)?.value)
        assertNull(BackupDiff.count("Приховані", 3, 3))
    }

    @Test
    fun diff_appsDeltaPlurals() {
        assertEquals("+2 застосунки", BackupDiff.appsDelta("«Головне»", 2)?.value)
        assertEquals("+1 застосунок", BackupDiff.appsDelta("x", 1)?.value)
        assertEquals("+5 застосунків", BackupDiff.appsDelta("x", 5)?.value)
        assertEquals("+11 застосунків", BackupDiff.appsDelta("x", 11)?.value)
        assertEquals("+21 застосунок", BackupDiff.appsDelta("x", 21)?.value)
        assertEquals("−3 застосунки", BackupDiff.appsDelta("x", -3)?.value)
        assertNull(BackupDiff.appsDelta("x", 0))
    }

    @Test
    fun diff_summaryDropsUnchanged() {
        val list = BackupDiff.summary(listOf(BackupDiff.count("a", 1, 1), BackupDiff.count("b", 1, 2)))
        assertEquals(listOf("b"), list.map { it.title })
    }

    @Test
    fun backupFileName_isPadded() {
        assertEquals("tv-shot-2026-12-03.json", backupFileName(2026, 12, 3))
        assertEquals("tv-shot-2026-01-09.json", backupFileName(2026, 1, 9))
    }

    @Test
    fun autoOff_offAt() {
        assertEquals("12:52", FtpAutoOff.ThreeHours.offAt(9 * 60 + 52))
        assertEquals("00:30", FtpAutoOff.OneHour.offAt(23 * 60 + 30))
        assertNull(FtpAutoOff.Never.offAt(0))
        assertEquals(listOf("1 год", "3 год", "ніколи"), FtpAutoOff.entries.map { it.label })
    }

    @Test
    fun password_formatAndAlphabet() {
        repeat(200) {
            val p = FtpPassword.generate(SecureRandom())
            assertTrue(p, Regex("[${FtpPassword.ALPHABET}]{4}-[${FtpPassword.ALPHABET}]{4}").matches(p))
        }
        assertTrue(FtpPassword.ALPHABET.none { it in "0O1ILS5Z28B" })
        assertEquals(FtpPassword.ALPHABET.length, FtpPassword.ALPHABET.toSet().size)
    }

    @Test
    fun password_deterministicWithSeed() {
        assertEquals(FtpPassword.generate(Random(1)), FtpPassword.generate(Random(1)))
    }
}

class FtpStatusTest {
    @Test
    fun status_variants() {
        assertEquals("вимкнено", ftpStatusText(false, FtpAutoOff.OneHour, 0))
        assertEquals("працює · вимкнеться сам о 12:52", ftpStatusText(true, FtpAutoOff.ThreeHours, 9 * 60 + 52))
        assertEquals("працює · без автовимкнення", ftpStatusText(true, FtpAutoOff.Never, 0))
    }
}
