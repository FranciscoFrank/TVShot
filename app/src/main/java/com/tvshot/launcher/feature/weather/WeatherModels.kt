package com.tvshot.launcher.feature.weather

import androidx.compose.runtime.Immutable

/** Остання відома погода міста. [stale] = немає мережі, показано кеш («оновлено о 12:40»). */
@Immutable
data class WeatherNow(
    val city: String,
    val tempC: Int,
    val code: Int,
    val isDay: Boolean,
    val updatedHour: Int,
    val updatedMinute: Int,
    val stale: Boolean = false,
) {
    val condition: WeatherCondition get() = WeatherCodes.of(code, isDay)
}

@Immutable
data class CityOption(val name: String, val region: String)

@Immutable
data class WeatherSettingsState(
    val query: String,
    val results: List<CityOption>,
    val popular: List<String>,
    val fahrenheit: Boolean,
    /** Те, що зараз показано на головному (`null` до першого завантаження). */
    val now: WeatherNow?,
    val status: SearchStatus = SearchStatus.Idle,
    /** Віджет погоди на головному увімкнено. */
    val enabled: Boolean = true,
)

fun fakeWeatherNow(stale: Boolean = false, code: Int = 3) =
    WeatherNow("Львів", 2, code, isDay = true, updatedHour = 12, updatedMinute = 40, stale = stale)

fun fakeWeatherSettings() = WeatherSettingsState(
    query = "Льв",
    results = listOf(
        CityOption("Львів", "Україна · Львівська обл."),
        CityOption("Львове", "Україна · Херсонська обл."),
    ),
    popular = listOf("Київ", "Львів", "Луцьк", "Одеса", "Харків", "Дніпро", "Вінниця"),
    fahrenheit = false,
    now = fakeWeatherNow(),
)
