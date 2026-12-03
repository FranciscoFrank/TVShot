package com.tvshot.launcher.core.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MemInfoParserTest {

    private val fixture = SystemTestData.fixtureText("meminfo.txt")

    @Test
    fun usesMemAvailableWhenPresent() {
        val info = MemInfoParser.parse(fixture)!!
        assertTrue(info.usesMemAvailable)
        assertEquals(837628L * 1024, info.totalBytes)
        assertEquals(345944L * 1024, info.availableBytes)
    }

    @Test
    fun fallsBackToFreeBuffersCachedWithoutMemAvailable() {
        val withoutAvailable = fixture.lineSequence()
            .filterNot { it.startsWith("MemAvailable:") }
            .joinToString("\n")
        val info = MemInfoParser.parse(withoutAvailable)!!
        assertFalse(info.usesMemAvailable)
        assertEquals(837628L * 1024, info.totalBytes)
        // MemFree 61548 + Buffers 6164 + Cached 286076 (kB)
        assertEquals((61548L + 6164L + 286076L) * 1024, info.availableBytes)
    }

    @Test
    fun missingMemTotalGivesNull() {
        assertNull(MemInfoParser.parse("MemFree: 100 kB\nCached: 10 kB"))
    }

    @Test
    fun missingFallbackFieldsGiveNull() {
        assertNull(MemInfoParser.parse("MemTotal: 1000 kB\nBuffers: 10 kB"))
    }
}
