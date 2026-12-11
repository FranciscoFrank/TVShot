package com.tvshot.launcher.core.data.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class HiddenAppsTest {
    private fun app(p: String) = AppEntry(p, "$p.Main", p, isLeanback = true, hasBanner = false)

    @Test
    fun codecRoundTripIsSorted() {
        assertEquals("a.b,c.d", HiddenCodec.encode(setOf("c.d", "a.b")))
        assertEquals(setOf("a.b", "c.d"), HiddenCodec.decode(HiddenCodec.encode(setOf("c.d", "a.b"))))
    }

    @Test
    fun codecHandlesEmptyBlanksAndDuplicates() {
        assertEquals("", HiddenCodec.encode(emptySet()))
        assertEquals(emptySet<String>(), HiddenCodec.decode(""))
        assertEquals(setOf("a", "b"), HiddenCodec.decode("a, ,b,a"))
    }

    @Test
    fun visibleAndHiddenListsSplitApps() {
        val apps = listOf(app("a"), app("b"), app("c"))
        assertEquals(listOf(app("a"), app("c")), visibleApps(apps, setOf("b", "not.installed")))
        assertEquals(listOf(app("b")), hiddenApps(apps, setOf("b", "not.installed")))
        assertEquals(apps, visibleApps(apps, emptySet()))
        assertEquals(emptyList<AppEntry>(), hiddenApps(apps, emptySet()))
    }
}
