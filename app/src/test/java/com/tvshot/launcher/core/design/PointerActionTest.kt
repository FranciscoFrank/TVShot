package com.tvshot.launcher.core.design

import org.junit.Assert.assertEquals
import org.junit.Test

class PointerActionTest {
    @Test
    fun leftClickIsOk() {
        assertEquals(PointerAction.Click, pointerAction(secondary = false, hasLongClick = false))
        assertEquals(PointerAction.Click, pointerAction(secondary = false, hasLongClick = true))
    }

    @Test
    fun rightClickOpensActionMenuLikeLongOk() {
        assertEquals(PointerAction.LongClick, pointerAction(secondary = true, hasLongClick = true))
    }

    @Test
    fun rightClickWithoutMenuDoesNothing() {
        assertEquals(PointerAction.None, pointerAction(secondary = true, hasLongClick = false))
    }
}
