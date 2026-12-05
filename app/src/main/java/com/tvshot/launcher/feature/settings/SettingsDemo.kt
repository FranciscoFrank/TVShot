package com.tvshot.launcher.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.autostart.AutostartConfig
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
            onPickFolder = {},
            onClockContent = { s = s.copy(clockContent = it) },
            onSeconds = { s = s.copy(seconds = it) },
            onWeather = { s = s.copy(weather = it) },
            onMusic = { s = s.copy(music = it) },
            onTint = { s = s.copy(tint = it) },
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
    // Поля без сховища (розмір плиток, 24 год, рядок стану) поки лише візуальні.
    var visual by remember { mutableStateOf(fakeSettingsState()) }
    val state = visual.copy(header = SettingsHeaderState(clockText)).withSettings(saved)
    val actions = remember(vm, nav, onOnboarding) {
        SettingsActions(
            nav = nav,
            onAnimation = vm::setAnimation,
            onAccent = vm::setAccent,
            onTheme = vm::setTheme,
            onTileSize = { visual = visual.copy(tileSize = it) },
            onClock24 = { visual = visual.copy(clock24 = it) },
            onPatterns = vm::setPatterns,
            onStatusBar = { visual = visual.copy(statusBar = it) },
            onAdb = onAdb,
            onOnboarding = onOnboarding,
        )
    }
    SettingsScreen(state, actions)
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
    val state = HomeSettingsUiState(SettingsHeaderState(clockText), apps, autostart)
    val actions = remember(graph, nav, onOpenHidden, onReset) {
        HomeSettingsActions(
            nav = nav,
            onOpenHidden = onOpenHidden,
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
