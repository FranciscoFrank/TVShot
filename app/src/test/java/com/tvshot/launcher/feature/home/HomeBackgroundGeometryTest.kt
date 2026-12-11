package com.tvshot.launcher.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeBackgroundGeometryTest {

    @Test
    fun scale_isOneAtDesignWidth() {
        assertEquals(1f, backgroundScale(1920f), 0.0001f)
    }

    @Test
    fun scale_followsCanvasWidth() {
        assertEquals(0.5f, backgroundScale(960f), 0.0001f)
        assertEquals(2f, backgroundScale(3840f), 0.0001f)
    }

    @Test
    fun dotGrid_matchesSvgPatternCellsInsideRect() {
        // Ідентично SVG: rect 1580,790 264×132, pattern 22 px, центр точки на (3,3) комірки.
        val points = dotGridPoints(1580f, 790f, 264f, 132f, cell = 22f, dotOffset = 3f)
        // Колонки: 1587 … 1829 (12 шт.), рядки: 795 … 905 (6 шт.).
        assertEquals(72, points.size)
        assertEquals(DesignPoint(1587f, 795f), points.first())
        assertEquals(DesignPoint(1829f, 905f), points.last())
    }

    @Test
    fun dotGrid_pointsStayInsideRect() {
        val points = dotGridPoints(1580f, 790f, 264f, 132f, cell = 22f, dotOffset = 3f)
        assertTrue(points.all { it.x >= 1580f && it.x <= 1844f && it.y >= 790f && it.y <= 922f })
    }

    @Test
    fun dotGrid_emptyForDegenerateInput() {
        assertTrue(dotGridPoints(0f, 0f, 0f, 100f, 22f, 3f).isEmpty())
        assertTrue(dotGridPoints(0f, 0f, 100f, 100f, 0f, 3f).isEmpty())
    }

    @Test
    fun dotGrid_rectNotAlignedToCellsStillOnGrid() {
        val points = dotGridPoints(10f, 10f, 40f, 40f, cell = 20f, dotOffset = 0f)
        // Вузли 20, 40 (x і y) всередині 10..50 → по 2 на вісь.
        assertEquals(
            listOf(DesignPoint(20f, 20f), DesignPoint(40f, 20f), DesignPoint(20f, 40f), DesignPoint(40f, 40f)),
            points,
        )
    }

    @Test
    fun layerBoundsExpandToWholePixels() {
        assertEquals(PixelRect(10, 20, 31, 11), layerBounds(10.5f, 20.2f, 40.1f, 30.9f, 1f, 1920, 1080))
    }

    @Test
    fun layerBoundsAreClippedToCanvas() {
        // Кільце у правому верхньому куті виходить за краї екрана.
        assertEquals(PixelRect(1578, 0, 342, 312), layerBounds(1578f, -192f, 2082f, 312f, 1f, 1920, 1080))
    }

    @Test
    fun layerBoundsScaleWithCanvas() {
        assertEquals(PixelRect(0, 558, 215, 162), layerBounds(0f, 838f, 322f, 1080f, 2f / 3f, 1280, 720))
    }

    @Test
    fun layerOutsideCanvasIsSkipped() {
        assertEquals(null, layerBounds(1930f, 0f, 1990f, 50f, 1f, 1920, 1080))
    }
}
