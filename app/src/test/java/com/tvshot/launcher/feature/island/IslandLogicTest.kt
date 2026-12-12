package com.tvshot.launcher.feature.island

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandLogicTest {
    private fun item(id: String, priority: Int, token: Int = 0) = IslandItem(
        id, IslandGlyph.Siren, IslandTone.Alert, priority, null, "t", "s", "d", token, 1000,
    )

    @Test fun leadIsHighestPriority() {
        val list = listOf(item("a", 10), item("b", 50), item("c", 20))
        assertEquals("b", IslandLogic.lead(list)?.id)
        assertEquals(listOf("b", "c", "a"), IslandLogic.collapsedOrder(list).map { it.id })
        assertNull(IslandLogic.lead(emptyList()))
    }

    @Test fun visibility() {
        assertFalse(IslandUiState.Empty.visible)
        assertTrue(IslandUiState(showDot = true).visible)
        assertTrue(IslandUiState(items = listOf(item("a", 1))).visible)
    }

    @Test fun memoryExpandsOncePerToken() {
        val memory = IslandMemory()
        assertTrue(memory.claimExpansion(item("a", 1, token = 1)))
        assertFalse(memory.claimExpansion(item("a", 1, token = 1)))
        assertTrue(memory.claimExpansion(item("a", 1, token = 2)))
        assertTrue(memory.claimExpansion(item("b", 1, token = 2)))
    }
}
