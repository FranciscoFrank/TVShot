package com.tvshot.launcher.core.design.season

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import com.tvshot.launcher.core.design.SeasonColors
import com.tvshot.launcher.core.system.Season

/**
 * Зима (LN-29.2). Фон, усе векторне (бітмапів немає, пам'яті не займає):
 * - сніг на весь екран: ~120 цяток і ~18 сніжинок-кристалів у порожніх зонах (без плиток, візерунків
 *   фону, рядка стану, годинника, чипів, острівця й підказки);
 * - гірлянда з лампочками вздовж верху (y 1–50);
 * - кучугури вздовж низу (ліворуч x 0–700, праворуч x 1220–1920), обабіч підказки кнопок;
 * - сніговик у капелюсі й шарфі внизу ліворуч (x 150, на лінії y 1054) і ялинка зі снігом і
 *   ліхтариками внизу праворуч (x 1830, y 950–1052).
 *
 * Великі плитки ([drawTileTop], усередині плитки, обрізано її заокругленнями): «шапка» снігу, що
 * огинає верхні кути й спускається боками, бурульки під нею (правіше за пластину іконки), іній-папороть
 * у верхньому правому куті й дрібніший у нижньому правому. Центр з іконкою й підписами вільний.
 */
object WinterDecor : SeasonDecor {
    override val season = Season.Winter
    override val drawsTileTop = true

    private const val SnowmanX = 150f
    private const val SnowmanBase = 1054f
    private const val FirX = 1830f
    private const val FirTop = 950f

    override fun paintBackground(layers: DecorLayers, zones: DecorZones, colors: SeasonColors) {
        val w = colors.winter
        val s = layers.scale
        val palette = arrayOf(w.bulbAmber, w.bulbBrick, w.bulbLeaf, w.bulbCream)
        val firPalette = arrayOf(w.bulbAmber, w.bulbBrick, w.bulbCream)

        val garland = garlandGeom(zones.width, s)
        val snow = snowGeom(winterSnowSpots(zones), s)
        val (leftFill, leftLine) = driftPaths(0f, 700f, zones.height, DriftLeft, s)
        val (rightFill, rightLine) = driftPaths(1220f, zones.width, zones.height, DriftRight, s)
        val fir = firGeom(FirX, FirTop, s)
        val driftEdge = Stroke(2.5f * s, cap = StrokeCap.Round)

        layers.vector {
            drawSnow(snow, s, w.snow, w.snowEdge)
            drawGarland(garland, s, w, palette)
            // Ялинка й сніговик стоять у кучугурах: спершу вони, потім кучугури поверх підніжжя.
            drawFir(fir, FirX, FirTop, s, w, firPalette)
            drawSnowman(SnowmanX, SnowmanBase, s, w)
            drawPath(leftFill, w.snow)
            drawPath(leftLine, w.snowEdge, style = driftEdge)
            drawPath(rightFill, w.snow)
            drawPath(rightLine, w.snowEdge, style = driftEdge)
        }
    }

    /** Усе, що залежить від розміру плитки: обрізка за формою, шапка, бурульки, іній. */
    private class TileGeom(val w: Float, val h: Float, val corner: Float) {
        val clip = Path().apply { addRoundRect(RoundRect(0f, 0f, w, h, CornerRadius(corner))) }
        val cap = snowCapPath(w)
        val icicles = icicleShapesPath(w)
        val frost = tileFrostPath(w, h, corner)
    }

    private var geom: TileGeom? = null

    override fun DrawScope.drawTileTop(colors: SeasonColors, corner: Float) {
        val w = colors.winter
        val g = geom?.takeIf { it.w == size.width && it.h == size.height && it.corner == corner }
            ?: TileGeom(size.width, size.height, corner).also { geom = it }
        clipPath(g.clip) {
            // Іній: темніший підклад для світлої плитки й білі кристали зверху.
            drawPath(g.frost, w.snowEdge.copy(alpha = 0.3f), style = Stroke(3.2f, cap = StrokeCap.Round))
            drawPath(g.frost, w.snow.copy(alpha = 0.6f), style = Stroke(1.5f, cap = StrokeCap.Round))
            // Бурульки, потім шапка поверх їхнього верху.
            drawPath(g.icicles, w.ice)
            drawPath(g.icicles, w.snowEdge.copy(alpha = 0.8f), style = Stroke(1.2f))
            drawPath(g.cap, w.snow)
            drawPath(g.cap, w.snowEdge.copy(alpha = 0.9f), style = Stroke(1.5f))
        }
    }
}
