package com.tvshot.launcher.feature.home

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

    @Test fun memoryText() = assertEquals("528 / 818 МБ", QuickMenuLogic.memoryText(528, 818))
    @Test fun fraction() = assertEquals(0.645f, QuickMenuLogic.memoryFraction(528, 818), 0.001f)
    @Test fun fractionClamped() {
        assertEquals(1f, QuickMenuLogic.memoryFraction(900, 818), 0f)
        assertEquals(0f, QuickMenuLogic.memoryFraction(10, 0), 0f)
    }

    @Test fun backgroundList() {
        assertEquals("У фоні: YouTube, Chrome, Netflix", QuickMenuLogic.backgroundText(base.backgroundApps!!))
        assertEquals("У фоні нічого немає", QuickMenuLogic.backgroundText(emptyList()))
        assertEquals("У фоні: A, B, C і ще 2", QuickMenuLogic.backgroundText(listOf("A", "B", "C", "D", "E")))
    }

    @Test fun texts() {
        assertEquals("~120 МБ", QuickMenuLogic.estimateText(120))
        assertEquals("Звільнено 120 МБ", QuickMenuLogic.freedText(120))
        assertEquals("Режим: Простий", QuickMenuLogic.modeLabel(false))
        assertEquals("Режим: Розширений", QuickMenuLogic.modeLabel(true))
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
