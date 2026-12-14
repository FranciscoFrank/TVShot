package com.tvshot.launcher.core.design.season

import com.tvshot.launcher.core.design.SeasonColors
import com.tvshot.launcher.core.system.Season

/**
 * Літо (LN-29.5): піщані замки й мушлі вздовж нижнього краю (DecorZones.bottom), сонечко біля погоди (DecorZones.nearWeather).
 *
 * Заглушка (LN-29): тіло порожнє. Агент сезону змінює лише цей файл (і, за потреби,
 * `SummerShapes.kt` поруч та групу барв `SummerColors` у `core/design/Color.kt`); контракт, реєстр,
 * `HomeBackground` і плитки не чіпає.
 */
object SummerDecor : SeasonDecor {
    override val season = Season.Summer

    override fun paintBackground(layers: DecorLayers, zones: DecorZones, colors: SeasonColors) {
        // LN-29.5
    }
}
