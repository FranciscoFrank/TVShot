package com.tvshot.launcher.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.tvshot.launcher.core.system.cpu.CpuTuner
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.autostart.AutostartConfig
import com.tvshot.launcher.core.data.pins.PinOps
import com.tvshot.launcher.core.data.pins.PinRef
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Демо-стан екранів налаштувань для превʼю й ручної перевірки: зміни зберігаються
 * в памʼяті (`remember`), без DataStore. Справжні екрани отримують стан із ViewModel.
 */
internal fun demoNav() = SettingsNavActions(
    onBack = {},
    onSelectSection = {},
    onAndroidItem = {},
    onAllAndroid = {},
)

@Composable
internal fun SettingsDemo(nav: SettingsNavActions = demoNav(), onAdb: () -> Unit = {}) {
    var s by remember { mutableStateOf(fakeSettingsState()) }
    val actions = remember {
        SettingsActions(
            nav = nav,
            onAnimation = { s = s.copy(animation = it) },
            onAccent = { s = s.copy(accent = it) },
            onTheme = { s = s.copy(theme = it) },
            onTileSize = { s = s.copy(tileSize = it) },
            onClock24 = { s = s.copy(clock24 = it) },
            onPatterns = { s = s.copy(patterns = it) },
            onStatusBar = { s = s.copy(statusBar = it) },
            onIconStyle = { s = s.copy(iconStyle = it) },
            onMonograms = { s = s.copy(monograms = it) },
            onAdb = onAdb,
        )
    }
    SettingsScreen(s, actions)
}

@Composable
internal fun ClockSettingsDemo(
    nav: SettingsNavActions = demoNav(),
    onOpenIdleTab: () -> Unit = {},
    onOpenWeather: () -> Unit = {},
) {
    var s by remember { mutableStateOf(fakeClockState()) }
    val actions = remember {
        ClockSettingsActions(
            nav = nav,
            onOpenIdleTab = onOpenIdleTab,
            onContent = { s = s.copy(content = it) },
            onHour24 = { s = s.copy(hour24 = it) },
            onSeconds = { s = s.copy(seconds = it) },
            onDateFormat = { s = s.copy(dateFormat = it) },
            onWeather = { s = s.copy(weather = it) },
            onOpenWeather = onOpenWeather,
        )
    }
    ClockSettingsScreen(s, actions)
}

@Composable
internal fun IdleSettingsDemo(
    nav: SettingsNavActions = demoNav(),
    onOpenHomeTab: () -> Unit = {},
    onSystemScreensaver: () -> Unit = {},
) {
    var s by remember { mutableStateOf(fakeIdleState()) }
    val actions = remember {
        IdleSettingsActions(
            nav = nav,
            onOpenHomeTab = onOpenHomeTab,
            onMode = { s = s.copy(mode = it) },
            onInterval = { s = s.copy(photoInterval = it) },
            onPhotoSource = { s = s.copy(photoSource = it) },
            onTimeout = { s = s.copy(timeout = it) },
            onOpenCollection = {},
            onPickFolder = {},
            onClockContent = { s = s.copy(clockContent = it) },
            onSeconds = { s = s.copy(seconds = it) },
            onWeather = { s = s.copy(weather = it) },
            onMusic = { s = s.copy(music = it) },
            onTint = { s = s.copy(tint = it) },
            onBlur = { s = s.copy(blur = it) },
            onBlurStrength = { s = s.copy(blurStrength = it) },
            onSystemScreensaver = onSystemScreensaver,
            onDisplayTimeout = {},
        )
    }
    IdleSettingsScreen(s, actions)
}

