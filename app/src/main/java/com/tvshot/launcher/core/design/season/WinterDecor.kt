package com.tvshot.launcher.core.design.season

import com.tvshot.launcher.core.design.SeasonColors
import com.tvshot.launcher.core.system.Season

/**
 * Зима (LN-29.3): сніг — білі цятки різного радіуса й сніжинки в порожніх зонах фону (смуги DecorZones), гірлянда вздовж верхнього краю, «шапки» снігу на верхньому краї великих плиток (drawTileTop, поза кільцем фокуса; тоді `drawsTileTop = true`).
 *
 * Заглушка (LN-29): тіло порожнє. Агент сезону змінює лише цей файл (і, за потреби,
 * `WinterShapes.kt` поруч та групу барв `WinterColors` у `core/design/Color.kt`); контракт, реєстр,
 * `HomeBackground` і плитки не чіпає.
 */
object WinterDecor : SeasonDecor {
    override val season = Season.Winter

    override fun paintBackground(layers: DecorLayers, zones: DecorZones, colors: SeasonColors) {
        // LN-29.3
    }

    // Увімкни разом із drawTileTop: override val drawsTileTop = true
}
