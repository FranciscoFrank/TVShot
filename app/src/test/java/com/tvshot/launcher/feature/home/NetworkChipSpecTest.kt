package com.tvshot.launcher.feature.home

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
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
        assertEquals(UiText.res(R.string.home_network_none), c.label)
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
        assertEquals(UiText.res(R.string.home_network_no_internet), c.secondary)
        assertEquals(UiText.res(R.string.home_network_a11y_no_internet, UiText.Raw("Ethernet")), c.description)
    }

    @Test fun wifiShowsLevel() {
        val c = networkChipSpec(NetworkState(NetworkKind.WiFi, hasInternet = true, wifiLevel = 2))
        assertEquals(NetworkChipIcon.WiFi, c.icon)
        assertEquals(2, c.wifiLevel)
        assertEquals(UiText.res(R.string.home_network_a11y_signal, UiText.Raw("Wi-Fi"), 2), c.description)
    }
}
