package com.tvshot.launcher.feature.weather

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.tvshot.launcher.core.data.weather.WeatherRepository
import com.tvshot.launcher.core.system.InputActivity
import com.tvshot.launcher.core.system.deferWhileActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first

@Immutable
data class WeatherWidgetModel(val now: WeatherNow, val fahrenheit: Boolean)

/**
 * Дані віджета погоди на головному. Поки життєвий цикл не нижче STARTED: одразу й раз на
 * [WeatherDisplay.REFRESH_INTERVAL_MILLIS] викликається `refresh()` (кеш і пауза після збоїв
 * тримає репозиторій); поза екраном нічого не робиться. Оновлення UI відкладаються, поки
 * користувач натискає кнопки. `null` = віджет приховано (вимкнено, міста немає, даних ще немає).
 */
@Composable
fun rememberWeatherWidget(repo: WeatherRepository, input: InputActivity): State<WeatherWidgetModel?> {
    val tick = remember(repo) { MutableStateFlow(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(repo, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                if (repo.enabled.first()) repo.refresh()
                tick.value++ // перерахувати позначку «застаріло»
                delay(WeatherDisplay.REFRESH_INTERVAL_MILLIS)
            }
        }
    }
    val flow: Flow<WeatherWidgetModel?> = remember(repo, input) {
        combine(repo.enabled, repo.city, repo.lastReading, repo.fahrenheit, tick) { enabled, city, reading, f, _ ->
            WeatherDisplay.toNow(enabled, city, reading, System.currentTimeMillis())
                ?.let { WeatherWidgetModel(it, f) }
        }.distinctUntilChanged().deferWhileActive(input)
    }
    return flow.collectAsStateWithLifecycle(initialValue = null, minActiveState = Lifecycle.State.STARTED)
}
