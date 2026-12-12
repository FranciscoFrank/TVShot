package com.tvshot.launcher.feature.island

import com.tvshot.launcher.core.data.alerts.AlertStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertIslandTest {
    @Test fun calmHasNoItem() {
        assertNull(AlertIsland.item(AlertStatus.Calm, "Волинська область"))
    }

    @Test fun activeItem() {
        val item = AlertIsland.item(AlertStatus.Active(12, 3), "Волинська область")!!
        assertEquals(IslandTone.Alert, item.tone)
        assertEquals("12′", item.compactLabel)
        assertEquals("Повітряна тривога", item.title)
        assertEquals("Волинська обл. · 12 хв", item.subtitle)
        assertEquals(6, item.expandToken)
        assertEquals(10_000L, item.expandMillis)
    }

    @Test fun clearedItem() {
        val item = AlertIsland.item(AlertStatus.Cleared(47, 3), "Волинська область")!!
        assertEquals(IslandTone.Accent, item.tone)
        assertEquals("Відбій тривоги", item.title)
        assertEquals("тривала 47 хв", item.subtitle)
        assertEquals(7, item.expandToken)
        assertEquals(60_000L, item.expandMillis)
    }

    @Test fun clearDiffersFromAlertSoItExpandsAgain() {
        val memory = IslandMemory()
        val alert = AlertIsland.item(AlertStatus.Active(1, 1), "Київ")!!
        val clear = AlertIsland.item(AlertStatus.Cleared(2, 1), "Київ")!!
        assertTrue(memory.claimExpansion(alert))
        assertFalse(memory.claimExpansion(alert.copy(subtitle = "оновлено")))
        assertTrue(memory.claimExpansion(clear))
    }
}
