package com.tvshot.launcher.core.system

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClockAndNetworkTest {
    @Test
    fun formatsMockupExample() {
        // 3 грудня 2026 — четвер.
        val t = ClockFormat.format(LocalDateTime.of(2026, 12, 3, 9, 52))
        assertEquals("09:52", t.time)
        assertEquals("ЧЕТВЕР · 3 ГРУДНЯ", t.date)
    }

    @Test
    fun usesTwentyFourHoursAndPadsMinutes() {
        assertEquals("00:05", ClockFormat.format(LocalDateTime.of(2026, 1, 5, 0, 5)).time)
        assertEquals("23:59", ClockFormat.format(LocalDateTime.of(2026, 1, 5, 23, 59)).time)
        assertEquals("ПОНЕДІЛОК · 5 СІЧНЯ", ClockFormat.format(LocalDateTime.of(2026, 1, 5, 12, 0)).date)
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
        assertEquals("32 ГБ", formatVolumeSize(32_000_000_000L))
        assertEquals("512 МБ", formatVolumeSize(512_000_000L))
        assertNull(formatVolumeSize(0))
    }
}
