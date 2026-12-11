package com.tvshot.launcher.core.system.cpu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CpuTunerTest {
    private val all = listOf("hotplug", "interactive", "performance")

    @Test
    fun `fast switches stock governor to interactive`() {
        assertEquals("interactive", CpuTuner.target(fast = true, current = "hotplug", available = all))
    }

    @Test
    fun `fast does nothing when already interactive`() {
        assertNull(CpuTuner.target(fast = true, current = "interactive", available = all))
    }

    @Test
    fun `fast does nothing when interactive is missing`() {
        assertNull(CpuTuner.target(fast = true, current = "hotplug", available = listOf("hotplug")))
    }

    @Test
    fun `off restores stock only from our governor`() {
        assertEquals("hotplug", CpuTuner.target(fast = false, current = "interactive", available = all))
        assertNull(CpuTuner.target(fast = false, current = "performance", available = all))
        assertNull(CpuTuner.target(fast = false, current = "hotplug", available = all))
    }

    @Test
    fun `unknown current governor changes nothing`() {
        assertNull(CpuTuner.target(fast = true, current = null, available = all))
    }
}
