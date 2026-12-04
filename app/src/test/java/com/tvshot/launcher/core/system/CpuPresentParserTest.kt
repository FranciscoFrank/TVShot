package com.tvshot.launcher.core.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CpuPresentParserTest {
    @Test fun range() = assertEquals(4, CpuPresentParser.coreCount("0-3\n"))
    @Test fun single() = assertEquals(1, CpuPresentParser.coreCount("0"))
    @Test fun mixed() = assertEquals(3, CpuPresentParser.coreCount("0,2-3"))
    @Test fun empty() = assertNull(CpuPresentParser.coreCount("  \n"))
    @Test fun garbage() = assertNull(CpuPresentParser.coreCount("a-b"))
    @Test fun reversed() = assertNull(CpuPresentParser.coreCount("3-0"))
    @Test fun tooManyDashes() = assertNull(CpuPresentParser.coreCount("0-1-2"))
}
