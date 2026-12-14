package com.tvshot.launcher.core.design.season

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SummerShapesTest {
    private val zones = DecorZones()
    private val castles = listOf(LeftCastle, RightCastle)

    private fun overlaps(a: Rect, b: Rect) =
        a.left < b.right && a.right > b.left && a.top < b.bottom && a.bottom > b.top

    private fun grown(r: Rect, m: Float) = Rect(r.left - m, r.top - m, r.right + m, r.bottom + m)

    @Test
    fun castlesAreFullyOnScreen() {
        for (c in castles) {
            val b = c.bounds
            assertTrue(b.left >= 0f && b.right <= 1920f && b.top >= 0f && b.bottom <= 1080f)
            assertTrue("castle height", b.height >= 100f && b.height <= 200f)
        }
    }

    @Test
    fun castlesAvoidKeepOutAndTiles() {
        for (c in castles) {
            val b = c.bounds
            for (k in zones.keepOut) assertTrue("keepOut $k vs $b", !overlaps(b, grown(k, DecorZones.keepOutMargin)))
            for (t in TileBlocks) assertTrue("tiles $t vs $b", !overlaps(b, t))
        }
    }

    @Test
    fun towersAreSortedAndCenterHasFlag() {
        for (c in castles) {
            assertEquals(listOf(true), c.towers.filter { it.flag }.map { true })
            assertTrue(c.towers.zipWithNext().all { (a, b) -> a.cx < b.cx })
            val tallest = c.towers.maxByOrNull { it.h }!!
            assertTrue(tallest.flag)
        }
    }

    @Test
    fun itemsAreDeterministicAndAllCandidatesSurvive() {
        val a = summerItems(zones)
        val b = summerItems(zones)
        assertEquals(a.map { Triple(it.kind, it.x, it.y) }, b.map { Triple(it.kind, it.x, it.y) })
        assertEquals("dropped " + droppedCandidates(zones).joinToString { "${it.kind}@${it.x},${it.y}" }, SummerCandidateCount, a.size)
    }

    @Test
    fun itemsRespectKeepOutAndTiles() {
        for (i in summerItems(zones)) {
            assertTrue(zones.isFree(Offset(i.x, i.y), i.r))
            assertTrue(i.x - i.r >= 0f && i.x + i.r <= 1920f && i.y - i.r >= 0f && i.y + i.r <= 1080f)
            val box = Rect(i.x - i.r, i.y - i.r, i.x + i.r, i.y + i.r)
            for (t in TileBlocks) assertTrue("${i.kind} at ${i.x},${i.y}", !overlaps(box, t))
        }
    }

    @Test
    fun itemsDoNotOverlapCastles() {
        for (i in summerItems(zones)) {
            val box = Rect(i.x - i.r, i.y - i.r, i.x + i.r, i.y + i.r)
            for (c in castles) assertTrue("${i.kind} at ${i.x},${i.y}", !overlaps(box, c.bounds))
        }
    }

    @Test
    fun hasEveryKind() {
        assertEquals(SummerKind.values().toSet(), summerItems(zones).map { it.kind }.toSet())
    }
}
