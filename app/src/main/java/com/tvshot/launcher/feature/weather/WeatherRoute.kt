package com.tvshot.launcher.feature.weather

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tvshot.launcher.core.data.weather.GeoCity
import com.tvshot.launcher.core.data.weather.WeatherRepository
import kotlinx.coroutines.launch

/**
 * Екран вибору міста з даними репозиторію (LN-6.2). Вибір міста зберігає його й одразу примусово
 * оновлює погоду; екран лишається відкритим, картка «Зараз на головному» показує результат.
 */
@Composable
fun WeatherRoute(repo: WeatherRepository, clockText: String, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val controller = remember(repo) { CitySearchController(scope, repo::searchCities) }
    val search by controller.state.collectAsStateWithLifecycle()
    val city by repo.city.collectAsStateWithLifecycle(initialValue = null)
    val reading by repo.lastReading.collectAsStateWithLifecycle(initialValue = null)
    val fahrenheit by repo.fahrenheit.collectAsStateWithLifecycle(initialValue = false)
    val enabled by repo.enabled.collectAsStateWithLifecycle(initialValue = true)

    fun pick(chosen: GeoCity) {
        scope.launch {
            repo.setCity(chosen)
            repo.refresh(force = true)
        }
    }

    val state = WeatherSettingsState(
        query = search.query,
        results = search.results.map { CityOption(it.name, it.region) },
        popular = PresetCities.all.map { it.name },
        fahrenheit = fahrenheit,
        now = WeatherDisplay.toNow(true, city, reading, System.currentTimeMillis()),
        status = search.status,
        enabled = enabled,
    )
    WeatherSettingsScreen(
        state = state,
        clockText = clockText,
        onQueryChange = controller::onQueryChange,
        onPickCity = { option ->
            search.results.firstOrNull { it.name == option.name && it.region == option.region }?.let(::pick)
        },
        onPickPopular = { name -> PresetCities.byName(name)?.let(::pick) },
        onUnitsChange = { scope.launch { repo.setFahrenheit(it) } },
        onEnabledChange = { scope.launch { repo.setEnabled(it) } },
        onBack = onBack,
    )
}
