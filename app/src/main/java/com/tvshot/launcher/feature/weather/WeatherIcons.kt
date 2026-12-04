package com.tvshot.launcher.feature.weather

import androidx.compose.ui.graphics.vector.ImageVector
import com.tvshot.launcher.feature.home.svgIcon

/**
 * Значки погоди 24×24, штрих 1,75. Хмара взята з макета (Weather/ClockSettings); решта намальована
 * у тому ж стилі, бо макет їх не показує.
 */
object WeatherIcons {
    private const val CLOUD = "M7 18h10a4 4 0 0 0 .5-7.97A6 6 0 0 0 6.1 11.1 3.5 3.5 0 0 0 7 18z"
    /** Хмара вище, щоб під нею лишилося місце для опадів. */
    private const val CLOUD_HIGH = "M7 14h10a4 4 0 0 0 .5-7.97A6 6 0 0 0 6.1 7.1 3.5 3.5 0 0 0 7 14z"

    private val sun by lazy {
        svgIcon(
            "Sun", "M16 12a4 4 0 1 1-8 0 4 4 0 0 1 8 0z",
            "M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4",
        )
    }
    private val moon by lazy { svgIcon("Moon", "M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z") }
    private val partly by lazy {
        svgIcon(
            "PartlyCloudy", "M9.5 7a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0z", "M7 2v1M2 7h1M3.5 3.5l.7.7M10.5 3.5l-.7.7",
            "M9 20h8.5a3.5 3.5 0 0 0 .4-6.98A5 5 0 0 0 8.3 12.8 3.6 3.6 0 0 0 9 20z",
        )
    }
    private val cloud by lazy { svgIcon("Cloud", CLOUD) }
    private val fog by lazy { svgIcon("Fog", CLOUD_HIGH, "M5 17.5h14M8 21h8") }
    private val rain by lazy { svgIcon("Rain", CLOUD_HIGH, "M8 17l-1 3M12 17l-1 3M16 17l-1 3") }
    private val snow by lazy { svgIcon("Snow", CLOUD_HIGH, "M8 18h.01M12 18h.01M16 18h.01M10 21h.01M14 21h.01") }
    private val thunder by lazy { svgIcon("Thunder", CLOUD_HIGH, "M12.5 14l-2.5 4h4l-2 4") }

    fun vector(icon: WeatherIcon): ImageVector = when (icon) {
        WeatherIcon.Sun -> sun
        WeatherIcon.Moon -> moon
        WeatherIcon.PartlyCloudy -> partly
        WeatherIcon.Cloud -> cloud
        WeatherIcon.Fog -> fog
        WeatherIcon.Rain -> rain
        WeatherIcon.Snow -> snow
        WeatherIcon.Thunder -> thunder
    }
}
