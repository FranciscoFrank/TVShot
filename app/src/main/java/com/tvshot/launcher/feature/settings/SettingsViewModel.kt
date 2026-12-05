package com.tvshot.launcher.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.settings.LauncherSettingsState
import com.tvshot.launcher.core.data.settings.ThemePreference
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.AnimationMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Відображення вибору теми в UI на модель DataStore й назад (порядок значень збігається). */
fun ThemeChoice.toPreference(): ThemePreference = when (this) {
    ThemeChoice.Light -> ThemePreference.Light
    ThemeChoice.Dark -> ThemePreference.Dark
    ThemeChoice.Auto -> ThemePreference.Auto
}

fun ThemePreference.toChoice(): ThemeChoice = when (this) {
    ThemePreference.Light -> ThemeChoice.Light
    ThemePreference.Dark -> ThemeChoice.Dark
    ThemePreference.Auto -> ThemeChoice.Auto
}

/**
 * Накладає збережені налаштування на стан екрана «Вигляд». Розмір плиток, 24 год і рядок стану
 * у сховищі ще не мають полів, тож лишаються зі [base] (лише візуально).
 */
fun AppearanceUiState.withSettings(s: LauncherSettingsState): AppearanceUiState = copy(
    animation = s.animationMode,
    accent = s.accent,
    theme = s.theme.toChoice(),
    patterns = s.backgroundPattern,
)

/** Налаштування «Вигляд» і режим: читання з [com.tvshot.launcher.core.data.settings.LauncherSettings], запис без блокування UI. */
class SettingsViewModel(private val graph: AppGraph) : ViewModel() {
    private val store = graph.launcherSettings

    val settings: StateFlow<LauncherSettingsState> = store.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LauncherSettingsState())

    fun setTheme(choice: ThemeChoice) = launch { store.setTheme(choice.toPreference()) }
    fun setAccent(accent: Accent) = launch { store.setAccent(accent) }
    fun setAnimation(mode: AnimationMode) = launch { store.setAnimationMode(mode) }
    fun setPatterns(enabled: Boolean) = launch { store.setBackgroundPattern(enabled) }
    fun setUiMode(mode: UiMode) = launch { store.setUiMode(mode) }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    companion object {
        fun factory(graph: AppGraph): ViewModelProvider.Factory = viewModelFactory {
            initializer { SettingsViewModel(graph) }
        }
    }
}
