package com.tvshot.launcher.feature.idle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class BurnInShiftTest {

    @Test
    fun stepZero_hasNoShift() {
        assertEquals(ShiftOffset.Zero, BurnInShift.offsetFor(0))
    }

    @Test
    fun offsets_stayWithinBounds_forPositiveAndNegativeSteps() {
        val maxX = BurnInShift.AMPLITUDE_X * BurnInShift.UNIT_DP
        val maxY = BurnInShift.AMPLITUDE_Y * BurnInShift.UNIT_DP
        for (step in -500L..500L) {
            val o = BurnInShift.offsetFor(step)
            assertTrue("dx at $step = ${o.dx}", abs(o.dx) <= maxX)
            assertTrue("dy at $step = ${o.dy}", abs(o.dy) <= maxY)
        }
    }

    @Test
    fun neighbouringSteps_moveByAtMostOneUnitPerAxis() {
        for (step in -200L..200L) {
            val a = BurnInShift.offsetFor(step)
            val b = BurnInShift.offsetFor(step + 1)
            assertTrue(abs(a.dx - b.dx) <= BurnInShift.UNIT_DP)
            assertTrue(abs(a.dy - b.dy) <= BurnInShift.UNIT_DP)
        }
    }

    @Test
    fun path_reachesAllExtremes() {
        val all = (0L..400L).map { BurnInShift.offsetFor(it) }
        val maxX = BurnInShift.AMPLITUDE_X * BurnInShift.UNIT_DP
        val maxY = BurnInShift.AMPLITUDE_Y * BurnInShift.UNIT_DP
        assertTrue(all.any { it.dx == maxX } && all.any { it.dx == -maxX })
        assertTrue(all.any { it.dy == maxY } && all.any { it.dy == -maxY })
    }

    @Test
    fun path_visitsManyDistinctPositions() {
        assertTrue((0L..120L).map { BurnInShift.offsetFor(it) }.toSet().size > 60)
    }

    @Test
    fun offsets_arePeriodic() {
        val period = 4L * BurnInShift.AMPLITUDE_X * 4 * BurnInShift.AMPLITUDE_Y // кратне обох періодів
        for (step in 0L..40L) {
            assertEquals(BurnInShift.offsetFor(step), BurnInShift.offsetFor(step + period))
        }
    }

    @Test
    fun function_isDeterministic() {
        assertEquals(BurnInShift.offsetFor(37), BurnInShift.offsetFor(37))
    }

    @Test
    fun zeroAmplitude_meansNoShiftOnThatAxis() {
        val o = BurnInShift.offsetFor(7, amplitudeX = 0, amplitudeY = 3)
        assertEquals(0, o.dx)
    }

    @Test
    fun stepFor_countsWholeIntervals() {
        assertEquals(0L, BurnInShift.stepFor(-5))
        assertEquals(0L, BurnInShift.stepFor(0))
        assertEquals(0L, BurnInShift.stepFor(BurnInShift.INTERVAL_MILLIS - 1))
        assertEquals(1L, BurnInShift.stepFor(BurnInShift.INTERVAL_MILLIS))
        assertEquals(5L, BurnInShift.stepFor(5_500, intervalMillis = 1_000))
    }
}
