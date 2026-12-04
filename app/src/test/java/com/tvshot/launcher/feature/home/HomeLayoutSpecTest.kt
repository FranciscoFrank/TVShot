package com.tvshot.launcher.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLayoutSpecTest {
    @Test
    fun normalMatchesMainMockup() {
        val s = HomeLayoutSpec.Normal
        assertEquals(8, s.gridColumns)
        assertEquals(300, s.pinnedHeight)
        assertEquals(150, s.gridHeight)
        assertEquals(20, s.gridGap)
    }

    @Test
    fun compactMatchesMainCompactMockup() {
        val s = HomeLayoutSpec.Compact
        assertEquals(10, s.gridColumns)
        assertEquals(220, s.pinnedHeight)
        assertEquals(120, s.gridHeight)
        assertEquals(16, s.gridGap)
        assertEquals(54, s.pinnedPlate)
        assertEquals(40, s.gridPlate)
    }

    @Test
    fun ofPicksVariant() {
        assertSame(HomeLayoutSpec.Normal, HomeLayoutSpec.of(TileSize.Normal))
        assertSame(HomeLayoutSpec.Compact, HomeLayoutSpec.of(TileSize.Compact))
    }

    @Test
    fun gridTileWidthFillsContent() {
        assertEquals(204.5f, HomeLayoutSpec.Normal.gridTileWidth(1776f), 0.01f)
        assertEquals(163.2f, HomeLayoutSpec.Compact.gridTileWidth(1776f), 0.01f)
    }

    @Test
    fun compactIsDenserThanNormal() {
        val n = HomeLayoutSpec.Normal
        val c = HomeLayoutSpec.Compact
        assertTrue(c.pinnedHeight < n.pinnedHeight)
        assertTrue(c.gridHeight < n.gridHeight)
        assertTrue(c.gridColumns > n.gridColumns)
        assertEquals(n.pinnedWidth, c.pinnedWidth)
    }

    @Test
    fun rowsFitting() {
        assertEquals(0, HomeLayoutSpec.Normal.gridRowsFitting(100))
        assertEquals(1, HomeLayoutSpec.Normal.gridRowsFitting(150))
        assertEquals(2, HomeLayoutSpec.Normal.gridRowsFitting(320))
        assertEquals(3, HomeLayoutSpec.Compact.gridRowsFitting(392))
        assertEquals(2, HomeLayoutSpec.Compact.gridRowsFitting(391))
    }
}
