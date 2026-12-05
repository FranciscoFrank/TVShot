package com.tvshot.launcher.feature.weather

import com.tvshot.launcher.core.data.weather.GeoCity
import com.tvshot.launcher.core.data.weather.WeatherReading
import java.time.Instant
import java.time.ZoneId

/** Чисті правила показу віджета погоди. */
object WeatherDisplay {
    /** Дані старші за цей час позначаються як застарілі. */
    const val STALE_AFTER_MILLIS = 3 * 60 * 60 * 1000L

    /** Інтервал фонового оновлення, поки головний екран видимий. */
    const val REFRESH_INTERVAL_MILLIS = 30 * 60 * 1000L

    fun isStale(fetchedAtMillis: Long, nowMillis: Long): Boolean =
        nowMillis - fetchedAtMillis > STALE_AFTER_MILLIS

    /**
     * Значення для віджета: `null`, якщо вимкнено, міста немає чи збережене значення належить
     * іншому місту.
     */
    fun toNow(
        enabled: Boolean,
        city: GeoCity?,
        reading: WeatherReading?,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): WeatherNow? {
        if (!enabled || city == null || reading == null || !reading.isFor(city)) return null
        val time = Instant.ofEpochMilli(reading.fetchedAtMillis).atZone(zone)
        return WeatherNow(
            city = city.name,
            tempC = reading.tempC,
            code = reading.code,
            isDay = reading.isDay,
            updatedHour = time.hour,
            updatedMinute = time.minute,
            stale = isStale(reading.fetchedAtMillis, nowMillis),
        )
    }
}

/** Готові міста для швидкого вибору. */
object PresetCities {
    private const val UA = "Україна"

    val all: List<GeoCity> = listOf(
        GeoCity("Київ", "$UA · Київ", 50.4501, 30.5234),
        GeoCity("Львів", "$UA · Львівська обл.", 49.8397, 24.0297),
        GeoCity("Харків", "$UA · Харківська обл.", 49.9935, 36.2304),
        GeoCity("Одеса", "$UA · Одеська обл.", 46.4825, 30.7233),
        GeoCity("Дніпро", "$UA · Дніпропетровська обл.", 48.4647, 35.0462),
        GeoCity("Запоріжжя", "$UA · Запорізька обл.", 47.8388, 35.1396),
        GeoCity("Вінниця", "$UA · Вінницька обл.", 49.2331, 28.4682),
        GeoCity("Івано-Франківськ", "$UA · Івано-Франківська обл.", 48.9226, 24.7111),
        GeoCity("Тернопіль", "$UA · Тернопільська обл.", 49.5535, 25.5948),
        GeoCity("Ужгород", "$UA · Закарпатська обл.", 48.6208, 22.2879),
        GeoCity("Чернівці", "$UA · Чернівецька обл.", 48.2921, 25.9358),
        GeoCity("Полтава", "$UA · Полтавська обл.", 49.5883, 34.5514),
    )

    fun byName(name: String): GeoCity? = all.firstOrNull { it.name == name }
}

enum class SearchStatus { Idle, Loading, Results, Empty, Error }

/** Стан пошуку міста. [query] — те, що введено; [results] відповідає останньому успішному запиту. */
data class CitySearchState(
    val query: String = "",
    val status: SearchStatus = SearchStatus.Idle,
    val results: List<GeoCity> = emptyList(),
)

sealed interface CitySearchEvent {
    data class QueryChanged(val query: String) : CitySearchEvent
    data class Loaded(val query: String, val cities: List<GeoCity>) : CitySearchEvent
    data class Failed(val query: String) : CitySearchEvent
}

/** Редюсер пошуку: короткі запити не шукаємо, запізнілі відповіді на старий запит ігноруємо. */
object CitySearchLogic {
    const val MIN_QUERY_LENGTH = 2
    const val DEBOUNCE_MILLIS = 400L

    fun isSearchable(query: String): Boolean = query.trim().length >= MIN_QUERY_LENGTH

    fun reduce(state: CitySearchState, event: CitySearchEvent): CitySearchState = when (event) {
        is CitySearchEvent.QueryChanged ->
            if (isSearchable(event.query)) state.copy(query = event.query, status = SearchStatus.Loading)
            else CitySearchState(query = event.query)
        is CitySearchEvent.Loaded ->
            if (event.query != state.query) state
            else state.copy(
                status = if (event.cities.isEmpty()) SearchStatus.Empty else SearchStatus.Results,
                results = event.cities,
            )
        is CitySearchEvent.Failed ->
            if (event.query != state.query) state
            else state.copy(status = SearchStatus.Error, results = emptyList())
    }
}
