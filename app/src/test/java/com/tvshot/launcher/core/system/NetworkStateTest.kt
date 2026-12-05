package com.tvshot.launcher.core.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkStateTest {
    private fun s(kind: NetworkKind, ok: Boolean) = NetSample(kind, ok)

    @Test
    fun emptyIsNone() {
        val st = summarizeNetworks(emptyList())
        assertEquals(NetworkKind.None, st.kind)
        assertFalse(st.hasInternet)
        assertFalse(st.connectedWithoutInternet)
    }

    @Test
    fun validatedNetworkMeansInternet() {
        val st = summarizeNetworks(listOf(s(NetworkKind.Ethernet, true)))
        assertEquals(NetworkKind.Ethernet, st.kind)
        assertTrue(st.hasInternet)
    }

    @Test
    fun connectedButNotValidated() {
        val st = summarizeNetworks(listOf(s(NetworkKind.WiFi, false)))
        assertEquals(NetworkKind.WiFi, st.kind)
        assertFalse(st.hasInternet)
        assertTrue(st.connectedWithoutInternet)
    }

    @Test
    fun validatedWifiBeatsBrokenEthernet() {
        val st = summarizeNetworks(listOf(s(NetworkKind.Ethernet, false), s(NetworkKind.WiFi, true)))
        assertEquals(NetworkKind.WiFi, st.kind)
        assertTrue(st.hasInternet)
    }

    @Test
    fun ethernetBeatsWifiWhenBothValidated() {
        val st = summarizeNetworks(listOf(s(NetworkKind.WiFi, true), s(NetworkKind.Ethernet, true)))
        assertEquals(NetworkKind.Ethernet, st.kind)
    }

    @Test
    fun wifiLevelOnlyForWifi() {
        assertEquals(2, summarizeNetworks(listOf(s(NetworkKind.WiFi, true)), wifiLevel = 2).wifiLevel)
        assertNull(summarizeNetworks(listOf(s(NetworkKind.Ethernet, true)), wifiLevel = 2).wifiLevel)
    }
}
