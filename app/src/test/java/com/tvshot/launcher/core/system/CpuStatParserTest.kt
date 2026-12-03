package com.tvshot.launcher.core.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CpuStatParserTest {

    private val stat1 = CpuStatParser.parse(SystemTestData.fixtureText("stat_1.txt"))
    private val stat2 = CpuStatParser.parse(SystemTestData.fixtureText("stat_2.txt"))

    @Test
    fun parsesOnlyOnlineCoresFromDevice() {
        // На приставці онлайн лише cpu0 (cpu1..3 offline), агрегатний рядок `cpu` ігнорується.
        assertEquals(setOf(0), stat1.keys)
        val cpu0 = stat1.getValue(0)
        assertEquals(38436L, cpu0.user)
        assertEquals(6184L, cpu0.nice)
        assertEquals(83394L, cpu0.system)
        assertEquals(623666L, cpu0.idle)
        assertEquals(5689L, cpu0.iowait)
        assertEquals(4823L, cpu0.softirq)
    }

    @Test
    fun perCoreLoadFromDeltasIsWithinRange() {
        val load = CpuStatParser.cpuLoad(stat1, stat2)
        assertEquals(stat1.size, load.size)
        val value = load.single()
        assertTrue(value != null && value in 0f..1f)
    }

    @Test
    fun perCoreLoadMatchesHandComputedDelta() {
        // cpu0: Δtotal = 216 jiffies, Δbusy = 48 → 48 / 216
        val value = CpuStatParser.cpuLoad(stat1, stat2).single()!!
        assertEquals(48f / 216f, value, 1e-4f)
    }

    @Test
    fun zeroDeltaGivesNullNotCrash() {
        assertEquals(listOf(null), CpuStatParser.cpuLoad(stat1, stat1))
    }

    @Test
    fun offlineCoreIsNullWhenMissingFromOneSample() {
        val prev = CpuStatParser.parse(
            """
            cpu  100 0 100 800 0 0 0 0 0 0
            cpu0 50 0 50 400 0 0 0 0 0 0
            cpu1 25 0 25 200 0 0 0 0 0 0
            cpu2 25 0 25 200 0 0 0 0 0 0
            """.trimIndent(),
        )
        // cpu1 і cpu2 пропали (offline), cpu0 лишився.
        val cur = CpuStatParser.parse(
            """
            cpu  150 0 150 900 0 0 0 0 0 0
            cpu0 75 0 75 450 0 0 0 0 0 0
            """.trimIndent(),
        )
        val load = CpuStatParser.cpuLoad(prev, cur)
        assertEquals(3, load.size)
        assertTrue(load[0] != null)
        assertNull(load[1])
        assertNull(load[2])
    }

    @Test
    fun counterResetGivesNull() {
        val before = CpuStatParser.parse("cpu0 1000 0 0 0 0 0 0 0")
        val after = CpuStatParser.parse("cpu0 10 0 0 0 0 0 0 0")
        assertEquals(listOf<Float?>(null), CpuStatParser.cpuLoad(before, after))
    }

    @Test
    fun loadIsClampedToOne() {
        // Idle не змінився, але user виріс більше, ніж Δtotal, якщо взяти busy неправильно.
        val before = CpuStatParser.parse("cpu0 0 0 0 100 0 0 0 0")
        val after = CpuStatParser.parse("cpu0 200 0 0 100 0 0 0 0")
        assertEquals(1f, CpuStatParser.cpuLoad(before, after).single()!!, 0f)
    }

    @Test
    fun shortLinesAreZeroPadded() {
        // Старіші ядра можуть віддавати менше колонок; відсутні трактуються як 0.
        val parsed = CpuStatParser.parse("cpu0 10 0 5 85")
        assertEquals(100L, parsed.getValue(0).total)
        assertEquals(0L, parsed.getValue(0).steal)
    }
}
