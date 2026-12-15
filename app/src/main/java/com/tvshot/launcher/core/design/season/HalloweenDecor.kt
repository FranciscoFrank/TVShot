package com.tvshot.launcher.core.design.season

import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.tvshot.launcher.core.design.SeasonColors
import com.tvshot.launcher.core.system.Season

/**
 * Гелловін (LN-29.3): привидики в різних позах, зграя кажанів у верхніх вільних смугах, місяць із
 * кратерами й серп, відьомський капелюх, свічки зі статичним полум'ям, цукерки й цукрова
 * кукурудза, зірочки, грядка гарбузиків уздовж нижнього краю та якорі першого раунду (павутинки у
 * верхніх кутах, павучок на нитці, кажанчик над годинником, гарбузи в нижніх кутах). Місця рахує
 * [halloweenSpots] через `DecorZones.isFree`. Фігури растеризуються один раз у бітмапи, сусідні —
 * у спільні ([layerGroups], LN-17.6), кадр лише малює текстури. Плитки: павутинка з крихітним
 * павучком у правому верхньому куті ([drawTileTop]).
 */
object HalloweenDecor : SeasonDecor {
    override val season = Season.Halloween
    override val drawsTileTop = true

    override fun paintBackground(layers: DecorLayers, zones: DecorZones, colors: SeasonColors) {
        val c = colors.halloween
        val s = layers.scale
        // Фігури растеризуються групами сусідів (LN-17.6): вектор GPU відтворював би на кожному кадрі.
        val figures = halloweenSpots(zones).mapNotNull { spot ->
            val pieces = spot.pieces(c, s)
            piecesBounds(pieces, s)?.let { b -> DecorFigure(b) { drawPieces(pieces, s) } }
        }
        // 52 фігури, з них 19 дрібних зірочок: щедріший запас групує їх у 19 бітмапів замість 44 (LN-17.7).
        layers.layerGroups(figures, waste = 4f)
    }

    private var tile: TileCobweb? = null

    override fun DrawScope.drawTileTop(colors: SeasonColors, corner: Float) {
        val c = colors.halloween
        val t = tile?.takeIf { it.width == size.width && it.height == size.height && it.corner == corner }
            ?: tileCobweb(size.width, size.height, corner).also { tile = it }
        clipPath(t.clip) {
            drawPath(t.web, c.web.copy(alpha = 0.75f), style = Stroke(1.5f, cap = StrokeCap.Round))
            drawPath(t.thread, c.web.copy(alpha = 0.85f), style = Stroke(1.2f))
            drawPath(t.legs, c.ink.copy(alpha = 0.8f), style = Stroke(1.1f, cap = StrokeCap.Round))
            drawPath(t.body, c.ink.copy(alpha = 0.85f))
        }
    }
}

