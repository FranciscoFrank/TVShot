package com.tvshot.launcher.core.design.season

import com.tvshot.launcher.core.design.SeasonColors
import com.tvshot.launcher.core.system.Season

/**
 * Літо (LN-29.5): смуга піску з двома замками й мушлями вздовж нижнього краю, сонечко над
 * віджетом погоди. Усього 8 шарів із щільними межами; дюна опускається під підказкою кнопок
 * (x 700..1220, y 1028..1074), замки й мушлі стоять на ній і не чіпають інших візерунків.
 */
object SummerDecor : SeasonDecor {
    override val season = Season.Summer

    override fun paintBackground(layers: DecorLayers, zones: DecorZones, colors: SeasonColors) {
        val c = colors.summer
        val s = layers.scale

        layers.layer(0f, 1040f, zones.width, zones.height) { drawDune(s, c.sand, c.sandEdge) }

        // Замки: основа на дюні, верх прапорця ≈ y 997. Стоять поза панеллю рядка стану
        // «Розширеного» режиму (x 295–1625, y 950–1022), інакше вона їх закриває.
        for (cx in floatArrayOf(200f, 1740f)) {
            layers.layer(cx - 46f, 990f, cx + 54f, 1076f) {
                drawSandCastle(cx, 1074f, s, c.sand, c.sandEdge, c.flag)
            }
        }

        // Мушлі-віяла й равлик.
        for ((cx, r) in listOf(480f to 15f, 1320f to 17f, 1600f to 13f)) {
            layers.layer(cx - r - 3f, 1072f - r - 3f, cx + r + 3f, 1076f) {
                drawFanShell(cx, 1072f, r, s, c.shell, c.shellEdge)
            }
        }
        layers.layer(603f, 1045f, 635f, 1077f) { drawSnailShell(619f, 1062f, 13f, s, c.shell, c.shellEdge) }

        // Сонечко над віджетом погоди (чип погоди x 1120..1250, y від 72): діаметр 24, промені до r 23.
        val sunAt = zones.nearWeather
        layers.layer(sunAt.x - 25f, sunAt.y - 25f, sunAt.x + 25f, sunAt.y + 25f) {
            drawSun(sunAt.x, sunAt.y, 12f, s, c.sun)
        }
    }
}
