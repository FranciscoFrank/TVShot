package com.tvshot.launcher.feature.settings.system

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
        assertEquals("WPA2", NetworkLogic.securityLabel("[WPA2-PSK-CCMP]"))
        assertEquals("WPA", NetworkLogic.securityLabel("[WPA-PSK-TKIP]"))
        assertEquals("відкрита", NetworkLogic.securityLabel("[ESS]"))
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
        assertEquals("підключено · WPA2", NetworkLogic.wifiSubtitle(list[0]))
        assertEquals("відкрита", NetworkLogic.wifiSubtitle(list[3]))
    }

    @Test
    fun diagnosticsFormatting() {
        assertEquals("18 мс", NetworkLogic.formatLatency(18))
        assertEquals("—", NetworkLogic.formatLatency(null))
        assertEquals(12L, NetworkLogic.bestLatency(listOf(30, null, 12)))
        assertNull(NetworkLogic.bestLatency(listOf(null, null)))
        assertEquals("—", NetworkLogic.dnsText(emptyList()))
        assertEquals("автоматично · 192.168.0.1", NetworkLogic.dnsText(listOf("192.168.0.1")))
        assertEquals("автоматично · 8.8.8.8 +1", NetworkLogic.dnsText(listOf("8.8.8.8", "1.1.1.1")))
        assertEquals("00:15:18:…:7A", NetworkLogic.maskMac("00:15:18:AA:BB:7A"))
        assertEquals("—", NetworkLogic.maskMac(null))
    }

    @Test
    fun ethernetTexts() {
        assertEquals("Ethernet · підключено", NetworkLogic.ethernetTitle(true))
        assertEquals("192.168.0.111 · 100 Мбіт/с", NetworkLogic.ethernetSubtitle("192.168.0.111", "100 Мбіт/с"))
        assertEquals("192.168.0.111", NetworkLogic.ethernetSubtitle("192.168.0.111", null))
        assertEquals("немає адреси", NetworkLogic.ethernetSubtitle(null, null))
        assertEquals("Підключено до Home", NetworkLogic.wifiStatusTitle("Home"))
        assertEquals("Підключено до Wi-Fi", NetworkLogic.wifiStatusTitle(null))
        assertEquals("192.168.0.5 · сигнал добрий · 72 Мбіт/с", NetworkLogic.wifiStatusSubtitle("192.168.0.5", 2, "72 Мбіт/с"))
        assertEquals("немає адреси", NetworkLogic.wifiStatusSubtitle(null, null, null))
    }
}
