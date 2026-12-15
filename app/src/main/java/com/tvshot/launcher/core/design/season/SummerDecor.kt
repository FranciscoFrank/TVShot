package com.tvshot.launcher.core.design.season

import com.tvshot.launcher.core.design.SeasonColors
import com.tvshot.launcher.core.system.Season

/**
 * Літо (LN-29.5, раунд 2): мультяшний піщаний замок із веж-«відерець» (товстий коричневий контур,
 * зубці, вікна, двері, прапорець) у нижньому лівому куті, смуга дюни, а ще сонце, чайки, парасольки,
 * морські зірки, краби, м'ячі й мушлі в порожніх зонах. Замок (низ екрана лівіше рядка
 * стану), дюна й групи сусідніх дрібничок — невеликі бітмапи ([layerGroups], LN-17.6).
 * Місця дрібничок — детермінований список у `SummerShapes.kt`, відфільтрований `DecorZones.isFree`
 * і зонами плиток.
 */
object SummerDecor : SeasonDecor {
    override val season = Season.Summer

    override fun paintBackground(layers: DecorLayers, zones: DecorZones, colors: SeasonColors) {
        val c = colors.summer
        val s = layers.scale

        layers.layer(0f, 1040f, zones.width, zones.height) { drawDune(s, c.sand, c.sandEdge) }

        for (spec in listOf(LeftCastle)) {
            val b = spec.bounds
            val ops = castleOps(spec, c)
            layers.layer(b.left - 2f, b.top - 2f, b.right + 2f, b.bottom + 2f) { drawOps(ops, s) }
        }

        // Дрібнички растеризуються групами сусідів (LN-17.6): вектор GPU відтворював би на кожному кадрі.
        val figures = summerItems(zones).mapNotNull { item ->
            val ops = itemOps(listOf(item), c)
            opsBounds(ops)?.let { b -> DecorFigure(b) { drawOps(ops, s) } }
        }
        layers.layerGroups(figures)
    }
}
