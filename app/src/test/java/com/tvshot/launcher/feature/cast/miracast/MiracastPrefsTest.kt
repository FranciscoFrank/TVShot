package com.tvshot.launcher.feature.cast.miracast

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MiracastPrefsTest {
    private val pixel = TrustedDevice("aa:bb:cc:00:11:22", "Pixel 8")
    private val galaxy = TrustedDevice("66:b5:f2:0c:3e:09", "User - Kolia")

    @Test
    fun trustRoundTripsAndDropsBrokenLines() {
        val raw = MiracastTrust.encode(listOf(pixel, galaxy.copy(name = "Tab\tname")))
        val back = MiracastTrust.decode(raw + "\nbroken line\n\t no address")
        assertEquals(listOf(pixel, galaxy.copy(name = "Tab name")), back)
        assertEquals(emptyList<TrustedDevice>(), MiracastTrust.decode(""))
    }

    @Test
    fun trustAddReplacesSameAddressIgnoringCase() {
        val list = MiracastTrust.add(listOf(pixel), pixel.copy(address = pixel.address.uppercase(), name = "Pixel"))
        assertEquals(1, list.size)
        assertEquals("Pixel", list.single().name)
        assertTrue(MiracastTrust.isTrusted(list, "AA:BB:CC:00:11:22"))
        assertFalse(MiracastTrust.isTrusted(list, ""))
        assertEquals(emptyList<TrustedDevice>(), MiracastTrust.remove(list, pixel))
    }

    @Test
    fun namesAreLimitedTo32Utf8Bytes() {
        assertEquals(MiracastNames.Result.Ok("MXQ Pro · вітальня"), MiracastNames.validate("  MXQ Pro  ·  вітальня "))
        assertEquals(MiracastNames.Result.Empty, MiracastNames.validate("   "))
        // 17 кириличних літер = 34 байти.
        assertEquals(MiracastNames.Result.TooLong, MiracastNames.validate("ааааааааааааааааа"))
        assertEquals(MiracastNames.Result.Ok("а".repeat(16)), MiracastNames.validate("а".repeat(16)))
        assertEquals(32 - 6, MiracastNames.bytesLeft("TV box"))
        assertEquals(-2, MiracastNames.bytesLeft("а".repeat(17)))
    }

    @Test
    fun endNotesAreHuman() {
        assertEquals(
            UiText.res(R.string.cast_end_stopped, UiText.Raw("Pixel 8")),
            MiracastLogic.endNote(MiracastEvent.Ended(pixel, MiracastEnd.Stopped, "notifyWfdError")),
        )
        assertEquals(
            UiText.res(R.string.cast_end_failed, UiText.res(R.string.cast_device_unknown)),
            MiracastLogic.endNote(MiracastEvent.Ended(null, MiracastEnd.Failed, "no ip")),
        )
    }
}
