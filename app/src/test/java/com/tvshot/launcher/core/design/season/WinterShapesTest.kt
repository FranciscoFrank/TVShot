package com.tvshot.launcher.core.design.season

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WinterShapesTest {
    private val area = Rect(72f, 790f, 1848f, 1010f)
    private val avoid = listOf(Rect(700f, 800f, 1000f, 900f))

    @Test
    fun scatterIsDeterministic() {
        assertEquals(scatterSnow(area, 20, 3, 7L, avoid), scatterSnow(area, 20, 3, 7L, avoid))
    }

    @Test
    fun scatterStaysInsideAreaAndOutsideAvoid() {
        val spots = scatterSnow(area, 30, 5, 11L, avoid)
        assertTrue(spots.isNotEmpty())
        for (p in spots) {
            assertTrue(p.x - p.r >= area.left && p.x + p.r <= area.right)
            assertTrue(p.y - p.r >= area.top && p.y + p.r <= area.bottom)
            assertTrue(avoid.none { it.contains(androidx.compose.ui.geometry.Offset(p.x, p.y)) })
        }
    }

    @Test
    fun garlandStaysAboveContent() {
        for (arc in GarlandSags.indices) for (k in 0 until GarlandBulbsPerArc) {
            val c = garlandBulb(arc, k, 1920f)
            assertTrue(c.y + BulbRadius < 50f)
        }
        var x = 0f
        while (x < 1920f) {
            assertTrue(garlandWireY(x, 1920f) <= 36f)
            x += 5f
        }
    }
}
