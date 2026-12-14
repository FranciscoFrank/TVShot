package com.tvshot.launcher.core.design

import org.junit.Assert.assertEquals
import org.junit.Test

class ScrollShadeTest {
    @Test
    fun hiddenBelowCountsItemsAfterLastVisible() {
        assertEquals(3, hiddenBelow(totalItems = 10, lastVisibleIndex = 6))
        assertEquals(0, hiddenBelow(totalItems = 10, lastVisibleIndex = 9))
        assertEquals(0, hiddenBelow(totalItems = 0, lastVisibleIndex = null))
        assertEquals(0, hiddenBelow(totalItems = 5, lastVisibleIndex = 7))
    }
}
