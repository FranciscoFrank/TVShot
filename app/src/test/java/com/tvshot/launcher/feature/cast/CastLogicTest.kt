package com.tvshot.launcher.feature.cast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        assertTrue(s.platforms[1].steps.last().contains("SamsungDisplay[Miracast]"))
    }

    @Test
    fun `miracast without p2p name falls back to device name`() {
        assertEquals("MXQ Pro", CastLogic.state(CastReceiver.Miracast, "MXQ Pro", null).deviceName)
    }

    @Test
    fun `iphone needs airscreen unless it is installed`() {
        val miracast = CastLogic.state(CastReceiver.Miracast, "MXQ Pro", "p2p")
        assertEquals(1, miracast.platforms[0].steps.size)
        assertTrue(miracast.platforms[0].steps[0].contains("AirScreen"))
        val air = CastLogic.state(CastReceiver.AirScreen, "MXQ Pro", "p2p")
        assertEquals(3, air.platforms[0].steps.size)
        assertEquals("MXQ Pro", air.deviceName)
    }
}
