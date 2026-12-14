package com.tvshot.launcher.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SliderStepTest {
    @Test
    fun stepsWithinRange() {
        assertEquals(3, sliderStep(2, 0..5, right = true))
        assertEquals(1, sliderStep(2, 0..5, right = false))
    }

    @Test
    fun rightStopsAtMaxButStaysOnSlider() {
        assertEquals(5, sliderStep(5, 0..5, right = true))
    }

    @Test
    fun leftAtMinLetsFocusLeave() {
        assertNull(sliderStep(0, 0..5, right = false))
    }
}
