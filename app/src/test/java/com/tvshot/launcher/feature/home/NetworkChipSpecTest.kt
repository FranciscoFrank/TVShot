package com.tvshot.launcher.feature.home

import com.tvshot.launcher.core.system.NetworkKind
import com.tvshot.launcher.core.system.NetworkState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkChipSpecTest {
    @Test fun noNetwork() {
        val c = networkChipSpec(NetworkState())
        assertEquals(NetworkChipIcon.Off, c.icon)
        assertEquals("Немає мережі", c.label)
        assertFalse(c.warn)
    }

    @Test fun ethernetOnline() {
        val c = networkChipSpec(NetworkState(NetworkKind.Ethernet, hasInternet = true))
        assertEquals(NetworkChipIcon.Ethernet, c.icon)
        assertFalse(c.warn)
        assertNull(c.secondary)
    }

    @Test fun connectedWithoutInternetWarns() {
        val c = networkChipSpec(NetworkState(NetworkKind.Ethernet, hasInternet = false))
        assertTrue(c.warn)
        assertEquals("без інтернету", c.secondary)
        assertEquals("Мережа: Ethernet, без інтернету", c.description)
    }

    @Test fun wifiShowsLevel() {
        val c = networkChipSpec(NetworkState(NetworkKind.WiFi, hasInternet = true, wifiLevel = 2))
        assertEquals(NetworkChipIcon.WiFi, c.icon)
        assertEquals(2, c.wifiLevel)
        assertEquals("Мережа: Wi-Fi, сигнал 2 з 3", c.description)
    }
}
