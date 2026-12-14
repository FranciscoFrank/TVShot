package com.tvshot.launcher.core.design.season

import com.tvshot.launcher.core.design.SeasonColors
import com.tvshot.launcher.core.system.Season

/**
 * Гелловін (LN-29.4): гарбузики й павутинка (з павучком) у кутах фону (DecorZones.corner*), кажанчик біля годинника (DecorZones.nearClock).
 *
 * Заглушка (LN-29): тіло порожнє. Агент сезону змінює лише цей файл (і, за потреби,
 * `HalloweenShapes.kt` поруч та групу барв `HalloweenColors` у `core/design/Color.kt`); контракт, реєстр,
 * `HomeBackground` і плитки не чіпає.
 */
object HalloweenDecor : SeasonDecor {
    override val season = Season.Halloween

    override fun paintBackground(layers: DecorLayers, zones: DecorZones, colors: SeasonColors) {
        // LN-29.4
    }
}
