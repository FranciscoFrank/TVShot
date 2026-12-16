package com.tvshot.launcher.feature.weather

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText

/** Значок стану погоди (вектор — у [WeatherIcons]). */
enum class WeatherIcon { Sun, Moon, PartlyCloudy, Cloud, Fog, Rain, Snow, Thunder }

/** Стан погоди для показу: значок і український підпис. */
data class WeatherCondition(val icon: WeatherIcon, val label: String)

/** Чисте відображення кодів WMO (Open-Meteo `weather_code`) на значок і підпис. */
object WeatherCodes {
    val Unknown = WeatherCondition(WeatherIcon.Cloud, "невідомо")

    /** [isDay] впливає лише на ясну й мінливу погоду (місяць замість сонця). */
    fun of(code: Int, isDay: Boolean = true): WeatherCondition = when (code) {
        0 -> WeatherCondition(if (isDay) WeatherIcon.Sun else WeatherIcon.Moon, "ясно")
        1 -> WeatherCondition(if (isDay) WeatherIcon.Sun else WeatherIcon.Moon, "переважно ясно")
        2 -> WeatherCondition(if (isDay) WeatherIcon.PartlyCloudy else WeatherIcon.Cloud, "мінлива хмарність")
        3 -> WeatherCondition(WeatherIcon.Cloud, "хмарно")
        45, 48 -> WeatherCondition(WeatherIcon.Fog, "туман")
        51, 53, 55 -> WeatherCondition(WeatherIcon.Rain, "мряка")
        56, 57 -> WeatherCondition(WeatherIcon.Rain, "крижана мряка")
        61 -> WeatherCondition(WeatherIcon.Rain, "невеликий дощ")
        63 -> WeatherCondition(WeatherIcon.Rain, "дощ")
        65 -> WeatherCondition(WeatherIcon.Rain, "сильний дощ")
        66, 67 -> WeatherCondition(WeatherIcon.Rain, "крижаний дощ")
        71 -> WeatherCondition(WeatherIcon.Snow, "невеликий сніг")
        73 -> WeatherCondition(WeatherIcon.Snow, "сніг")
        75 -> WeatherCondition(WeatherIcon.Snow, "сильний сніг")
        77 -> WeatherCondition(WeatherIcon.Snow, "снігові зерна")
        80, 81, 82 -> WeatherCondition(WeatherIcon.Rain, "злива")
        85, 86 -> WeatherCondition(WeatherIcon.Snow, "снігопад")
        95 -> WeatherCondition(WeatherIcon.Thunder, "гроза")
        96, 99 -> WeatherCondition(WeatherIcon.Thunder, "гроза з градом")
        else -> Unknown
    }
}

/** Форматування температури й часу оновлення (чисті функції). */
object WeatherFormat {
    private const val MINUS = '−'

    /** `+2 °C`, `−3 °C`, `0 °C`; при [fahrenheit] значення переводиться в °F. */
    fun temperature(celsius: Int, fahrenheit: Boolean = false): String {
        val value = if (fahrenheit) Math.round(celsius * 9f / 5f) + 32 else celsius
        val unit = if (fahrenheit) "°F" else "°C"
        return when {
            value > 0 -> "+$value $unit"
            value < 0 -> "$MINUS${-value} $unit"
            else -> "0 $unit"
        }
    }

    /** `оновлено о 12:40`. */
    fun updated(hour: Int, minute: Int): UiText =
        UiText.res(R.string.weather_updated, hour.coerceIn(0, 23), minute.coerceIn(0, 59))
}
