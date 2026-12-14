package com.tvshot.launcher.core.system

import org.junit.Assert.assertEquals
import org.junit.Test

class IdleTimeoutTest {
    @Test
    fun exactValuesMapToThemselves() {
        IdleTimeout.entries.forEach { assertEquals(it, IdleTimeout.nearest(it.millis)) }
    }

    @Test
    fun foreignValuesSnapToNearestOption() {
        // Системні значення з TvSettings, яких немає в нашому списку.
        assertEquals(IdleTimeout.Minutes5, IdleTimeout.nearest(60_000))
        assertEquals(IdleTimeout.Minutes30, IdleTimeout.nearest(25 * 60_000))
        assertEquals(IdleTimeout.Hour1, IdleTimeout.nearest(Int.MAX_VALUE))
    }
}
