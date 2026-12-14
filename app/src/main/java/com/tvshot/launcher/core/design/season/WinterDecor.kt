package com.tvshot.launcher.core.design.season

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.tvshot.launcher.core.design.SeasonColors
import com.tvshot.launcher.core.system.Season

/**
 * Зима (LN-29.3): сніг у порожніх зонах (цятки й сніжинки), гірлянда вздовж верхнього краю й
 * «шапки» снігу на верхньому краї великих плиток ([drawTileTop], поза кільцем фокуса).
 *
 * Шарів 5 (кожен малюється один раз): верх 1920×56 (гірлянда + дрібний сніг під нею), низ 1920×56,
 * ліва й права смуги 72×968, нижня вільна ділянка 1776×220. Разом ≈ 0,75 Мпікс.
 */
object WinterDecor : SeasonDecor {
    override val season = Season.Winter
    override val drawsTileTop = true

    /** Місця, де вже є візерунок фону або підказка кнопок: сніг їх оминає. */
    private val hintPill = Rect(700f, 1015f, 1220f, 1080f)
    private val patternSpots = listOf(
        Rect(1570f, 780f, 1850f, 935f), // точкова сітка
        Rect(320f, 830f, 610f, 895f), // хвиляста лінія
        Rect(750f, 865f, 895f, 925f), // «пілюля»
        Rect(990f, 805f, 1015f, 835f), // хрестик
        Rect(1318f, 893f, 1340f, 917f), // хрестик
        Rect(1165f, 825f, 1195f, 855f), // крапка
    )

    override fun paintBackground(layers: DecorLayers, zones: DecorZones, colors: SeasonColors) {
        val w = colors.winter
        val s = layers.scale
        val width = zones.width

        // Верх: гірлянда, під нею лише дрібні цятки там, де дріт і лампочки не заважають.
        val top = zones.top
        val topSnow = scatterSnow(
            area = top, dots = 14, flakes = 0, seed = 2901L, gap = 40f,
            reject = { x, y, r -> y - r < garlandWireY(x, width) + BulbDrop + BulbRadius + 4f },
        )
        layers.layer(top.left, top.top, top.right, top.bottom) {
            drawSnow(topSnow, s, w.snow, w.snowEdge)
            drawGarland(width, s, w)
        }

        val bottom = zones.bottom
        val bottomSnow = scatterSnow(bottom, dots = 12, flakes = 2, seed = 2902L, avoid = listOf(hintPill), gap = 40f)
        layers.layer(bottom.left, bottom.top, bottom.right, bottom.bottom) {
            drawSnow(bottomSnow, s, w.snow, w.snowEdge)
        }

        val left = zones.left
        val leftSnow = scatterSnow(left, dots = 9, flakes = 2, seed = 2903L, gap = 50f)
        layers.layer(left.left, left.top, left.right, left.bottom) { drawSnow(leftSnow, s, w.snow, w.snowEdge) }

        val right = zones.right
        val rightSnow = scatterSnow(right, dots = 9, flakes = 2, seed = 2904L, gap = 50f)
        layers.layer(right.left, right.top, right.right, right.bottom) { drawSnow(rightSnow, s, w.snow, w.snowEdge) }

        // Вільна ділянка під рядками плиток: рідкий сніг, візерунки фону й підказка не зачеплені.
        val lower = Rect(zones.safeSide, 790f, width - zones.safeSide, 1010f)
        val lowerSnow = scatterSnow(
            area = lower, dots = 22, flakes = 4, seed = 2905L, avoid = patternSpots + hintPill, gap = 46f,
        )
        layers.layer(lower.left, lower.top, lower.right, lower.bottom) { drawSnow(lowerSnow, s, w.snow, w.snowEdge) }
    }

    /** Дріт і лампочки (кольори чергуються: бурштин, цегла, листя, крем). */
    private fun DrawScope.drawGarland(width: Float, s: Float, w: com.tvshot.launcher.core.design.WinterColors) {
        drawPath(garlandWirePath(width, s), w.wire, style = Stroke(2.5f * s, cap = StrokeCap.Round))
        val palette = listOf(w.bulbAmber, w.bulbBrick, w.bulbLeaf, w.bulbCream)
        var n = 0
        for (arc in GarlandSags.indices) for (k in 0 until GarlandBulbsPerArc) {
            val c = garlandBulb(arc, k, width)
            val wireY = garlandWireY(c.x, width)
            // Патрон: короткий штрих від дроту до лампочки.
            drawLine(w.wire, Offset(c.x * s, wireY * s), Offset(c.x * s, (c.y - BulbRadius * 0.4f) * s), 2.5f * s)
            drawCircle(palette[n++ % palette.size], BulbRadius * s, Offset(c.x * s, c.y * s))
        }
    }

    private var capWidth = -1f
    private var capCorner = -1f
    private var capPath: Path? = null

    override fun DrawScope.drawTileTop(colors: SeasonColors, corner: Float) {
        val w = colors.winter
        // Шлях будується в пікселях плитки й кешується для останнього розміру.
        val path = capPath?.takeIf { capWidth == size.width && capCorner == corner }
            ?: snowCapPath(size.width, corner).also {
                capPath = it
                capWidth = size.width
                capCorner = corner
            }
        drawPath(path, w.snow)
        drawPath(path, w.snowEdge.copy(alpha = 0.9f), style = Stroke(1.5f))
    }
}
