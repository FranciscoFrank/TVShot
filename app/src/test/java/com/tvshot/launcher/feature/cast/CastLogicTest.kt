package com.tvshot.launcher.feature.cast

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import org.junit.Assert.assertEquals
import org.junit.Test

class CastLogicTest {
    @Test
    fun `airscreen wins over system miracast`() {
        val r = CastLogic.receiver(setOf(CastLogic.MIRACAST, CastLogic.AIRSCREEN))
        assertEquals(CastReceiver.AirScreen, r)
    }

    @Test
    fun `system miracast when airscreen is missing`() {
        assertEquals(CastReceiver.Miracast, CastLogic.receiver(setOf(CastLogic.MIRACAST, "x")))
        assertEquals(CastReceiver.None, CastLogic.receiver(setOf("x")))
    }

    @Test
    fun `miracast shows the wifi direct name`() {
        val s = CastLogic.state(CastReceiver.Miracast, "MXQ Pro", "SamsungDisplay[Miracast]")
        assertEquals("SamsungDisplay[Miracast]", s.deviceName)
        assertEquals(UiText.res(R.string.cast_step_pick_name, "SamsungDisplay[Miracast]"), s.platforms[1].steps.last())
    }

    @Test
    fun `miracast without p2p name falls back to device name`() {
        assertEquals("MXQ Pro", CastLogic.state(CastReceiver.Miracast, "MXQ Pro", null).deviceName)
    }

    @Test
    fun `iphone needs airscreen unless it is installed`() {
        val miracast = CastLogic.state(CastReceiver.Miracast, "MXQ Pro", "p2p")
        assertEquals(1, miracast.platforms[0].steps.size)
        assertEquals(UiText.res(R.string.cast_step_need_receiver), miracast.platforms[0].steps[0])
        val air = CastLogic.state(CastReceiver.AirScreen, "MXQ Pro", "p2p")
        assertEquals(3, air.platforms[0].steps.size)
        assertEquals("MXQ Pro", air.deviceName)
    }
}
