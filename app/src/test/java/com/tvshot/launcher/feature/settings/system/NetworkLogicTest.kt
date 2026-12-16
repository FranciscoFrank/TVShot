package com.tvshot.launcher.feature.settings.system

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.feature.settings.system.network.NetworkLogic
import com.tvshot.launcher.feature.settings.system.network.NetworkLogic.ScanEntry
import com.tvshot.launcher.feature.settings.system.network.WifiSecurity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkLogicTest {
    @Test
    fun security_parsedFromCapabilities() {
        assertEquals(WifiSecurity.Wpa, NetworkLogic.parseSecurity("[WPA2-PSK-CCMP][ESS]"))
        assertEquals(WifiSecurity.Wep, NetworkLogic.parseSecurity("[WEP][ESS]"))
        assertEquals(WifiSecurity.Open, NetworkLogic.parseSecurity("[ESS]"))
        assertEquals(WifiSecurity.Open, NetworkLogic.parseSecurity(null))
        assertEquals(WifiSecurity.Enterprise, NetworkLogic.parseSecurity("[WPA2-EAP-CCMP][ESS]"))
        assertEquals(UiText.Raw("WPA2"), NetworkLogic.securityLabel("[WPA2-PSK-CCMP]"))
        assertEquals(UiText.Raw("WPA"), NetworkLogic.securityLabel("[WPA-PSK-TKIP]"))
        assertEquals(UiText.res(R.string.system_network_security_open), NetworkLogic.securityLabel("[ESS]"))
    }

    @Test
    fun passwordRules() {
        assertTrue(NetworkLogic.passwordValid(WifiSecurity.Open, ""))
        assertFalse(NetworkLogic.passwordValid(WifiSecurity.Wpa, "1234567"))
        assertTrue(NetworkLogic.passwordValid(WifiSecurity.Wpa, "12345678"))
        assertFalse(NetworkLogic.passwordValid(WifiSecurity.Wep, "1234"))
        assertFalse(NetworkLogic.passwordValid(WifiSecurity.Enterprise, "whatever123"))
    }

    @Test
    fun wifiList_dedupesSortsAndMarks() {
        val scan = listOf(
            ScanEntry("Home", 1, "[WPA2-PSK]"),
            ScanEntry("Home", 3, "[WPA2-PSK]"),
            ScanEntry("", 3, "[ESS]"),
            ScanEntry(null, 2, "[ESS]"),
            ScanEntry("Guest", 2, "[ESS]"),
            ScanEntry("Alpha", 2, "[WPA2-PSK]"),
            ScanEntry("Far", 0, "[WPA2-PSK]"),
        )
        val list = NetworkLogic.buildWifiList(scan, savedSsids = setOf("Far"), connectedSsid = "Far")
        assertEquals(listOf("Far", "Home", "Alpha", "Guest"), list.map { it.ssid })
        assertTrue(list[0].connected && list[0].saved)
        assertEquals(3, list[1].level)
        assertEquals(
            UiText.res(R.string.system_network_wifi_connected_security, UiText.Raw("WPA2")),
            NetworkLogic.wifiSubtitle(list[0]),
        )
        assertEquals(UiText.res(R.string.system_network_security_open), NetworkLogic.wifiSubtitle(list[3]))
    }

    @Test
    fun diagnosticsFormatting() {
        assertEquals(UiText.res(R.string.system_network_latency_ms, 18L), NetworkLogic.formatLatency(18))
        assertEquals(UiText.Raw("—"), NetworkLogic.formatLatency(null))
        assertEquals(12L, NetworkLogic.bestLatency(listOf(30, null, 12)))
        assertNull(NetworkLogic.bestLatency(listOf(null, null)))
        assertEquals(UiText.Raw("—"), NetworkLogic.dnsText(emptyList()))
        assertEquals(UiText.res(R.string.system_network_dns_auto, "192.168.0.1"), NetworkLogic.dnsText(listOf("192.168.0.1")))
        assertEquals(UiText.res(R.string.system_network_dns_auto_more, "8.8.8.8", 1), NetworkLogic.dnsText(listOf("8.8.8.8", "1.1.1.1")))
        assertEquals("00:15:18:…:7A", NetworkLogic.maskMac("00:15:18:AA:BB:7A"))
        assertEquals("—", NetworkLogic.maskMac(null))
    }

    @Test
    fun ethernetTexts() {
        val noAddress = UiText.res(R.string.system_network_no_address)
        assertEquals(UiText.res(R.string.system_network_ethernet_connected), NetworkLogic.ethernetTitle(true))
        assertEquals(
            UiText.res(R.string.system_join_2, UiText.Raw("192.168.0.111"), UiText.Raw("100 Mbit/s")),
            NetworkLogic.ethernetSubtitle("192.168.0.111", "100 Mbit/s"),
        )
        assertEquals(UiText.Raw("192.168.0.111"), NetworkLogic.ethernetSubtitle("192.168.0.111", null))
        assertEquals(noAddress, NetworkLogic.ethernetSubtitle(null, null))
        assertEquals(UiText.res(R.string.system_network_status_wifi_named, "Home"), NetworkLogic.wifiStatusTitle("Home"))
        assertEquals(UiText.res(R.string.system_network_status_wifi), NetworkLogic.wifiStatusTitle(null))
        assertEquals(
            UiText.res(
                R.string.system_join_3,
                UiText.Raw("192.168.0.5"),
                UiText.res(R.string.system_network_signal_good),
                UiText.Raw("72 Mbit/s"),
            ),
            NetworkLogic.wifiStatusSubtitle("192.168.0.5", 2, "72 Mbit/s"),
        )
        assertEquals(noAddress, NetworkLogic.wifiStatusSubtitle(null, null, null))
    }
}
