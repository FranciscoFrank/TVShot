package com.tvshot.launcher.core.design.season

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WinterShapesTest {
    private val area = Rect(72f, 790f, 1848f, 1010f)
    private val avoid = listOf(Rect(700f, 800f, 1000f, 900f))
    private val zones = DecorZones()

    private fun box(p: SnowSpot) = Rect(p.x - p.r, p.y - p.r, p.x + p.r, p.y + p.r)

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
            assertTrue(avoid.none { it.contains(Offset(p.x, p.y)) })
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

    @Test
    fun screenSnowRespectsZonesAndTiles() {
        val spots = winterSnowSpots(zones)
        assertTrue("мало снігу: ${spots.size}", spots.size >= 100)
        assertTrue(spots.count { it.flake } >= 8)
        val tiles = tileRowsBlocked(zones)
        for (p in spots) {
            assertTrue("поза екраном $p", p.x - p.r >= 0f && p.x + p.r <= 1920f && p.y - p.r >= 0f && p.y + p.r <= 1080f)
            assertTrue("keepOut $p", zones.isFree(Offset(p.x, p.y), p.r))
            assertTrue("плитки $p", tiles.none { it.overlaps(box(p)) })
            assertTrue("сцена $p", WinterSceneSpots.none { it.overlaps(box(p)) })
        }
    }

    @Test
    fun screenSnowIsDeterministicAndSpreadAcrossScreen() {
        val spots = winterSnowSpots(zones)
        assertEquals(spots, winterSnowSpots(DecorZones()))
        // Сніг є і вгорі, і внизу, і ліворуч, і праворуч (раніше був лише знизу).
        assertTrue(spots.any { it.y < 200f })
        assertTrue(spots.any { it.y in 780f..940f })
        assertTrue(spots.any { it.y > 1000f })
        assertTrue(spots.any { it.x < 72f })
        assertTrue(spots.any { it.x > 1848f })
        assertTrue(spots.any { it.x in 600f..1300f && it.y < 230f })
    }

    @Test
    fun screenSnowKeepsOffGarlandBulbs() {
        for (p in winterSnowSpots(zones)) {
            assertTrue(p.y - p.r >= garlandWireY(p.x, 1920f) + BulbDrop + BulbRadius || p.y - p.r > 50f)
        }
    }

    @Test
    fun driftsFadeBeforeHintPillAndStayLow() {
        assertTrue(driftHeight(700f, DriftLeft) < 1f)
        assertTrue(driftHeight(1220f, DriftRight) < 1f)
        for (x in 0..700 step 10) assertTrue(driftHeight(x.toFloat(), DriftLeft) <= 52f)
        for (x in 1220..1920 step 10) assertTrue(driftHeight(x.toFloat(), DriftRight) <= 52f)
    }

    @Test
    fun snowmanStacksWithinSceneRect() {
        val balls = snowmanBalls(150f, 1054f)
        assertEquals(3, balls.size)
        assertTrue(balls[0].r > balls[1].r && balls[1].r > balls[2].r)
        val scene = WinterSceneSpots[0]
        for (b in balls) assertTrue(scene.contains(Offset(b.cx - b.r, b.cy)) && scene.contains(Offset(b.cx + b.r, b.cy)))
        // Кулі торкаються, але не віддаляються.
        assertTrue(balls[0].cy - balls[1].cy <= balls[0].r + balls[1].r)
        assertTrue(balls[1].cy - balls[2].cy <= balls[1].r + balls[2].r)
    }

    @Test
    fun capDrapesAtSidesAndWavesInMiddle() {
        assertTrue(capDepthAt(0f) >= 28f && capDepthAt(1f) >= 28f)
        for (f in listOf(0.36f, 0.47f, 0.68f, 0.78f)) assertTrue(capDepthAt(f) < 16f)
        assertTrue(capDepthAt(0.27f) > capDepthAt(0.18f))
    }

    @Test
    fun iciclesStayClearOfIconPlate() {
        val icicles = capIcicles(336f)
        assertTrue(icicles.isNotEmpty())
        for (ic in icicles) {
            assertTrue(ic.x - ic.halfW > 110f)
            assertTrue(capDepthAt(ic.x / 336f) + ic.len < 52f)
        }
    }

    @Test
    fun frostFernHasStemBranchesAndStaysBounded() {
        val segs = frostFernSegments(0f, 0f, 1f, 0f, 80f, branches = 6)
        assertEquals((1 + 6 * 2 * 3) * 4, segs.size)
        var i = 0
        while (i < segs.size) {
            assertTrue(segs[i] >= -1f && segs[i + 2] >= -1f && segs[i] <= 90f && segs[i + 2] <= 90f)
            i += 4
        }
        assertTrue(segs.contentEquals(frostFernSegments(0f, 0f, 1f, 0f, 80f, branches = 6)))
    }

    @Test
    fun tileFrostStaysOnRightSideAwayFromIconAndTitle() {
        val segs = tileFrostSegments(336f, 300f, 28f)
        var i = 0
        while (i < segs.size) {
            assertTrue("x ${segs[i]}", segs[i] > 150f && segs[i + 2] > 150f)
            assertTrue("y ${segs[i + 1]}", segs[i + 1] >= 20f && segs[i + 3] >= 20f && segs[i + 1] <= 300f && segs[i + 3] <= 300f)
            i += 4
        }
    }
}
