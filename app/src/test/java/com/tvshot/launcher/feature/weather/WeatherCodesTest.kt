package com.tvshot.launcher.feature.weather

import org.junit.Assert.assertEquals
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText

class WeatherCodesTest {
    @Test fun clearDayAndNight() {
        assertEquals(WeatherCondition(WeatherIcon.Sun, "ясно"), WeatherCodes.of(0, isDay = true))
        assertEquals(WeatherCondition(WeatherIcon.Moon, "ясно"), WeatherCodes.of(0, isDay = false))
    }

    @Test fun partlyCloudyAtNightFallsBackToCloud() {
        assertEquals(WeatherIcon.PartlyCloudy, WeatherCodes.of(2, true).icon)
        assertEquals(WeatherIcon.Cloud, WeatherCodes.of(2, false).icon)
    }

    @Test fun overcast() = assertEquals("хмарно", WeatherCodes.of(3).label)

    @Test fun fog() {
        assertEquals(WeatherIcon.Fog, WeatherCodes.of(45).icon)
        assertEquals(WeatherIcon.Fog, WeatherCodes.of(48).icon)
    }

    @Test fun rainFamily() {
        for (code in listOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82)) {
            assertEquals("код $code", WeatherIcon.Rain, WeatherCodes.of(code).icon)
        }
        assertEquals("сильний дощ", WeatherCodes.of(65).label)
        assertEquals("злива", WeatherCodes.of(82).label)
    }

    @Test fun snowFamily() {
        for (code in listOf(71, 73, 75, 77, 85, 86)) {
            assertEquals("код $code", WeatherIcon.Snow, WeatherCodes.of(code).icon)
        }
    }

    @Test fun thunder() {
        assertEquals("гроза", WeatherCodes.of(95).label)
        assertEquals("гроза з градом", WeatherCodes.of(99).label)
        assertEquals(WeatherIcon.Thunder, WeatherCodes.of(96).icon)
    }

    @Test fun unknownCodes() {
        assertEquals(WeatherCodes.Unknown, WeatherCodes.of(-1))
        assertEquals(WeatherCodes.Unknown, WeatherCodes.of(4))
        assertEquals(WeatherCodes.Unknown, WeatherCodes.of(100))
    }

    @Test fun temperatureSigns() {
        assertEquals("+2 °C", WeatherFormat.temperature(2))
        assertEquals("−3 °C", WeatherFormat.temperature(-3))
        assertEquals("0 °C", WeatherFormat.temperature(0))
    }

    @Test fun temperatureFahrenheit() {
        assertEquals("+36 °F", WeatherFormat.temperature(2, fahrenheit = true))
        assertEquals("+32 °F", WeatherFormat.temperature(0, fahrenheit = true))
        assertEquals("+14 °F", WeatherFormat.temperature(-10, fahrenheit = true))
        assertEquals("−4 °F", WeatherFormat.temperature(-20, fahrenheit = true))
    }

    @Test fun updatedLabel() {
        assertEquals("оновлено о 12:40", UkText.of(WeatherFormat.updated(12, 40)))
        assertEquals("оновлено о 09:05", UkText.of(WeatherFormat.updated(9, 5)))
    }
}
