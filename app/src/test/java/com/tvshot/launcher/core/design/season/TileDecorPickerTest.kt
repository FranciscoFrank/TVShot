package com.tvshot.launcher.core.design.season

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TileDecorPickerTest {
    @Test
    fun countIsBetweenOneAndNMinusOne() {
        for (n in 2..8) {
            for (seed in 202601L..202652L) {
                val p = TileDecorPicker.pick(n, seed)
                assertTrue("n=$n seed=$seed $p", p.size in 1 until n)
                assertTrue(p.all { it in 0 until n })
            }
        }
    }

    @Test
    fun edgeCounts() {
        assertEquals(emptySet<Int>(), TileDecorPicker.pick(0, 1L))
        assertEquals(setOf(0), TileDecorPicker.pick(1, 1L))
    }

    @Test
    fun sameWeekSameChoice() {
        val mon = LocalDate.of(2026, 12, 14)
        val sun = LocalDate.of(2026, 12, 20)
        assertEquals(TileDecorPicker.weekSeed(mon), TileDecorPicker.weekSeed(sun))
        assertEquals(TileDecorPicker.pick(5, TileDecorPicker.weekSeed(mon)), TileDecorPicker.pick(5, TileDecorPicker.weekSeed(sun)))
        assertNotEquals(TileDecorPicker.weekSeed(sun), TileDecorPicker.weekSeed(sun.plusDays(1)))
    }

    @Test
    fun choiceVariesAcrossWeeks() {
        val choices = (202601L..202652L).map { TileDecorPicker.pick(5, it) }.toSet()
        assertTrue("only ${choices.size} distinct", choices.size >= 5)
    }

    @Test
    fun weekSeedUsesIsoYear() {
        // 2026-12-31 (четвер) — тиждень 53 2026 року, 2027-01-01 — той самий ISO-тиждень.
        assertEquals(TileDecorPicker.weekSeed(LocalDate.of(2026, 12, 31)), TileDecorPicker.weekSeed(LocalDate.of(2027, 1, 1)))
    }
}
