package com.tvshot.launcher.feature.settings

import java.security.SecureRandom
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SectionsLogicTest {
    private fun day(d: Weekday) = UiText.res(d.shortRes)
    @Test
    fun schedule_defaultIsWeekdaysEvening() {
        val s = AccessSchedule.Default
        assertEquals("16:00 — 20:00", s.rangeLabel())
        assertEquals(UiText.res(R.string.settings_parental_days_range, day(Weekday.Mon), day(Weekday.Fri)), s.daysLabel())
        assertTrue(s.hasDay(Weekday.Fri))
        assertFalse(s.hasDay(Weekday.Sat))
    }

    @Test
    fun schedule_toggleDayAndLabels() {
        var s = AccessSchedule.Default.toggleDay(Weekday.Sat).toggleDay(Weekday.Sun)
        assertEquals(UiText.res(R.string.settings_parental_days_all), s.daysLabel())
        s = s.toggleDay(Weekday.Mon)
        assertEquals(UiText.res(R.string.settings_parental_days_range, day(Weekday.Tue), day(Weekday.Sun)), s.daysLabel())
        assertEquals(
            UiText.res(R.string.settings_parental_days_join, day(Weekday.Sat), day(Weekday.Sun)),
            AccessSchedule(0b1100000, 0, 60).daysLabel(),
        )
        assertEquals(UiText.res(R.string.settings_parental_days_none), AccessSchedule(0, 0, 60).daysLabel())
    }

    @Test
    fun schedule_gappedDaysAreJoinedInOrder() {
        // Пн, Ср, Пт: роздільник лишається в ресурсі, список збирається вкладено.
        val mwf = AccessSchedule(0b0010101, 0, 60)
        assertEquals(
            UiText.res(
                R.string.settings_parental_days_join,
                day(Weekday.Mon),
                UiText.res(R.string.settings_parental_days_join, day(Weekday.Wed), day(Weekday.Fri)),
            ),
            mwf.daysLabel(),
        )
    }

    @Test
    fun schedule_rangeStaysValid() {
        val s = AccessSchedule.Default
        // Зсув іде по колу доби: 16:00 + 20 кроків = 02:00, вікно переходить через північ.
        val later = s.shiftStart(20)
        assertEquals(2 * 60, later.startMinutes)
        assertTrue(later.startMinutes != later.endMinutes)
        val earlier = s.shiftEnd(-20)
        assertEquals(10 * 60, earlier.endMinutes)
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
        val title = UiText.res(R.string.settings_backup_change_theme)
        val light = UiText.res(R.string.settings_theme_light)
        val dark = UiText.res(R.string.settings_theme_dark)
        assertEquals(UiText.res(R.string.settings_backup_transition, light, dark), BackupDiff.transition(title, light, dark)?.value)
        assertNull(BackupDiff.transition(title, light, light))
        assertEquals(UiText.res(R.string.settings_backup_transition, 3, 5), BackupDiff.count(title, 3, 5)?.value)
        assertNull(BackupDiff.count(title, 3, 3))
    }

    @Test
    fun diff_appsDeltaPlurals() {
        val x = UiText.Raw("x")
        // Форму слова («застосунок» / «застосунки» / «застосунків») обирає ресурс за числом.
        assertEquals(UiText.plural(R.plurals.settings_backup_apps_added, 2), BackupDiff.appsDelta(x, 2)?.value)
        assertEquals(UiText.plural(R.plurals.settings_backup_apps_added, 21), BackupDiff.appsDelta(x, 21)?.value)
        assertEquals(UiText.plural(R.plurals.settings_backup_apps_removed, 3), BackupDiff.appsDelta(x, -3)?.value)
        assertEquals(x, BackupDiff.appsDelta(x, 1)?.title)
        assertNull(BackupDiff.appsDelta(x, 0))
    }

    @Test
    fun diff_summaryDropsUnchanged() {
        val a = UiText.Raw("a")
        val b = UiText.Raw("b")
        val list = BackupDiff.summary(listOf(BackupDiff.count(a, 1, 1), BackupDiff.count(b, 1, 2)))
        assertEquals(listOf(b), list.map { it.title })
    }

    @Test
    fun autoOff_offAt() {
        assertEquals("12:52", FtpAutoOff.ThreeHours.offAt(9 * 60 + 52))
        assertEquals("00:30", FtpAutoOff.OneHour.offAt(23 * 60 + 30))
        assertNull(FtpAutoOff.Never.offAt(0))
        assertEquals(
            listOf(R.string.settings_ftp_auto_off_1h, R.string.settings_ftp_auto_off_3h, R.string.settings_ftp_auto_off_never),
            FtpAutoOff.entries.map { it.label },
        )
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
        assertEquals(UiText.res(R.string.settings_ftp_status_off), ftpStatusText(false, FtpAutoOff.OneHour, 0))
        assertEquals(UiText.res(R.string.settings_ftp_status_on_until, "12:52"), ftpStatusText(true, FtpAutoOff.ThreeHours, 9 * 60 + 52))
        assertEquals(UiText.res(R.string.settings_ftp_status_on_manual), ftpStatusText(true, FtpAutoOff.Never, 0))
    }
}
