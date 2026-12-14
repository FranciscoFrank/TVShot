package com.tvshot.launcher.core.design

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {
    private val combos = ThemeMode.entries.flatMap { m -> Accent.entries.map { a -> m to a } }

    @Test
    fun blackOnWhiteIs21() {
        assertEquals(21.0, contrastRatio(Color.Black, Color.White), 0.001)
    }

    @Test
    fun textAndMutedOnBgPassAaInBothModes() {
        for (mode in ThemeMode.entries) {
            val c = tvShotColors(mode, Accent.Olive)
            val t = contrastRatio(c.text, c.bg)
            val m = contrastRatio(c.textMuted, c.bg)
            println("$mode text/bg=$t textMuted/bg=$m")
            assertTrue("$mode text/bg = $t", t >= 4.5)
            assertTrue("$mode textMuted/bg = $m", m >= 4.5)
        }
    }

    @Test
    fun errorPassesAaOnBgSurfaceAndErrorSoft() {
        for (mode in ThemeMode.entries) {
            val c = tvShotColors(mode, Accent.Olive)
            for ((name, bg) in listOf("bg" to c.bg, "surface" to c.surface, "errorSoft" to c.errorSoft)) {
                val r = contrastRatio(c.error, bg)
                assertTrue("$mode error/$name = $r", r >= 4.5)
            }
        }
    }

    @Test
    fun alertAndCalmGlyphsPassAaInBothModes() {
        for (mode in ThemeMode.entries) {
            val c = tvShotColors(mode, Accent.Olive)
            val a = contrastRatio(c.onAlert, c.alert)
            val k = contrastRatio(c.onCalm, c.calm)
            assertTrue("$mode onAlert/alert = $a", a >= 4.5)
            assertTrue("$mode onCalm/calm = $k", k >= 4.5)
        }
    }

    @Test
    fun onStrongOnStrongPassesAa() {
        for ((mode, accent) in combos) {
            val c = tvShotColors(mode, accent)
            val r = contrastRatio(c.onStrong, c.strong)
            println("$mode/$accent onStrong/strong=$r")
            assertTrue("$mode/$accent onStrong/strong = $r", r >= 4.5)
        }
    }

    @Test
    fun onStrongMutedOnStrongPassesLargeText() {
        for ((mode, accent) in combos) {
            val c = tvShotColors(mode, accent)
            val r = contrastRatio(c.onStrongMuted, c.strong)
            println("$mode/$accent onStrongMuted/strong=$r")
            assertTrue("$mode/$accent onStrongMuted/strong = $r", r >= 3.0)
        }
    }

    @Test
    fun oliveMidOnLightBgIsOnlyForLargeText() {
        val c = tvShotColors(ThemeMode.Light, Accent.Olive)
        val r = contrastRatio(c.mid, c.bg)
        assertTrue("mid/bg = $r", r < 4.5 && r >= 3.0)
    }
}
