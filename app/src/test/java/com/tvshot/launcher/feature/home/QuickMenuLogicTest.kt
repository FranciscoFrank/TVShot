package com.tvshot.launcher.feature.home

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickMenuLogicTest {
    private val base = QuickMenuState(528, 818, listOf("YouTube", "Chrome", "Netflix"), 120)

    @Test fun usedAfterFreeSubtracts() = assertEquals(408, QuickMenuLogic.usedAfterFree(base.copy(freedMb = 120)))
    @Test fun usedBeforeFreeUnchanged() = assertEquals(528, QuickMenuLogic.usedAfterFree(base))
    @Test fun usedNeverNegative() = assertEquals(0, QuickMenuLogic.usedAfterFree(base.copy(freedMb = 9999)))
    @Test fun negativeFreedIgnored() = assertEquals(528, QuickMenuLogic.usedAfterFree(base.copy(freedMb = -50)))

    @Test fun memoryText() = assertEquals(UiText.res(R.string.home_quick_memory, 528, 818), QuickMenuLogic.memoryText(528, 818))
    @Test fun fraction() = assertEquals(0.645f, QuickMenuLogic.memoryFraction(528, 818), 0.001f)
    @Test fun fractionClamped() {
        assertEquals(1f, QuickMenuLogic.memoryFraction(900, 818), 0f)
        assertEquals(0f, QuickMenuLogic.memoryFraction(10, 0), 0f)
    }

    @Test fun backgroundList() {
        assertEquals(UiText.res(R.string.home_quick_bg_list, "YouTube, Chrome, Netflix"), QuickMenuLogic.backgroundText(base.backgroundApps!!))
        assertEquals(UiText.res(R.string.home_quick_bg_none), QuickMenuLogic.backgroundText(emptyList()))
        assertEquals(UiText.res(R.string.home_quick_bg_more, "A, B, C", 2), QuickMenuLogic.backgroundText(listOf("A", "B", "C", "D", "E")))
    }

    @Test fun texts() {
        assertEquals(UiText.res(R.string.home_quick_estimate, 120), QuickMenuLogic.estimateText(120))
        assertEquals(UiText.res(R.string.home_quick_freed, 120), QuickMenuLogic.freedText(120))
        assertEquals(UiText.res(R.string.home_quick_mode_simple), QuickMenuLogic.modeLabel(false))
        assertEquals(UiText.res(R.string.home_quick_mode_advanced), QuickMenuLogic.modeLabel(true))
    }

    @Test fun freeStateAndClosing() {
        assertFalse(QuickMenuLogic.freeMemoryDone(base))
        assertTrue(QuickMenuLogic.freeMemoryDone(base.copy(freedMb = 0)))
        assertFalse(QuickMenuLogic.closesMenu(QuickAction.FreeMemory))
        assertTrue(QuickMenuLogic.closesMenu(QuickAction.Sleep))
        assertTrue(QuickMenuLogic.closesMenu(QuickAction.ToggleMode))
    }

    @Test
    fun pinTagOnlyWhenEnteringAdvanced() {
        assertEquals("PIN", QuickMenuLogic.modeTag(advanced = false))
        assertEquals(null, QuickMenuLogic.modeTag(advanced = true))
    }
}

class MenuKeyToggleTest {
    @Test
    fun keyUpOfOpeningPressDoesNotClose() {
        val t = MenuKeyToggle()
        assertFalse(t.onMenuKey(down = false, repeatCount = 0))
    }

    @Test
    fun heldOpeningPressDoesNotArm() {
        val t = MenuKeyToggle()
        assertFalse(t.onMenuKey(down = true, repeatCount = 3))
        assertFalse(t.onMenuKey(down = false, repeatCount = 0))
    }

    @Test
    fun secondPressCloses() {
        val t = MenuKeyToggle()
        t.onMenuKey(down = false, repeatCount = 0)
        assertFalse(t.onMenuKey(down = true, repeatCount = 0))
        assertTrue(t.onMenuKey(down = false, repeatCount = 0))
    }
}
