package com.tvshot.launcher.core.design.season

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Test

class DecorGroupsTest {
    private fun box(x: Float, y: Float, w: Float = 40f, h: Float = 40f) = Rect(x, y, x + w, y + h)

    @Test
    fun `neighbours share one raster`() {
        val groups = groupBoxes(listOf(box(0f, 0f), box(42f, 0f), box(84f, 0f)))
        assertEquals(listOf(listOf(0, 1, 2)), groups)
    }

    @Test
    fun `distant figures stay separate`() {
        val groups = groupBoxes(listOf(box(0f, 0f), box(1000f, 600f), box(44f, 2f)))
        assertEquals(listOf(listOf(0, 2), listOf(1)), groups)
    }

    @Test
    fun `diagonal neighbours are not merged into a mostly empty frame`() {
        // Рамка 80×80 = 6400 > 1,6 × 3200: забагато порожнього місця.
        val groups = groupBoxes(listOf(box(0f, 0f), box(40f, 40f)))
        assertEquals(listOf(listOf(0), listOf(1)), groups)
    }

    @Test
    fun `every index appears exactly once`() {
        val boxes = (0 until 30).map { box((it * 37 % 900).toFloat(), (it * 53 % 500).toFloat(), 30f + it, 25f) }
        assertEquals((0 until 30).toList(), groupBoxes(boxes).flatten().sorted())
    }
}
