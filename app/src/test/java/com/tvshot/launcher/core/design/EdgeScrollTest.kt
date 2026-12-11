package com.tvshot.launcher.core.design

import org.junit.Assert.assertEquals
import org.junit.Test

class EdgeScrollTest {
    private fun dist(offset: Float, size: Float, container: Float = 400f, margin: Float = 28f) =
        edgeScrollDistance(offset, size, container, margin)

    @Test
    fun visibleItemWithMarginDoesNotScroll() {
        assertEquals(0f, dist(offset = 28f, size = 150f), 0f)
    }

    @Test
    fun itemAboveViewportScrollsBackWithMargin() {
        assertEquals(-48f, dist(offset = -20f, size = 150f), 0f)
    }

    @Test
    fun itemBelowViewportScrollsMinimallyWithMargin() {
        // кінець 300 + 150 + 28 = 478, контейнер 400 → 78
        assertEquals(78f, dist(offset = 300f, size = 150f), 0f)
    }

    @Test
    fun itemTouchingMarginIsNotScrolled() {
        assertEquals(0f, dist(offset = 222f, size = 150f), 0f)
    }

    @Test
    fun oversizedItemAlignsItsStart() {
        assertEquals(72f, dist(offset = 100f, size = 380f), 0f)
    }

    @Test
    fun endMarginKeepsItemAboveOverlappingLayer() {
        // кінець 222 + 150 + 76 = 448, контейнер 400 → 48; без endMargin прокрутки не було б
        assertEquals(48f, edgeScrollDistance(222f, 150f, 400f, margin = 28f, endMargin = 76f), 0f)
    }
}
