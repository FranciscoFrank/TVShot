package com.tvshot.launcher.feature.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tvshot.launcher.core.data.settings.LauncherSettings
import com.tvshot.launcher.core.data.settings.LauncherSettingsState
import com.tvshot.launcher.core.data.settings.ThemePreference
import com.tvshot.launcher.core.data.settings.resolve
import com.tvshot.launcher.core.data.weather.WeatherRepository
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.feature.weather.PresetCities
import java.time.LocalTime
import kotlinx.coroutines.launch

/** Вибір картки теми в майстрі зберігається як явна тема (не «Авто»). */
fun ThemeMode.toPreference(): ThemePreference =
    if (this == ThemeMode.Dark) ThemePreference.Dark else ThemePreference.Light

/**
 * Майстер першого запуску на справжніх даних (LN-20.1): тема й акцент пишуться в [LauncherSettings]
 * одразу, місто — у [WeatherRepository] (готові міста; «Інше місто…» відкриває повний екран
 * пошуку через [onOtherCity], Back повертає в майстер на той самий крок), «Home → Завжди» відкриває
 * системний вибір головного екрана. Крок переживає перехід на екран пошуку (`rememberSaveable`).
 * Back на першому кроці закриває майстер (див. [onClose]).
 */
@Composable
internal fun OnboardingRoute(
    settings: LauncherSettings,
    weather: WeatherRepository,
    onOtherCity: () -> Unit,
    onOpenHomePicker: () -> Unit,
    onClose: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    val saved by settings.settings.collectAsStateWithLifecycle(initialValue = LauncherSettingsState())
    val city by weather.city.collectAsStateWithLifecycle(initialValue = null)
    val step = OnboardingStep.values()[stepIndex.coerceIn(0, OnboardingStep.COUNT - 1)]
    val state = OnboardingUiState(
        step = step,
        theme = saved.theme.resolve(LocalTime.now()),
        accent = saved.accent,
        cities = remember { PresetCities.all.map { it.name } },
        selectedCity = city?.name,
    )
    val actions = remember(settings, weather, onClose) {
        OnboardingActions(
            onSelectTheme = { mode -> scope.launch { settings.setTheme(mode.toPreference()) } },
            onSelectAccent = { accent -> scope.launch { settings.setAccent(accent) } },
            onSelectCity = { name ->
                PresetCities.byName(name)?.let { picked ->
                    scope.launch {
                        weather.setCity(picked)
                        weather.refresh(force = true)
                    }
                }
            },
            onOtherCity = onOtherCity,
            onNext = { if (stepIndex < OnboardingStep.COUNT - 1) stepIndex++ },
            onBack = { if (stepIndex > 0) stepIndex-- else onClose() },
            onOpenHomePicker = onOpenHomePicker,
            onFinish = onClose,
        )
    }
    OnboardingScreen(state, actions)
}
