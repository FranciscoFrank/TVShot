package com.tvshot.launcher.core.data.weather

import com.tvshot.launcher.feature.weather.WeatherCondition
import com.tvshot.launcher.feature.weather.WeatherCodes

/** Обране місто (збережене в налаштуваннях). */
data class GeoCity(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
)

/** Поточна погода в точці, отримана в [fetchedAtMillis]. */
data class WeatherReading(
    val latitude: Double,
    val longitude: Double,
    val tempC: Int,
    val code: Int,
    val isDay: Boolean,
    val fetchedAtMillis: Long,
) {
    val condition: WeatherCondition get() = WeatherCodes.of(code, isDay)

    fun isFor(city: GeoCity): Boolean = latitude == city.latitude && longitude == city.longitude
}

/** Результат [WeatherRepository.refresh]. */
sealed interface WeatherResult {
    /** Свіжі дані (з мережі або з кешу до 30 хв). */
    data class Fresh(val reading: WeatherReading) : WeatherResult

    /** Мережа не вдалася; [last] — останнє відоме значення для цього міста (якщо є). */
    data class Failed(val last: WeatherReading?, val error: Throwable) : WeatherResult

    /** Місто не вибрано. */
    data object NoCity : WeatherResult
}
