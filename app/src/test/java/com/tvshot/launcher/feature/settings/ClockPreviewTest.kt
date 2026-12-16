package com.tvshot.launcher.feature.settings

import com.tvshot.launcher.core.i18n.TestDateNames
import com.tvshot.launcher.core.system.ClockContent
import com.tvshot.launcher.core.system.DateFormatChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockPreviewTest {
    // Четвер, 3 грудня, 09:52:07.
    private val m = PreviewMoment(9, 52, 7, dayOfWeek = 4, day = 3, month = 12)

    @Test
    fun time_24h() {
        assertEquals("09:52", ClockPreviewFormatter.time(m, hour24 = true, seconds = false))
        assertEquals("09:52:07", ClockPreviewFormatter.time(m, hour24 = true, seconds = true))
    }

    @Test
    fun time_12h() {
        assertEquals("9:52 AM", ClockPreviewFormatter.time(m, hour24 = false, seconds = false))
        assertEquals("1:05 PM", ClockPreviewFormatter.time(m.copy(hour = 13, minute = 5), false, false))
        assertEquals("12:00 AM", ClockPreviewFormatter.time(m.copy(hour = 0, minute = 0), false, false))
        assertEquals("12:30 PM", ClockPreviewFormatter.time(m.copy(hour = 12, minute = 30), false, false))
    }

    @Test
    fun date_formatsMatchMockup() {
        assertEquals("Четвер · 3 грудня", ClockPreviewFormatter.date(m, DateFormatChoice.Long, TestDateNames.uk))
        assertEquals("Чт, 3 груд.", ClockPreviewFormatter.date(m, DateFormatChoice.Short, TestDateNames.uk))
        assertEquals("03.12", ClockPreviewFormatter.date(m, DateFormatChoice.Numeric, TestDateNames.uk))
    }

    @Test
    fun content_visibility() {
        assertTrue(ClockPreviewFormatter.showsTime(ClockContent.TimeAndDate))
        assertTrue(ClockPreviewFormatter.showsDate(ClockContent.TimeAndDate))
        assertFalse(ClockPreviewFormatter.showsDate(ClockContent.TimeOnly))
        assertFalse(ClockPreviewFormatter.showsTime(ClockContent.DateOnly))
    }

    @Test
    fun idleCaption_matchesMockup() {
        assertEquals("ЧТ · 3 ГРУДНЯ · +2 °C", ClockPreviewFormatter.idleCaption(m, true, "+2 °C", TestDateNames.uk))
        assertEquals("+2 °C", ClockPreviewFormatter.idleCaption(m, false, "+2 °C", TestDateNames.uk))
        assertEquals("", ClockPreviewFormatter.idleCaption(m, false, null, TestDateNames.uk))
    }

    @Test
    fun idleLogic_byMode() {
        assertFalse(IdlePreviewLogic.showsPhoto(IdleMode.Clock))
        assertTrue(IdlePreviewLogic.showsPhoto(IdleMode.PhotoClock))
        assertFalse(IdlePreviewLogic.showsClock(IdleMode.Photo, IdleClockContent.TimeAndDate))
        assertFalse(IdlePreviewLogic.showsClock(IdleMode.Clock, IdleClockContent.None))
        assertTrue(IdlePreviewLogic.showsClock(IdleMode.PhotoClock, IdleClockContent.TimeOnly))
        assertFalse(IdlePreviewLogic.showsDate(IdleClockContent.TimeOnly))
        assertFalse(IdlePreviewLogic.clockSettingsVisible(IdleMode.Photo))
        assertFalse(IdlePreviewLogic.photoSettingsVisible(IdleMode.Clock))
    }
}
