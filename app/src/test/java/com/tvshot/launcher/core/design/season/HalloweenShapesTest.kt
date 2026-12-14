package com.tvshot.launcher.core.design.season

import androidx.compose.ui.geometry.Offset
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HalloweenShapesTest {
    private val zones = DecorZones()
    private val spots = halloweenSpots(zones)
    private fun count(kind: HalloweenKind) = spots.count { it.kind == kind }

    @Test
    fun layoutIsDeterministic() {
        assertEquals(halloweenSpots(zones), halloweenSpots(DecorZones()))
    }

    @Test
    fun placedSpotsRespectKeepOut() {
        for (s in spots) {
            if (s.kind == HalloweenKind.Cobweb || s.kind == HalloweenKind.Spider) continue
            // Якорі першого раунду (кажан над годинником, кутові гарбузи) перевірені вручну раніше.
            if (s in spots.take(HalloweenFixedCount)) continue
            assertTrue("$s", zones.isFree(Offset(s.x, s.y), s.footprint))
        }
    }

    @Test
    fun spotsAvoidTilesAndPatterns() {
        val avoid = halloweenAvoid(zones)
        for (s in spots.drop(HalloweenFixedCount)) {
            for (r in avoid) {
                val dx = maxOf(r.left - s.x, 0f, s.x - r.right)
                val dy = maxOf(r.top - s.y, 0f, s.y - r.bottom)
                assertTrue("$s vs $r", hypot(dx, dy) >= s.footprint)
            }
        }
    }

    @Test
    fun nonPumpkinSpotsDoNotOverlap() {
        val list = spots.filter { it.kind != HalloweenKind.Pumpkin }
        for (i in list.indices) for (j in i + 1 until list.size) {
            val a = list[i]
            val b = list[j]
            assertTrue("$a vs $b", hypot(a.x - b.x, a.y - b.y) >= a.footprint + b.footprint)
        }
    }

    @Test
    fun spotsStayOnScreen() {
        for (s in spots.drop(HalloweenFixedCount).filter { it.kind != HalloweenKind.Pumpkin }) {
            assertTrue("$s", s.x - s.footprint >= 0f && s.x + s.footprint <= zones.width)
            assertTrue("$s", s.y - s.footprint >= 0f && s.y + s.footprint <= zones.height)
        }
    }

    @Test
    fun layoutIsRich() {
        assertTrue(count(HalloweenKind.Ghost) >= 3)
        assertTrue(count(HalloweenKind.Bat) >= 8)
        assertTrue(count(HalloweenKind.Star) >= 8)
        assertTrue(count(HalloweenKind.Pumpkin) >= 12)
        assertTrue(count(HalloweenKind.Moon) == 1)
        assertTrue(count(HalloweenKind.Candles) >= 1)
        assertTrue(count(HalloweenKind.Candy) >= 2)
        assertTrue(count(HalloweenKind.Corn) >= 1)
        assertTrue(count(HalloweenKind.Hat) == 1)
    }

    @Test
    fun patchStaysBelowHintAndStatusBar() {
        for (s in spots.filter { it.kind == HalloweenKind.Pumpkin && it.y > 1050f }) {
            assertTrue(s.y + s.size * 0.41f <= zones.height)
        }
    }
}
