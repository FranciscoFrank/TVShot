package com.tvshot.launcher.core.system.cec

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText

class Ps3LogicTest {
    @Test
    fun framesMatchVerifiedBytes() {
        assertEquals("48 8f", Ps3Logic.givePowerStatus(8))
        assertEquals("4b 8c", Ps3Logic.giveVendorId(0xB))
        assertEquals("48 83", Ps3Logic.givePhysicalAddress(8))
        assertEquals("48 36", Ps3Logic.standby(8))
        assertEquals(listOf("48 44 6d", "48 45"), Ps3Logic.powerOn(8))
    }

    @Test
    fun toggleDependsOnState() {
        assertEquals(listOf("48 44 6d", "48 45"), Ps3Logic.toggleFrames(Ps3Power.Standby, 8))
        assertEquals(listOf("48 36"), Ps3Logic.toggleFrames(Ps3Power.On, 8))
        assertNull(Ps3Logic.toggleFrames(Ps3Power.Unknown, 8))
        assertNull(Ps3Logic.toggleFrames(null, 8))
    }

    @Test
    fun indicatorVisibility() {
        assertTrue(Ps3Logic.indicatorVisible(true, Ps3Power.Standby))
        assertFalse(Ps3Logic.indicatorVisible(false, Ps3Power.On))
        assertFalse(Ps3Logic.indicatorVisible(true, null))
    }

    @Test
    fun texts() {
        assertEquals("PS3 вмикається. Перемкніть телевізор на HDMI 2", UkText.of(Ps3Logic.powerOnNotice(2)))
        assertEquals("вимк.", UkText.of(Ps3Logic.stateText(Ps3Power.Standby)))
        assertNull(Ps3Logic.stateText(Ps3Power.Unknown))
    }
}
