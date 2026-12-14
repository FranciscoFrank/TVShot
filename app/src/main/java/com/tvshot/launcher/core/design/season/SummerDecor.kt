package com.tvshot.launcher.core.design.season

import com.tvshot.launcher.core.design.SeasonColors
import com.tvshot.launcher.core.system.Season

/**
 * Літо (LN-29.5, раунд 2): два мультяшні піщані замки з веж-«відерець» (товстий коричневий контур,
 * зубці, вікна, двері, прапорець) у нижніх кутах, смуга дюни, а ще сонце, чайки, хвилі, парасольки,
 * морські зірки, краби, м'ячі й мушлі в порожніх зонах. Замки (низ екрана лівіше й правіше рядка
 * стану) — два невеликі бітмапи; решта — один векторний шар зі злитими шляхами (без бітмапів).
 * Місця дрібничок — детермінований список у `SummerShapes.kt`, відфільтрований `DecorZones.isFree`
 * і зонами плиток.
 */
object SummerDecor : SeasonDecor {
    override val season = Season.Summer

    override fun paintBackground(layers: DecorLayers, zones: DecorZones, colors: SeasonColors) {
        val c = colors.summer
        val s = layers.scale

        layers.layer(0f, 1040f, zones.width, zones.height) { drawDune(s, c.sand, c.sandEdge) }

        for (spec in listOf(LeftCastle, RightCastle)) {
            val b = spec.bounds
            val ops = castleOps(spec, c)
            layers.layer(b.left - 2f, b.top - 2f, b.right + 2f, b.bottom + 2f) { drawOps(ops, s) }
        }

        val ops = itemOps(summerItems(zones), c)
        layers.vector { drawOps(ops, s) }
    }
}
