package com.tvshot.launcher.core.system.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText

class NetworkFormatTest {
    @Test
    fun levelFromRssiScale() {
        assertEquals(0, levelFromRssi(-100))
        assertEquals(0, levelFromRssi(-90))
        assertEquals(1, levelFromRssi(-80))
        assertEquals(2, levelFromRssi(-65))
        assertEquals(3, levelFromRssi(-55))
        assertEquals(3, levelFromRssi(-30))
    }

    @Test
    fun invalidRssiHasNoLevel() {
        assertNull(levelFromRssi(null))
        assertNull(levelFromRssi(-127))
        assertNull(levelFromRssi(5))
    }

    @Test
    fun formatsSignal() {
        assertEquals("-58 dBm · 3 з 3", UkText.of(formatSignal(-58, 3)))
        assertEquals("-58 dBm", UkText.of(formatSignal(-58, null)))
    }

    @Test
    fun formatsMacFromBytes() {
        val b = byteArrayOf(0x00, 0x1A, 0xFF.toByte(), 0x0B, 0xC0.toByte(), 0x7E)
        assertEquals("00:1A:FF:0B:C0:7E", formatMac(b))
    }

    @Test
    fun rejectsEmptyAndMaskedMac() {
        assertNull(formatMac(null))
        assertNull(formatMac(ByteArray(0)))
        assertNull(formatMac(ByteArray(6)))
        assertNull(normalizeMac("02:00:00:00:00:00"))
        assertNull(normalizeMac("not a mac"))
        assertNull(normalizeMac("00:11:22:33:44"))
        assertNull(normalizeMac(null))
    }

    @Test
    fun normalizesSysfsMac() {
        assertEquals("AA:BB:CC:DD:EE:0F", normalizeMac("aa:bb:cc:dd:ee:0f\n"))
        assertEquals("AA:BB:CC:DD:EE:0F", normalizeMac("aa-bb-cc-dd-ee-0f"))
    }

    @Test
    fun cleansSsid() {
        assertEquals("Home", cleanSsid("\"Home\""))
        assertEquals("Home", cleanSsid("Home"))
        assertNull(cleanSsid("<unknown ssid>"))
        assertNull(cleanSsid("\"\""))
        assertNull(cleanSsid(null))
    }

    @Test
    fun formatsSpeed() {
        assertEquals("100 Мбіт/с", UkText.of(formatSpeed(100)))
        assertNull(formatSpeed(-1))
        assertNull(formatSpeed(0))
        assertNull(formatSpeed(null))
    }

    @Test
    fun ordersAddresses() {
        val r = orderAddresses(listOf("fe80::1%eth0", "192.168.0.5", "2001:db8::2", "192.168.0.5", "10.0.0.2"))
        assertEquals(listOf("192.168.0.5", "10.0.0.2"), r.v4)
        assertEquals(listOf("2001:db8::2", "fe80::1"), r.v6)
    }

    @Test
    fun emptyAddresses() {
        val r = orderAddresses(emptyList())
        assertEquals(emptyList<String>(), r.v4)
        assertEquals(emptyList<String>(), r.v6)
    }

    @Test
    fun picksIpv4GatewayFirst() {
        assertEquals("192.168.0.1", pickGateway(listOf("fe80::1%eth0", "192.168.0.1")))
        assertEquals("fe80::1", pickGateway(listOf("fe80::1%eth0")))
        assertNull(pickGateway(listOf("0.0.0.0", "")))
        assertNull(pickGateway(emptyList()))
    }
}
