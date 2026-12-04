package com.tvshot.launcher.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoticeLogicTest {
    private fun toast(shownAt: Long = 1_000L, timeout: Long? = 10_000L, id: String = "t") =
        Notice(id, NoticeKind.UsbFound, "a", "b", shownAt, timeout)

    @Test fun remainingCountsDown() {
        val n = toast()
        assertEquals(10_000L, n.remainingMs(1_000L))
        assertEquals(4_000L, n.remainingMs(7_000L))
        assertEquals(0L, n.remainingMs(50_000L))
    }

    @Test fun remainingClampedBeforeShown() = assertEquals(10_000L, toast().remainingMs(0L))

    @Test fun noTimeoutNeverExpires() {
        val n = toast(timeout = null)
        assertNull(n.remainingMs(1_000_000L))
        assertFalse(n.isExpired(1_000_000L))
        assertEquals(1f, n.fractionLeft(1_000_000L), 0f)
    }

    @Test fun expiresExactlyAtTimeout() {
        val n = toast()
        assertFalse(n.isExpired(10_999L))
        assertTrue(n.isExpired(11_000L))
    }

    @Test fun fractionLeft() {
        val n = toast()
        assertEquals(1f, n.fractionLeft(1_000L), 0.0001f)
        assertEquals(0.6f, n.fractionLeft(5_000L), 0.0001f)
        assertEquals(0f, n.fractionLeft(99_000L), 0f)
    }

    @Test fun zeroTimeoutIsImmediatelyExpired() {
        val n = toast(timeout = 0L)
        assertEquals(0f, n.fractionLeft(1_000L), 0f)
        assertTrue(n.isExpired(1_000L))
    }

    @Test fun postReplacesSameId() {
        val a = toast(shownAt = 1L)
        val b = toast(shownAt = 5L)
        val list = Notices.post(Notices.post(emptyList(), a), b)
        assertEquals(listOf(b), list)
    }

    @Test fun postKeepsOtherKinds() {
        val banner = Notices.noInternet(false, 0L)
        val usb = Notices.usbFound("32 ГБ", 1, 1, 0L)
        assertEquals(listOf(banner, usb), Notices.post(listOf(banner), usb))
    }

    @Test fun pruneRemovesOnlyExpired() {
        val banner = Notices.noInternet(false, 0L)
        val usb = Notices.usbFound("32 ГБ", 1, 1, 0L)
        val list = listOf(banner, usb)
        assertEquals(list, Notices.prune(list, Notices.USB_TIMEOUT_MS - 1))
        assertEquals(listOf(banner), Notices.prune(list, Notices.USB_TIMEOUT_MS))
    }

    @Test fun dismissById() {
        val banner = Notices.noInternet(false, 0L)
        assertEquals(emptyList<Notice>(), Notices.dismiss(listOf(banner), Notices.ID_NO_INTERNET))
    }

    @Test fun nextExpiry() {
        val banner = Notices.noInternet(false, 0L)
        val usb = Notices.usbFound("32 ГБ", 1, 1, 0L)
        assertNull(Notices.nextExpiryInMs(listOf(banner), 0L))
        assertEquals(Notices.USB_TIMEOUT_MS - 2_000L, Notices.nextExpiryInMs(listOf(banner, usb), 2_000L))
    }

    @Test fun bannerHintDependsOnLink() {
        assertTrue(Notices.noInternet(viaWifi = false, nowMs = 0L).message.startsWith("Перевірте, чи вставлений кабель"))
        assertTrue(Notices.noInternet(viaWifi = true, nowMs = 0L).message.startsWith("Перевірте Wi-Fi"))
        assertNull(Notices.noInternet(false, 0L).timeoutMs)
    }

    @Test fun usbSummaryFull() =
        assertEquals("USB · 32 ГБ · 214 відео, 1 380 треків", Notices.usbSummary("32 ГБ", 214, 1380))

    @Test fun usbSummarySkipsZeroCounts() {
        assertEquals("USB · 8 ГБ · 3 відео", Notices.usbSummary("8 ГБ", 3, 0))
        assertEquals("USB · 8 ГБ · 21 трек", Notices.usbSummary("8 ГБ", 0, 21))
        assertEquals("USB · 8 ГБ", Notices.usbSummary("8 ГБ", 0, 0))
    }

    @Test fun trackPlurals() {
        assertEquals("трек", Notices.pluralTracks(1))
        assertEquals("треки", Notices.pluralTracks(2))
        assertEquals("треків", Notices.pluralTracks(5))
        assertEquals("треків", Notices.pluralTracks(11))
        assertEquals("треків", Notices.pluralTracks(14))
        assertEquals("трек", Notices.pluralTracks(21))
        assertEquals("треки", Notices.pluralTracks(132))
    }

    @Test fun grouping() {
        assertEquals("999", Notices.grouped(999))
        assertEquals("1 000", Notices.grouped(1000))
        assertEquals("1 234 567", Notices.grouped(1234567))
    }
}
