package com.tvshot.launcher.feature.home

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.system.NetworkKind
import com.tvshot.launcher.core.system.net.InterfaceDetails
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText

class NetworkPanelLogicTest {
    private val eth = InterfaceDetails(
        kind = NetworkKind.Ethernet, ifaceName = "eth0",
        ipv4 = listOf("192.168.0.111"), ipv6 = emptyList(), mac = "00:11:22:33:44:55",
        gateway = "192.168.0.1", dns = listOf("8.8.8.8", "1.1.1.1"), linkSpeed = UiText.res(R.string.core_speed_mbps, 100), hasInternet = true,
    )

    private fun rows(d: InterfaceDetails) = networkRows(d).associate { it.label to it.values }
    private fun raw(vararg v: String) = v.map { UiText.Raw(it) }
    private fun key(name: String) = UiText.Raw(name)

    @Test fun titles() {
        assertEquals(UiText.res(R.string.home_netpanel_iface, UiText.Raw("Ethernet"), "eth0"), interfaceTitle(eth))
        assertEquals(UiText.Raw("Wi-Fi"), interfaceTitle(eth.copy(kind = NetworkKind.WiFi, ifaceName = null)))
    }

    @Test fun ethernetRows() {
        val r = rows(eth)
        assertEquals(raw("192.168.0.111"), r[key("IPv4")])
        assertEquals(raw("00:11:22:33:44:55"), r[key("MAC")])
        assertEquals(raw("8.8.8.8", "1.1.1.1"), r[key("DNS")])
        assertEquals(listOf("100 Мбіт/с"), r[UiText.res(R.string.home_netpanel_row_speed)]?.map(UkText::uk))
        assertNull(r[key("IPv6")])
        assertNull(r[key("SSID")])
    }

    @Test fun wifiRowsAndMissingValues() {
        val w = eth.copy(
            kind = NetworkKind.WiFi, ifaceName = "wlan0", ipv6 = listOf("2001:db8::2"), mac = null, gateway = null,
            dns = emptyList(), linkSpeed = null, hasInternet = false, ssid = "Home", rssi = -58, level = 3,
        )
        val r = rows(w)
        assertEquals(raw("Home"), r[key("SSID")])
        assertEquals(listOf("-58 dBm · 3 з 3"), r[UiText.res(R.string.home_netpanel_row_signal)]?.map(UkText::uk))
        assertEquals(raw("2001:db8::2"), r[key("IPv6")])
        assertEquals(raw("—"), r[key("MAC")])
        assertEquals(raw("—"), r[UiText.res(R.string.home_netpanel_row_gateway)])
        assertEquals(raw("—"), r[key("DNS")])
        assertEquals(listOf(UiText.res(R.string.home_netpanel_internet_no)), r[UiText.res(R.string.home_netpanel_row_internet)])
        assertNull(r[UiText.res(R.string.home_netpanel_row_speed)])
    }
}
