package com.tvshot.launcher.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.settings.LauncherSettingsState
import com.tvshot.launcher.core.data.settings.ThemePreference
import com.tvshot.launcher.core.data.apps.AppIconStyle
import com.tvshot.launcher.core.data.settings.TileSizePreference
import com.tvshot.launcher.core.system.ClockContent
import com.tvshot.launcher.core.system.DateFormatChoice
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.AnimationMode
import com.tvshot.launcher.core.system.DeviceFacts
import com.tvshot.launcher.core.system.DeviceInfoFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.tvshot.launcher.core.i18n.asString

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

fun TileSize.toPreference(): TileSizePreference =
    if (this == TileSize.Compact) TileSizePreference.Compact else TileSizePreference.Regular

fun TileSizePreference.toChoice(): TileSize =
    if (this == TileSizePreference.Compact) TileSize.Compact else TileSize.Regular

/** Накладає збережені налаштування на стан екрана «Вигляд». */
fun DeviceFacts.toUiState(resources: android.content.res.Resources): DeviceInfoUiState = DeviceInfoUiState(
    model = model,
    specs = DeviceInfoFormat.rows(this).map { (k, v) -> SpecRow(k.asString(resources), v.asString(resources)) },
    adbEnabled = adbEnabled,
    adbHint = DeviceInfoFormat.adbHint(adbEnabled, adbTcpPort).asString(resources),
)

fun AppearanceUiState.withSettings(s: LauncherSettingsState): AppearanceUiState = copy(
    animation = s.animationMode,
    accent = s.accent,
    theme = s.theme.toChoice(),
    patterns = s.backgroundPattern,
    tileSize = s.tileSize.toChoice(),
    clock24 = s.clockHour24,
    statusBar = s.statusBar,
    showHints = s.showHints,
    fastCpu = s.fastCpu,
    iconStyle = s.appIconStyle,
    monograms = s.monogramsForUnmapped,
    seasonal = s.seasonalDecor,
)

/** Накладає збережені налаштування на стан сторінки «Годинник → Головний екран». */
fun ClockUiState.withSettings(s: LauncherSettingsState, weather: Boolean): ClockUiState = copy(
    content = s.clockContent,
    hour24 = s.clockHour24,
    seconds = s.clockSeconds,
    dateFormat = s.dateFormat,
    weather = weather,
)

/** Налаштування «Вигляд» і режим: читання з [com.tvshot.launcher.core.data.settings.LauncherSettings], запис без блокування UI. */
class SettingsViewModel(private val graph: AppGraph) : ViewModel() {
    private val store = graph.launcherSettings

    val settings: StateFlow<LauncherSettingsState> = store.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LauncherSettingsState())

    /** Живі дані картки «Про пристрій» (LN-7.4): читаються один раз у фоні. */
    val device: StateFlow<DeviceInfoUiState?> = flow { emit(graph.deviceInfoReader.read().toUiState(graph.resources)) }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setTheme(choice: ThemeChoice) = launch { store.setTheme(choice.toPreference()) }
    fun setAccent(accent: Accent) = launch { store.setAccent(accent) }
    fun setAnimation(mode: AnimationMode) = launch { store.setAnimationMode(mode) }
    fun setPatterns(enabled: Boolean) = launch { store.setBackgroundPattern(enabled) }
    fun setShowHints(enabled: Boolean) = launch { store.setShowHints(enabled) }
    fun setFastCpu(enabled: Boolean) = launch { store.setFastCpu(enabled) }
    fun setIconStyle(style: AppIconStyle) = launch { store.setAppIconStyle(style) }
    fun setMonograms(enabled: Boolean) = launch { store.setMonogramsForUnmapped(enabled) }
    fun setSeasonal(enabled: Boolean) = launch { store.setSeasonalDecor(enabled) }
    fun setUiMode(mode: UiMode) = launch { store.setUiMode(mode) }
    fun setTileSize(size: TileSize) = launch { store.setTileSize(size.toPreference()) }
    fun setStatusBar(enabled: Boolean) = launch { store.setStatusBar(enabled) }
    fun setClockContent(value: ClockContent) = launch { store.setClockContent(value) }
    fun setClockHour24(value: Boolean) = launch { store.setClockHour24(value) }
    fun setClockSeconds(value: Boolean) = launch { store.setClockSeconds(value) }
    fun setDateFormat(value: DateFormatChoice) = launch { store.setDateFormat(value) }
    fun setWeatherEnabled(value: Boolean) = launch { graph.weatherRepository.setEnabled(value) }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    companion object {
        fun factory(graph: AppGraph): ViewModelProvider.Factory = viewModelFactory {
            initializer { SettingsViewModel(graph) }
        }
    }
}
