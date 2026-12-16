package com.tvshot.launcher.core.system

import com.tvshot.launcher.core.i18n.TestDateNames
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText

class ClockAndNetworkTest {
    @Test
    fun formatsMockupExample() {
        // 3 грудня 2026 — четвер.
        val t = ClockFormat.format(LocalDateTime.of(2026, 12, 3, 9, 52), TestDateNames.uk)
        assertEquals("09:52", t.time)
        assertEquals("ЧЕТВЕР · 3 ГРУДНЯ", t.date)
    }

    @Test
    fun usesTwentyFourHoursAndPadsMinutes() {
        assertEquals("00:05", ClockFormat.format(LocalDateTime.of(2026, 1, 5, 0, 5), TestDateNames.uk).time)
        assertEquals("23:59", ClockFormat.format(LocalDateTime.of(2026, 1, 5, 23, 59), TestDateNames.uk).time)
        assertEquals("ПОНЕДІЛОК · 5 СІЧНЯ", ClockFormat.format(LocalDateTime.of(2026, 1, 5, 12, 0), TestDateNames.uk).date)
    }

    @Test
    fun twelveHourClockWithSeconds() {
        val noon = LocalDateTime.of(2026, 12, 3, 12, 5, 9)
        assertEquals("12:05 PM", ClockFormat.time(noon, hour24 = false, seconds = false))
        assertEquals("12:05:09 PM", ClockFormat.time(noon, hour24 = false, seconds = true))
        assertEquals("12:00 AM", ClockFormat.time(LocalDateTime.of(2026, 12, 3, 0, 0), false, false))
        assertEquals("9:52 AM", ClockFormat.time(LocalDateTime.of(2026, 12, 3, 9, 52), false, false))
        assertEquals("21:07:03", ClockFormat.time(LocalDateTime.of(2026, 12, 3, 21, 7, 3), true, true))
    }

    @Test
    fun contentHidesTimeOrDate() {
        val now = LocalDateTime.of(2026, 12, 3, 9, 52)
        val dateOnly = ClockFormat.format(now, TestDateNames.uk, ClockOptions(content = ClockContent.DateOnly))
        assertEquals("", dateOnly.time)
        assertEquals("ЧЕТВЕР · 3 ГРУДНЯ", dateOnly.date)
        val timeOnly = ClockFormat.format(now, TestDateNames.uk, ClockOptions(content = ClockContent.TimeOnly))
        assertEquals("09:52", timeOnly.time)
        assertEquals("", timeOnly.date)
    }

    @Test
    fun dateFormats() {
        val now = LocalDateTime.of(2026, 12, 3, 9, 52)
        assertEquals("ЧТ, 3 ГРУД.", ClockFormat.format(now, TestDateNames.uk, ClockOptions(dateFormat = DateFormatChoice.Short)).date)
        assertEquals("03.12", ClockFormat.format(now, TestDateNames.uk, ClockOptions(dateFormat = DateFormatChoice.Numeric)).date)
    }

    @Test
    fun networkKindMapping() {
        assertEquals(NetworkKind.Ethernet, networkKindOf(ethernet = true, wifi = true))
        assertEquals(NetworkKind.WiFi, networkKindOf(ethernet = false, wifi = true))
        assertEquals(NetworkKind.Other, networkKindOf(ethernet = false, wifi = false))
    }

    @Test
    fun ethernetBeatsWifiBeatsOther() {
        assertEquals(NetworkKind.None, pickNetworkKind(emptyList()))
        assertEquals(NetworkKind.WiFi, pickNetworkKind(listOf(NetworkKind.Other, NetworkKind.WiFi)))
        assertEquals(NetworkKind.Ethernet, pickNetworkKind(listOf(NetworkKind.WiFi, NetworkKind.Ethernet)))
    }

    @Test
    fun volumeSizeLabel() {
        assertEquals("32 ГБ", UkText.of(formatVolumeSize(32_000_000_000L)))
        assertEquals("512 МБ", UkText.of(formatVolumeSize(512_000_000L)))
        assertNull(formatVolumeSize(0))
    }
}
