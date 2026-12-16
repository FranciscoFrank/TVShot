package com.tvshot.launcher.feature.home

import com.tvshot.launcher.core.system.NetworkKind
import com.tvshot.launcher.core.system.net.InterfaceDetails
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.UkText

class NetworkPanelLogicTest {
    private val eth = InterfaceDetails(
        kind = NetworkKind.Ethernet, ifaceName = "eth0",
        ipv4 = listOf("192.168.0.111"), ipv6 = emptyList(), mac = "00:11:22:33:44:55",
        gateway = "192.168.0.1", dns = listOf("8.8.8.8", "1.1.1.1"), linkSpeed = UiText.res(R.string.core_speed_mbps, 100), hasInternet = true,
    )

    private fun rows(d: InterfaceDetails) = networkRows(d).associate { it.label to it.values.map { v -> UkText.uk(v) } }

    @Test fun titles() {
        assertEquals("Ethernet · eth0", interfaceTitle(eth))
        assertEquals("Wi-Fi", interfaceTitle(eth.copy(kind = NetworkKind.WiFi, ifaceName = null)))
    }

    @Test fun ethernetRows() {
        val r = rows(eth)
        assertEquals(listOf("192.168.0.111"), r["IPv4"])
        assertEquals(listOf("00:11:22:33:44:55"), r["MAC"])
        assertEquals(listOf("8.8.8.8", "1.1.1.1"), r["DNS"])
        assertEquals(listOf("100 Мбіт/с"), r["Швидкість"])
        assertNull(r["IPv6"])
        assertNull(r["SSID"])
    }

    @Test fun wifiRowsAndMissingValues() {
        val w = eth.copy(
            kind = NetworkKind.WiFi, ifaceName = "wlan0", ipv6 = listOf("2001:db8::2"), mac = null, gateway = null,
            dns = emptyList(), linkSpeed = null, hasInternet = false, ssid = "Home", rssi = -58, level = 3,
        )
        val r = rows(w)
        assertEquals(listOf("Home"), r["SSID"])
        assertEquals(listOf("-58 dBm · 3 з 3"), r["Сигнал"])
        assertEquals(listOf("2001:db8::2"), r["IPv6"])
        assertEquals(listOf("—"), r["MAC"])
        assertEquals(listOf("—"), r["Шлюз"])
        assertEquals(listOf("—"), r["DNS"])
        assertEquals(listOf("немає"), r["Інтернет"])
        assertNull(r["Швидкість"])
    }
}
