package com.tvshot.launcher.feature.home

import com.tvshot.launcher.core.system.cec.Ps3Power
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Ps3ChipTest {
    @Test
    fun hiddenWithoutCecOrReply() {
        assertNull(ps3Chip(available = false, power = Ps3Power.On))
        assertNull(ps3Chip(available = true, power = null))
        assertNull(ps3Chip(available = true, power = Ps3Power.Unknown))
    }

    @Test
    fun showsOnAndStandby() {
        assertEquals(Ps3ChipState(on = true, stateText = "увімк."), ps3Chip(true, Ps3Power.On))
        assertEquals(Ps3ChipState(on = false, stateText = "вимк."), ps3Chip(true, Ps3Power.Standby))
    }
}
