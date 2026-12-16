package com.tvshot.launcher.feature.island

import com.tvshot.launcher.core.data.alerts.AlertStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.UkText

class AlertIslandTest {
    @Test fun calmHasNoItem() {
        assertNull(AlertIsland.item(AlertStatus.Calm, "Волинська обл."))
    }

    @Test fun activeItem() {
        val item = AlertIsland.item(AlertStatus.Active(12, 3), "Волинська обл.", "Волинська область")!!
        assertEquals(IslandTone.Alert, item.tone)
        assertEquals("12′", UkText.of(item.compactLabel))
        assertEquals("Повітряна тривога", UkText.of(item.title))
        assertEquals("Волинська обл. · 12 хв", UkText.of(item.subtitle))
        assertEquals("Повітряна тривога, Волинська область, 12 хв", UkText.of(item.description))
        assertEquals(6, item.expandToken)
        assertEquals(10_000L, item.expandMillis)
    }

    @Test fun activeItemWithDistrict() {
        val item = AlertIsland.item(
            AlertStatus.Active(12, 1),
            "Ковельський р-н",
            "Ковельський район, Волинська область",
        )!!
        assertEquals("Ковельський р-н · 12 хв", UkText.of(item.subtitle))
        assertEquals("Повітряна тривога, Ковельський район, Волинська область, 12 хв", UkText.of(item.description))
    }

    @Test fun clearedItem() {
        val item = AlertIsland.item(AlertStatus.Cleared(47, 3), "Волинська обл.")!!
        assertEquals(IslandTone.Accent, item.tone)
        assertEquals("Відбій тривоги", UkText.of(item.title))
        assertEquals("тривала 47 хв", UkText.of(item.subtitle))
        assertEquals(7, item.expandToken)
        assertEquals(60_000L, item.expandMillis)
    }

    @Test fun clearDiffersFromAlertSoItExpandsAgain() {
        val memory = IslandMemory()
        val alert = AlertIsland.item(AlertStatus.Active(1, 1), "м. Київ")!!
        val clear = AlertIsland.item(AlertStatus.Cleared(2, 1), "м. Київ")!!
        assertTrue(memory.claimExpansion(alert))
        assertFalse(memory.claimExpansion(alert.copy(subtitle = UiText.Raw("оновлено"))))
        assertTrue(memory.claimExpansion(clear))
    }
}
