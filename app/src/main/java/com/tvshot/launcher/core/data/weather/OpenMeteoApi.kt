package com.tvshot.launcher.core.data.weather

import java.net.URLEncoder
import java.util.Locale
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class ForecastDto(val current: CurrentDto)

@Serializable
internal data class CurrentDto(
    @SerialName("temperature_2m") val temperature: Double,
    @SerialName("weather_code") val weatherCode: Int,
    @SerialName("is_day") val isDay: Int = 1,
)

@Serializable
internal data class GeocodingDto(val results: List<GeoResultDto> = emptyList())

@Serializable
internal data class GeoResultDto(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String? = null,
    val admin1: String? = null,
)

/** URL-и й розбір відповідей Open-Meteo (чисті функції, без мережі). */
object OpenMeteoApi {
    private const val FORECAST = "https://api.open-meteo.com/v1/forecast"
    private const val GEOCODING = "https://geocoding-api.open-meteo.com/v1/search"
    const val GEOCODING_COUNT = 10

    private val json = Json { ignoreUnknownKeys = true }

    fun forecastUrl(latitude: Double, longitude: Double): String =
        "$FORECAST?latitude=${coord(latitude)}&longitude=${coord(longitude)}" +
            "&current=temperature_2m,weather_code,is_day&timezone=auto"

    fun geocodingUrl(query: String, language: String = "uk"): String =
        "$GEOCODING?name=${URLEncoder.encode(query.trim(), "UTF-8")}&count=$GEOCODING_COUNT&language=$language"

    fun parseForecast(body: String, fetchedAtMillis: Long, latitude: Double, longitude: Double): WeatherReading {
        val c = json.decodeFromString<ForecastDto>(body).current
        return WeatherReading(
            latitude = latitude,
            longitude = longitude,
            tempC = Math.round(c.temperature).toInt(),
            code = c.weatherCode,
            isDay = c.isDay != 0,
            fetchedAtMillis = fetchedAtMillis,
        )
    }

    fun parseGeocoding(body: String): List<GeoCity> =
        json.decodeFromString<GeocodingDto>(body).results.map {
            GeoCity(
                name = it.name,
                region = listOfNotNull(it.country, it.admin1).joinToString(" · "),
                latitude = it.latitude,
                longitude = it.longitude,
            )
        }

    private fun coord(value: Double): String = String.format(Locale.ROOT, "%.4f", value)
}
