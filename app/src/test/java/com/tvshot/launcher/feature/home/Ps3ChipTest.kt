package com.tvshot.launcher.feature.home

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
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
        assertEquals(Ps3ChipState(on = true, stateText = UiText.res(R.string.core_ps3_on)), ps3Chip(true, Ps3Power.On))
        assertEquals(Ps3ChipState(on = false, stateText = UiText.res(R.string.core_ps3_off)), ps3Chip(true, Ps3Power.Standby))
    }
}

class QuickMenuPs3Test {
    @Test
    fun labelDependsOnPower() {
        assertEquals(UiText.res(R.string.home_quick_ps3_on), QuickMenuLogic.ps3Label(Ps3Power.Standby))
        assertEquals(UiText.res(R.string.home_quick_ps3_off), QuickMenuLogic.ps3Label(Ps3Power.On))
        assertNull(QuickMenuLogic.ps3Label(Ps3Power.Unknown))
        assertNull(QuickMenuLogic.ps3Label(null))
    }

    @Test
    fun actionClosesMenu() {
        org.junit.Assert.assertTrue(QuickMenuLogic.closesMenu(QuickAction.Ps3))
    }

    @Test
    fun ps3NoticeExpires() {
        val n = Notices.ps3("PS3 вимикається", nowMs = 1_000L)
        assertEquals(NoticeKind.Ps3, n.kind)
        assertEquals(Notices.PS3_TIMEOUT_MS, n.timeoutMs)
        org.junit.Assert.assertTrue(n.isExpired(1_000L + Notices.PS3_TIMEOUT_MS))
    }
}
