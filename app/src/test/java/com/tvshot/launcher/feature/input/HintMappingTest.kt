package com.tvshot.launcher.feature.input

import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.core.design.HintKind
import com.tvshot.launcher.core.design.KeyHint
import com.tvshot.launcher.core.design.OwnerTracker
import com.tvshot.launcher.core.design.resolveHintKind
import androidx.compose.ui.semantics.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HintMappingTest {
    private fun keys(h: List<KeyHint>) = h.map { it.key }

    @Test
    fun tileHintsPerInputMode() {
        assertEquals(listOf("OK", "OK утрим.", "☰"), keys(HintMapping.hints(HintKind.Tile, InputMode.Remote)))
        assertEquals(listOf("ЛКМ", "ПКМ", "⇕"), keys(HintMapping.hints(HintKind.Tile, InputMode.Mouse)))
        assertEquals("Enter", HintMapping.hints(HintKind.Tile, InputMode.Keyboard)[1].key)
    }

    @Test
    fun everyKindHasRemoteHints() {
        for (kind in HintKind.entries) {
            assertTrue(kind.name, HintMapping.hints(kind, InputMode.Remote).isNotEmpty())
        }
    }

    @Test
    fun adaptTranslatesScreenHints() {
        val screen = listOf(KeyHint("OK", "вибрати"), KeyHint("Back", "закрити"), KeyHint("☰", "меню"))
        assertEquals(screen, HintMapping.adapt(screen, InputMode.Remote))
        assertEquals(listOf("Enter", "Esc", "☰"), keys(HintMapping.adapt(screen, InputMode.Keyboard)))
        assertEquals(listOf("ЛКМ", "☰"), keys(HintMapping.adapt(screen, InputMode.Mouse)))
    }

    @Test
    fun rootScreenDropsBackHint() {
        val generic = HintMapping.hints(HintKind.Generic, InputMode.Remote)
        assertEquals(listOf("OK"), keys(HintMapping.withoutBack(generic)))
        val kb = HintMapping.hints(HintKind.Generic, InputMode.Keyboard)
        assertFalse("Esc" in keys(HintMapping.withoutBack(kb)))
    }

    @Test
    fun simpleModeAlwaysShowsHints() {
        assertTrue(HintMapping.visible(UiMode.Simple, showHintsSetting = false))
        assertFalse(HintMapping.visible(UiMode.Advanced, showHintsSetting = false))
        assertTrue(HintMapping.visible(UiMode.Advanced, showHintsSetting = true))
    }

    @Test
    fun hintKindFromRole() {
        assertEquals(HintKind.Toggle, resolveHintKind(null, Role.Switch, hasLongClick = false))
        assertEquals(HintKind.Choice, resolveHintKind(null, Role.Tab, hasLongClick = false))
        assertEquals(HintKind.Tile, resolveHintKind(null, Role.Button, hasLongClick = true))
        assertEquals(HintKind.Generic, resolveHintKind(null, Role.Button, hasLongClick = false))
        assertEquals(HintKind.MediaCard, resolveHintKind(HintKind.MediaCard, Role.Switch, hasLongClick = true))
    }

    @Test
    fun staleBlurDoesNotClearNewOwner() {
        val t = OwnerTracker<HintKind>()
        val a = Any()
        val b = Any()
        t.acquire(a, HintKind.Tile)
        t.acquire(b, HintKind.Toggle)
        assertFalse(t.release(a))
        assertTrue(t.release(b))
    }
}
