package com.tvshot.launcher.feature.island

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.tvshot.launcher.core.i18n.UiText

class IslandLogicTest {
    private fun item(id: String, priority: Int, token: Int = 0) = IslandItem(
        id, IslandGlyph.Siren, IslandTone.Alert, priority, null, UiText.Raw("t"), UiText.Raw("s"), UiText.Raw("d"), token, 1000,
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

    @Test fun segmentsKeepAlertSlotOnTopWithCalmSiren() {
        val calm = AlertIsland.calm("Луцький р-н")
        val station = item(EcoFlowIsland.ID, 40)
        // Спокій + станція: сирена не зникає, станція під нею.
        val s = IslandUiState(items = listOf(station), showDot = true, calm = calm)
        assertEquals(listOf(AlertIsland.ID, EcoFlowIsland.ID), IslandLogic.segments(s).map { it.id })
        assertEquals(IslandTone.Calm, IslandLogic.segments(s)[0].tone)
        // Сирену в спокої вимкнено — лише станція.
        assertEquals(listOf(EcoFlowIsland.ID), IslandLogic.segments(s.copy(showDot = false)).map { it.id })
        // Тривога займає місце сирени, навіть якщо проблема станції теж важлива.
        val alert = item(AlertIsland.ID, 100)
        val busy = IslandUiState(items = listOf(item(EcoFlowIsland.ID, 95), alert), showDot = true, calm = calm)
        assertEquals(listOf(AlertIsland.ID, EcoFlowIsland.ID), IslandLogic.segments(busy).map { it.id })
        assertEquals(IslandTone.Alert, IslandLogic.segments(busy)[0].tone)
    }

    @Test fun badgeShowsOnlyAirAlert() {
        val lowStation = item(EcoFlowIsland.ID, 95) // тон Alert, але це не тривога
        assertTrue(IslandLogic.badgeItems(IslandUiState(items = listOf(lowStation))).isEmpty())
        val alert = item(AlertIsland.ID, 100)
        assertEquals(listOf(alert), IslandLogic.badgeItems(IslandUiState(items = listOf(lowStation, alert))))
        val clear = alert.copy(tone = IslandTone.Accent) // відбій
        assertTrue(IslandLogic.badgeItems(IslandUiState(items = listOf(clear))).isEmpty())
    }

    @Test fun memoryExpandsOncePerToken() {
        val memory = IslandMemory()
        assertTrue(memory.claimExpansion(item("a", 1, token = 1)))
        assertFalse(memory.claimExpansion(item("a", 1, token = 1)))
        assertTrue(memory.claimExpansion(item("a", 1, token = 2)))
        assertTrue(memory.claimExpansion(item("b", 1, token = 2)))
    }
}