/** «Вигляд і анімації» на справжніх налаштуваннях: зміни застосовуються одразу через DataStore. */
@Composable
internal fun AppearanceEntry(
    vm: SettingsViewModel,
    nav: SettingsNavActions,
    clockText: String,
    onAdb: () -> Unit,
    onOnboarding: () -> Unit = {},
) {
    val saved by vm.settings.collectAsStateWithLifecycle()
    val device by vm.device.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val cpuTunable = remember(context) { CpuTuner.isAvailable(context) }
    val base = fakeSettingsState()
    val state = base.copy(
        header = SettingsHeaderState(clockText),
        device = device ?: base.device.copy(specs = emptyList()),
    ).withSettings(saved).copy(cpuTunable = cpuTunable)
    val actions = remember(vm, nav, onOnboarding) {
        SettingsActions(
            nav = nav,
            onAnimation = vm::setAnimation,
            onAccent = vm::setAccent,
            onTheme = vm::setTheme,
            onTileSize = vm::setTileSize,
            onClock24 = vm::setClockHour24,
            onPatterns = vm::setPatterns,
            onShowHints = vm::setShowHints,
            onStatusBar = vm::setStatusBar,
            onFastCpu = vm::setFastCpu,
            onIconStyle = vm::setIconStyle,
            onMonograms = vm::setMonograms,
            onAdb = onAdb,
            onOnboarding = onOnboarding,
        )
    }
    SettingsScreen(state, actions)
}

/**
 * «Годинник і заставка → Головний екран» на справжніх налаштуваннях (LN-7.6): формат часу й дати,
 * вміст і секунди пишуться в DataStore, годинник головного екрана їх читає; перемикач погоди
 * вмикає/вимикає віджет через репозиторій погоди.
 */
@Composable
internal fun ClockSettingsEntry(
    vm: SettingsViewModel,
    graph: AppGraph,
    nav: SettingsNavActions,
    clockText: String,
    onOpenIdleTab: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenAlerts: () -> Unit = {},
    onOpenEcoFlow: () -> Unit = {},
) {
    val saved by vm.settings.collectAsStateWithLifecycle()
    val weather by graph.weatherRepository.enabled.collectAsStateWithLifecycle(initialValue = true)
    val sample = remember { fakeClockState().sample }
    val state = fakeClockState()
        .copy(header = SettingsHeaderState(clockText), sample = sample)
        .withSettings(saved, weather)
    val actions = remember(vm, nav, onOpenIdleTab, onOpenWeather, onOpenAlerts, onOpenEcoFlow) {
        ClockSettingsActions(
            nav = nav,
            onOpenIdleTab = onOpenIdleTab,
            onContent = vm::setClockContent,
            onHour24 = vm::setClockHour24,
            onSeconds = vm::setClockSeconds,
            onDateFormat = vm::setDateFormat,
            onWeather = vm::setWeatherEnabled,
            onOpenWeather = onOpenWeather,
            onOpenAlerts = onOpenAlerts,
            onOpenEcoFlow = onOpenEcoFlow,
        )
    }
    ClockSettingsScreen(state, actions)
}

/**
 * «Головний екран» на справжніх даних: автозапуск (LN-13.2) і скидання (LN-20.2). Після скидання
 * хост ([onReset]) показує майстер першого запуску.
 */
@Composable
internal fun HomeSettingsEntry(
    graph: AppGraph,
    nav: SettingsNavActions,
    clockText: String,
    onOpenHidden: () -> Unit,
    onReset: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val apps by graph.appRepository.apps.collectAsStateWithLifecycle()
    val autostart by graph.autostartStore.config.collectAsStateWithLifecycle(initialValue = AutostartConfig())
    val pins by graph.pinnedStore.pins.collectAsStateWithLifecycle(initialValue = null)
    val missing = pins?.let(PinOps::missingBuiltins).orEmpty()
    val state = HomeSettingsUiState(SettingsHeaderState(clockText), apps, autostart, missing)
    val actions = remember(graph, nav, onOpenHidden, onReset) {
        HomeSettingsActions(
            nav = nav,
            onOpenHidden = onOpenHidden,
            onRestoreBuiltin = { id -> scope.launch { graph.pinnedStore.update { PinOps.pin(it, PinRef.Builtin(id)) } } },
            onPickApp = { pkg -> scope.launch { graph.autostartStore.setPackage(pkg) } },
            onDelay = { delay -> scope.launch { graph.autostartStore.setDelay(delay) } },
            onReset = {
                graph.resetLauncher()
                onReset()
            },
        )
    }
    HomeSettingsScreen(state, actions)
}
