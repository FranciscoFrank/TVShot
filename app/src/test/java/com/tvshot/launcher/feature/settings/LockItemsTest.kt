package com.tvshot.launcher.feature.settings

import com.tvshot.launcher.core.data.apps.AppEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockItemsTest {
    private fun app(pkg: String, label: String) = AppEntry(pkg, "$pkg.Main", label, isLeanback = true, hasBanner = false)

    @Test
    fun sortedByLabelWithLockedFlagAndExclusion() {
        val items = lockItems(
            listOf(app("c", "chrome"), app("a", "Netflix"), app("me", "TV-Shot"), app("b", "Amazon")),
            locked = setOf("a"),
            excluded = setOf("me"),
        )
        assertEquals(listOf("Amazon", "chrome", "Netflix"), items.map { it.name })
        assertTrue(items.single { it.id == "a" }.locked)
        assertFalse(items.single { it.id == "b" }.locked)
        assertEquals("Ne", items.single { it.id == "a" }.initials)
    }
}
