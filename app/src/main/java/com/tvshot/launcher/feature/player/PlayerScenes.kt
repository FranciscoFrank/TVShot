package com.tvshot.launcher.feature.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import com.tvshot.launcher.core.design.TvShotTheme

private fun path(d: String): Path = PathParser().parsePathString(d).toPath()

/**
 * Заглушка кадра відео (макет Video: місяць і три шари пагорбів) з токенів теми.
 * Малюється один раз у `Canvas` без анімацій; справжнє відео замінить цей шар.
 */
@Composable
internal fun VideoScenePlaceholder(modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val hills = remember {
        listOf(
            path("M0 760l320-260 220 150 300-300 360 330 260-200 440 320v280H0z"),
            path("M0 880l420-180 360 140 420-220 420 200 300-90v350H0z"),
            path("M0 980l600-110 500 70 820-120v260H0z"),
        )
    }
    val moon = remember(c) { c.soft.copy(alpha = 0.55f) }
    val tones = remember(c) {
        listOf(c.mid.copy(alpha = 0.30f), c.mid.copy(alpha = 0.22f), c.mid.copy(alpha = 0.14f))
    }
    Canvas(modifier.fillMaxSize()) {
        val s = size.width / 1920f
        withTransform({ scale(s, s, Offset.Zero) }) {
            drawCircle(moon, 120f, Offset(1380f, 330f))
            hills.forEachIndexed { i, p -> drawPath(p, tones[i]) }
        }
    }
}

/** Заглушка фото (макет Photo: сонце, гори, дерева) з токенів теми. */
@Composable
internal fun PhotoScenePlaceholder(modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val hills = remember {
        listOf(
            path("M0 640l380-300 280 200 360-380 420 400 300-180 180 140v560H0z"),
            path("M0 820l500-200 420 160 520-260 480 240v320H0z"),
            path("M0 960l700-120 620 90 600-110v260H0z"),
        )
    }
    val trees = remember { listOf(240f to 760f to 38f, 330f to 742f to 30f, 1180f to 700f to 42f, 1270f to 690f to 34f, 1500f to 720f to 36f, 1610f to 736f to 28f) }
    Canvas(modifier.fillMaxSize()) {
        val s = size.width / 1920f
        drawRect(c.surfaceMuted)
        withTransform({ scale(s, s, Offset.Zero) }) {
            drawCircle(c.surface, 110f, Offset(560f, 300f))
            drawPath(hills[0], c.soft)
            drawPath(hills[1], c.mid)
            trees.forEach { (xy, r) -> drawCircle(c.mid, r, Offset(xy.first, xy.second)) }
            drawPath(hills[2], c.strong.copy(alpha = 0.6f))
        }
    }
}
