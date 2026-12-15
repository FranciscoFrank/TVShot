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

    private val freqs = listOf(100_000, 250_000, 500_000, 667_000, 1_000_000, 1_512_000)

    @Test
    fun `fast raises the minimum frequency to 500 MHz`() {
        assertEquals(500_000, CpuTuner.targetMinFreq(fast = true, current = 100_000, available = freqs, hwMin = 100_000))
    }

    @Test
    fun `fast keeps a minimum that is already high enough`() {
        assertNull(CpuTuner.targetMinFreq(fast = true, current = 500_000, available = freqs, hwMin = 100_000))
        assertNull(CpuTuner.targetMinFreq(fast = true, current = 667_000, available = freqs, hwMin = 100_000))
    }

    @Test
    fun `fast does nothing without a 500 MHz step`() {
        assertNull(CpuTuner.targetMinFreq(fast = true, current = 100_000, available = listOf(100_000, 667_000), hwMin = 100_000))
    }

    @Test
    fun `off restores the hardware minimum only from our value`() {
        assertEquals(100_000, CpuTuner.targetMinFreq(fast = false, current = 500_000, available = freqs, hwMin = 100_000))
        assertNull(CpuTuner.targetMinFreq(fast = false, current = 667_000, available = freqs, hwMin = 100_000))
        assertNull(CpuTuner.targetMinFreq(fast = false, current = 100_000, available = freqs, hwMin = 100_000))
        assertNull(CpuTuner.targetMinFreq(fast = false, current = 500_000, available = freqs, hwMin = null))
    }

    @Test
    fun `unknown minimum frequency changes nothing`() {
        assertNull(CpuTuner.targetMinFreq(fast = true, current = null, available = freqs, hwMin = 100_000))
    }
}
