package com.tvshot.launcher.feature.input

import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.core.i18n.UiText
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
    private fun keys(h: List<HintSpec>) = h.map { it.key }
    private fun raw(vararg k: String) = k.map { UiText.Raw(it) }
    private val lmb = UiText.res(R.string.input_key_mouse_left)

    @Test
    fun tileHintsPerInputMode() {
        assertEquals(listOf(UiText.Raw("OK"), UiText.res(R.string.input_key_ok_hold), UiText.Raw("☰")), keys(HintMapping.hints(HintKind.Tile, InputMode.Remote)))
        assertEquals(listOf(lmb, UiText.res(R.string.input_key_mouse_right), UiText.Raw("⇕")), keys(HintMapping.hints(HintKind.Tile, InputMode.Mouse)))
        assertEquals(UiText.Raw("Enter"), HintMapping.hints(HintKind.Tile, InputMode.Keyboard)[1].key)
    }

    @Test
    fun everyKindHasRemoteHints() {
        for (kind in HintKind.entries) {
            assertTrue(kind.name, HintMapping.hints(kind, InputMode.Remote).isNotEmpty())
        }
    }

    @Test
    fun adaptTranslatesScreenHints() {
        val screen = listOf(KeyHint("OK", "select"), KeyHint("Back", "close"), KeyHint("☰", "menu"))
        assertEquals(raw("OK", "Back", "☰"), keys(HintMapping.adapt(screen, InputMode.Remote)))
        assertEquals(raw("Enter", "Esc", "☰"), keys(HintMapping.adapt(screen, InputMode.Keyboard)))
        assertEquals(listOf(lmb, UiText.Raw("☰")), keys(HintMapping.adapt(screen, InputMode.Mouse)))
        assertEquals(UiText.Raw("select"), HintMapping.adapt(screen, InputMode.Mouse)[0].label)
    }

    @Test
    fun rootScreenDropsBackHint() {
        val generic = HintMapping.hints(HintKind.Generic, InputMode.Remote)
        assertEquals(raw("OK"), keys(HintMapping.withoutBack(generic)))
        val kb = HintMapping.hints(HintKind.Generic, InputMode.Keyboard)
        assertFalse(UiText.Raw("Esc") in keys(HintMapping.withoutBack(kb)))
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
