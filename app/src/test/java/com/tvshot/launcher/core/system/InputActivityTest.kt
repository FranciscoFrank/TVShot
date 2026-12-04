package com.tvshot.launcher.core.system

import org.junit.Assert.assertEquals
import org.junit.Test

class InputActivityTest {
    private var clock = 10_000L
    private val activity = InputActivity { clock }

    @Test
    fun quietBeforeAnyInput() {
        assertEquals(0L, activity.remainingQuiet(1_500L))
    }

    @Test
    fun waitsAfterInput() {
        activity.onInput()
        clock += 400L
        assertEquals(1_100L, activity.remainingQuiet(1_500L))
    }

    @Test
    fun quietAfterTimeout() {
        activity.onInput()
        clock += 2_000L
        assertEquals(0L, activity.remainingQuiet(1_500L))
    }

    @Test
    fun newInputRestartsTheWait() {
        activity.onInput()
        clock += 1_000L
        activity.onInput()
        clock += 1_000L
        assertEquals(500L, activity.remainingQuiet(1_500L))
    }
}
