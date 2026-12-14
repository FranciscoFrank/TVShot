package com.tvshot.launcher.core.design.season

import com.tvshot.launcher.core.design.SeasonColors
import com.tvshot.launcher.core.system.Season

/**
 * Гелловін (LN-29.4): павутинки в верхніх кутах (ліва з павучком на нитці в лівій смузі), гарбузики
 * внизу й кажанчик над годинником. Статичний малюнок, 5 шарів із тісними межами; фігури в
 * `HalloweenShapes.kt`. Плитки не прикрашаються (`drawsTileTop` = `false`).
 */
object HalloweenDecor : SeasonDecor {
    override val season = Season.Halloween

    override fun paintBackground(layers: DecorLayers, zones: DecorZones, colors: SeasonColors) {
        val c = colors.halloween
        val s = layers.scale

        // Ліва павутинка r96 (не сягає чипа Wi-Fi: кут (72,72) на відстані 102) і павучок на x=40.
        layers.layer(0f, 0f, 100f, 190f) {
            cobweb(c, s, 0f, 0f, 1f, 1f, 96f)
            hangingSpider(c, s, x = 40f, y0 = 0f, y1 = 168f)
        }
        // Права павутинка r86 (кнопка налаштувань x 1785–1848, y 68–132 на відстані ≥ 99).
        layers.layer(zones.width - 90f, 0f, zones.width, 90f) {
            cobweb(c, s, zones.width, 0f, -1f, 1f, 86f)
        }
        // Гарбузики внизу праворуч (нижче сітки крапок) і ліворуч (біля великого кола).
        layers.layer(1704f, 962f, 1832f, 1040f) {
            pumpkin(c, s, 1790f, 1002f, 58f)
            pumpkin(c, s, 1735f, 1012f, 38f)
        }
        layers.layer(112f, 962f, 232f, 1040f) {
            pumpkin(c, s, 195f, 1004f, 54f)
            pumpkin(c, s, 140f, 1014f, 36f)
        }
        // Кажанчик у верхній смузі над годинником.
        val a = zones.nearClock
        layers.layer(a.x - 26f, a.y - 14f, a.x + 26f, a.y + 14f) {
            bat(c, s, a.x, a.y)
        }
    }
}
