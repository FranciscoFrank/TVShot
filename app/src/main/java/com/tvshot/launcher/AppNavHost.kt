package com.tvshot.launcher

import android.os.SystemClock
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import com.tvshot.launcher.feature.island.IslandFocus
import com.tvshot.launcher.feature.island.AlertIsland
import com.tvshot.launcher.feature.island.EcoFlowIsland
import androidx.compose.ui.input.key.type
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.settings.TileSizePreference
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.feature.settings.AppearanceEntry
import com.tvshot.launcher.feature.settings.LocalUiMode
import com.tvshot.launcher.feature.settings.ModeVisibility
import com.tvshot.launcher.feature.settings.SettingsViewModel
import com.tvshot.launcher.core.nav.Navigator
import com.tvshot.launcher.core.nav.Screen
import com.tvshot.launcher.core.nav.ScreenHost
import com.tvshot.launcher.core.nav.SettingsPage
import com.tvshot.launcher.core.system.storage.StoragePermissionController
import com.tvshot.launcher.feature.cast.CastReceiver
import com.tvshot.launcher.feature.cast.CastRoute
import com.tvshot.launcher.feature.radio.RadioRoute
import com.tvshot.launcher.feature.home.HomeActions
import com.tvshot.launcher.feature.home.HomeBackground
import com.tvshot.launcher.feature.home.HomeLayoutSpec
import com.tvshot.launcher.feature.home.HomeScreen
import com.tvshot.launcher.feature.home.HomeViewModel
import com.tvshot.launcher.feature.home.NetworkPanelHost
import com.tvshot.launcher.feature.home.NoticeLayer
import com.tvshot.launcher.feature.home.Notice
import com.tvshot.launcher.feature.home.Notices
import com.tvshot.launcher.feature.home.newlyMounted
import com.tvshot.launcher.core.system.formatVolumeSize
import com.tvshot.launcher.feature.home.QuickAction
import com.tvshot.launcher.feature.home.QuickMenu
import com.tvshot.launcher.feature.home.QuickMenuState
import com.tvshot.launcher.feature.home.StatusBar
import com.tvshot.launcher.feature.home.fakeQuickMenuState
import com.tvshot.launcher.core.system.MemInfoParser
import com.tvshot.launcher.core.system.Season
import com.tvshot.launcher.core.design.season.LocalSeasonDecor
import com.tvshot.launcher.core.design.season.SeasonDecors
import com.tvshot.launcher.core.system.BackgroundApps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import com.tvshot.launcher.core.system.cec.Ps3Logic
import kotlinx.coroutines.withContext
import com.tvshot.launcher.feature.home.rememberSystemSnapshot
import com.tvshot.launcher.core.system.SleepTimerLogic
import com.tvshot.launcher.feature.idle.IdleSceneHost
import com.tvshot.launcher.feature.lock.PinActions
import com.tvshot.launcher.feature.lock.LauncherModeUi
import com.tvshot.launcher.feature.lock.LockViewModel
import com.tvshot.launcher.feature.lock.PinFlowLogic
import com.tvshot.launcher.feature.lock.PinPurpose
import com.tvshot.launcher.feature.lock.PinScreen
import com.tvshot.launcher.feature.lock.PinUiState
import com.tvshot.launcher.feature.media.MediaActions
import com.tvshot.launcher.feature.media.NetworkSource
import com.tvshot.launcher.feature.media.NetworkSources
import com.tvshot.launcher.core.data.apps.installedOf
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import com.tvshot.launcher.feature.media.MediaKind
import com.tvshot.launcher.feature.media.MediaScreen
import com.tvshot.launcher.feature.media.MediaViewModel
import com.tvshot.launcher.feature.media.FileOpenResult
import com.tvshot.launcher.feature.media.openExternalFile
import com.tvshot.launcher.core.system.storage.action
import com.tvshot.launcher.feature.onboarding.OnboardingRoute
import com.tvshot.launcher.feature.player.MusicPlayerRoute
import com.tvshot.launcher.feature.player.PdfLogic
import com.tvshot.launcher.feature.player.PdfViewerRoute
import com.tvshot.launcher.feature.player.PhotoViewerRoute
import com.tvshot.launcher.feature.player.VideoPlayerRoute
import com.tvshot.launcher.feature.settings.AndroidSettingItem
import com.tvshot.launcher.feature.settings.BackupEntry
import com.tvshot.launcher.feature.settings.ClockSettingsEntry
import com.tvshot.launcher.feature.settings.IslandSettingsEntry
import com.tvshot.launcher.feature.settings.MediaSettingsEntry
import com.tvshot.launcher.feature.settings.FtpEntry
import com.tvshot.launcher.feature.settings.StockAppsEntry
import com.tvshot.launcher.feature.settings.HiddenAppsScreen
import com.tvshot.launcher.feature.settings.HomeSettingsEntry
import com.tvshot.launcher.feature.settings.IdleSettingsEntry
import com.tvshot.launcher.feature.settings.ParentalEntry
import com.tvshot.launcher.feature.settings.SettingsSections
import com.tvshot.launcher.feature.settings.SettingsNavActions
import com.tvshot.launcher.feature.home.WeatherWidget
import com.tvshot.launcher.feature.settings.system.SysNetworkEntry
import com.tvshot.launcher.feature.settings.system.SysDisplayEntry
import com.tvshot.launcher.feature.settings.system.SysSoundEntry
import com.tvshot.launcher.feature.settings.system.SysAppsEntry
import com.tvshot.launcher.feature.settings.system.SysStorageEntry
import com.tvshot.launcher.feature.settings.system.SysDateLangEntry
import com.tvshot.launcher.feature.settings.system.SysSecurityEntry
import com.tvshot.launcher.feature.settings.system.SysAboutEntry
import com.tvshot.launcher.feature.weather.WeatherRoute
import com.tvshot.launcher.feature.alerts.AlertSettingsRoute
import com.tvshot.launcher.feature.island.IslandHost
import com.tvshot.launcher.feature.island.rememberIslandState
import com.tvshot.launcher.feature.weather.rememberWeatherWidget
import com.tvshot.launcher.core.i18n.asString

/** Дії платформи (Intent-и), які навігація не знає: їх надає Activity. */
internal class PlatformActions(
    /** Запускає приймач трансляції (через PIN) або відкриває «Медіа», щоб встановити APK приймача. */
    val openCastReceiver: (CastReceiver) -> Unit,
    val openAndroidSetting: (action: String) -> Unit,
    val openHomePicker: () -> Unit,
    val storagePermission: StoragePermissionController,
    /** Запускає застосунок за пакетом після PIN (батьківський контроль). */
    val launchPackage: (packageName: String) -> Unit = {},
    /** Запускає застосунок за пакетом через батьківський контроль (PIN, розклад). */
    val openAppGated: (packageName: String) -> Unit = {},
    /** Запускає Intent із відомим пакетом (кліп з радіо) через батьківський контроль. */
    val launchGated: (android.content.Intent) -> Unit = {},
)

/**
 * Відображає верхній екран стека [navigator]; інші не компонуються. Тут зібрано всі точки входу
 * (шестерня, плитки «Медіа» й «Трансляція», розділи налаштувань, елементи медіа, клавіша Menu).
 * Екрани працюють на демо-стані (`fake*`), доки не підключені справжні дані.
 */
@Composable
internal fun AppNavHost(
    navigator: Navigator,
    vm: HomeViewModel,
    graph: AppGraph,
    homeActions: HomeActions,
    platform: PlatformActions,
    backgroundPattern: Boolean = true,
    season: Season = Season.None,
    uiMode: UiMode = UiMode.Simple,
    settingsVm: SettingsViewModel,
    lockVm: LockViewModel,
) {
    val pop = remember(navigator) { { navigator.pop(); Unit } }
    // Вхід у «Розширений» іде через PIN, вихід — одразу (LN-3.4).
    val toggleMode = remember(navigator, lockVm) {
        { advanced: Boolean ->
            if (advanced) lockVm.leaveAdvanced() else {
                lockVm.begin(PinPurpose.EnterAdvanced)
                navigator.push(Screen.Pin)
            }
        }
    }
    val nav = remember(navigator, platform) {
        SettingsNavActions(
            onBack = pop,
            onSelectSection = { id -> Screen.forSection(id)?.let(navigator::replace) },
            onAndroidItem = { item: AndroidSettingItem ->
                Screen.forAndroidItem(item.id)?.let(navigator::replace) ?: platform.openAndroidSetting(item.action)
            },
            onAllAndroid = { platform.openAndroidSetting(android.provider.Settings.ACTION_SETTINGS) },
        )
    }
    ScreenHost(navigator) { screen ->
        when (screen) {
            Screen.Home -> HomeEntry(navigator, vm, graph, homeActions, backgroundPattern, season, uiMode, toggleMode)
            is Screen.Settings -> CompositionLocalProvider(LocalUiMode provides uiMode) {
              val sectionId = SettingsSections.idOf(screen.page)
              // Режим упав у «Простий» на технічному розділі: повертаємось на «Вигляд».
              if (!ModeVisibility.isSectionVisible(sectionId, uiMode)) {
                  LaunchedEffect(sectionId) { navigator.replace(Screen.Settings(SettingsPage.Appearance)) }
              } else when (screen.page) {
                SettingsPage.Appearance -> {
                    val clock by vm.clock.collectAsStateWithLifecycle()
                    AppearanceEntry(
                        settingsVm, nav, clock.headerTime,
                        onAdb = { platform.openAndroidSetting(ADB_ACTION) },
                        onOnboarding = { navigator.push(Screen.Onboarding) },
                    )
                }
                SettingsPage.Home -> {
                    val clock by vm.clock.collectAsStateWithLifecycle()
                    HomeSettingsEntry(
                        graph, nav, clock.headerTime,
                        onOpenHidden = { navigator.push(Screen.HiddenApps) },
                        onReset = { navigator.replace(Screen.Onboarding) },
                    )
                }
                SettingsPage.Clock -> {
                    val clock by vm.clock.collectAsStateWithLifecycle()
                    ClockSettingsEntry(
                    settingsVm, graph, nav, clock.headerTime,
                    onOpenIdleTab = { navigator.replace(Screen.Settings(SettingsPage.IdleTab)) },
                    onOpenWeather = { navigator.push(Screen.WeatherSettings) },
                    )
                }
                SettingsPage.Island -> {
                    val clock by vm.clock.collectAsStateWithLifecycle()
                    IslandSettingsEntry(
                        graph, nav, clock.headerTime,
                        onOpenAlerts = { navigator.push(Screen.AlertSettings) },
                        onOpenEcoFlow = { navigator.push(Screen.EcoFlowSettings) },
                    )
                }
                SettingsPage.Media -> {
                    val clock by vm.clock.collectAsStateWithLifecycle()
                    MediaSettingsEntry(graph, nav, clock.headerTime)
                }
                SettingsPage.IdleTab -> {
                    val clock by vm.clock.collectAsStateWithLifecycle()
                    IdleSettingsEntry(
                        graph, nav, clock.headerTime, platform.storagePermission,
                        onOpenHomeTab = { navigator.replace(Screen.Settings(SettingsPage.Clock)) },
                        onSystemScreensaver = { platform.openAndroidSetting(android.provider.Settings.ACTION_DREAM_SETTINGS) },
                        onDisplayTimeout = { platform.openAndroidSetting(android.provider.Settings.ACTION_DISPLAY_SETTINGS) },
                    )
                }
                SettingsPage.Parental -> {
                    val clock by vm.clock.collectAsStateWithLifecycle()
                    ParentalEntry(
                        graph, nav, clock.headerTime, uiMode,
                        onMode = { toggleMode(uiMode == UiMode.Advanced) },
                        onChangePin = {
                            lockVm.begin(PinPurpose.Change)
                            navigator.push(Screen.Pin)
                        },
                    )
                }
                SettingsPage.Backup -> {
                    val clock by vm.clock.collectAsStateWithLifecycle()
                    BackupEntry(graph, nav, clock.headerTime)
                }
                SettingsPage.Ftp -> {
                    val clock by vm.clock.collectAsStateWithLifecycle()
                    FtpEntry(graph, nav, clock.headerTime)
                }
                SettingsPage.Stock -> {
                    val clock by vm.clock.collectAsStateWithLifecycle()
                    StockAppsEntry(nav, clock.headerTime)
                }
                SettingsPage.SysNetwork -> {
                    val clock by vm.clock.collectAsStateWithLifecycle()
                    SysNetworkEntry(graph, nav, clock.headerTime, uiMode, platform.openAndroidSetting)
                }
                SettingsPage.SysDisplay -> {
                    val clock by vm.clock.collectAsStateWithLifecycle()
                    SysDisplayEntry(graph, nav, clock.headerTime, uiMode, platform.openAndroidSetting)
                }
                SettingsPage.SysSound -> {
                    val clock by vm.clock.collectAsStateWithLifecycle()
                    SysSoundEntry(graph, nav, clock.headerTime, uiMode, platform.openAndroidSetting)
                }
                SettingsPage.SysApps -> {
                    val clock by vm.clock.collectAsStateWithLifecycle()
                    SysAppsEntry(graph, nav, clock.headerTime, uiMode, platform.openAndroidSetting)
                }
                SettingsPage.SysStorage -> {
                    val clock by vm.clock.collectAsStateWithLifecycle()
                    SysStorageEntry(graph, nav, clock.headerTime, uiMode, platform.openAndroidSetting)
                }
                SettingsPage.SysDateLang -> {
                    val clock by vm.clock.collectAsStateWithLifecycle()
                    SysDateLangEntry(graph, nav, clock.headerTime, uiMode, platform.openAndroidSetting)
                }
                SettingsPage.SysSecurity -> {
                    val clock by vm.clock.collectAsStateWithLifecycle()
                    SysSecurityEntry(graph, nav, clock.headerTime, uiMode, platform.openAndroidSetting)
                }
                SettingsPage.SysAbout -> {
                    val clock by vm.clock.collectAsStateWithLifecycle()
                    SysAboutEntry(graph, nav, clock.headerTime, uiMode, platform.openAndroidSetting)
                }
              }
            }
            Screen.HiddenApps -> {
                val state by vm.state.collectAsStateWithLifecycle()
                HiddenAppsScreen(
                    hidden = state.hiddenApps,
                    totalApps = state.totalApps,
                    loader = graph.imageLoader,
                    onShow = vm::unhide,
                    onBack = pop,
                )
            }
            Screen.WeatherSettings -> {
                val clock by vm.clock.collectAsStateWithLifecycle()
                WeatherRoute(graph.weatherRepository, clockText = clock.headerTime, onBack = pop)
            }
            Screen.AlertSettings -> {
                val clock by vm.clock.collectAsStateWithLifecycle()
                AlertSettingsRoute(graph, uiMode, clockText = clock.headerTime, onBack = pop)
            }
            Screen.EcoFlowSettings -> {
                val clock by vm.clock.collectAsStateWithLifecycle()
                com.tvshot.launcher.feature.ecoflow.EcoFlowSettingsRoute(graph, clockText = clock.headerTime, onBack = pop)
            }
            Screen.Media -> MediaEntry(navigator, graph, platform, pop, advanced = uiMode == UiMode.Advanced)
            Screen.Cast -> CastRoute(onBack = pop, onOpenReceiver = platform.openCastReceiver)
            Screen.Radio -> RadioRoute(graph, onBack = pop, onClip = platform.launchGated)
            is Screen.VideoPlayer -> VideoPlayerRoute(screen.path, screen.sort, graph, pop)
            is Screen.MusicPlayer -> MusicPlayerRoute(screen.path, screen.sort, graph, pop)
            is Screen.PhotoViewer -> PhotoViewerRoute(screen.path, screen.sort, graph, pop, gallery = screen.gallery)
            is Screen.PdfViewer -> PdfViewerRoute(screen.path, pop)
            Screen.Idle -> IdleSceneHost(graph, onDismiss = pop)
            Screen.Pin -> PinEntry(lockVm, uiMode, pop, platform.launchPackage)
            Screen.Onboarding -> OnboardingEntry(navigator, graph, pop, platform)
        }
    }
}

private const val ADB_ACTION = "android.settings.APPLICATION_DEVELOPMENT_SETTINGS"

@Composable
private fun HomeEntry(
    navigator: Navigator,
    vm: HomeViewModel,
    graph: AppGraph,
    homeActions: HomeActions,
    backgroundPattern: Boolean,
    season: Season,
    uiMode: UiMode,
    toggleMode: (advanced: Boolean) -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val topBar by vm.topBar.collectAsStateWithLifecycle()
    // Годинник читає лише сама верхня панель (LN-17.5): з секундами він тікає щосекунди, і
    // без цього весь головний екран рекомпонувався й перемальовувався раз на секунду.
    val clockState = vm.clock.collectAsStateWithLifecycle()
    val clock = remember(clockState) { { clockState.value } }
    val homeSettings by vm.settings.collectAsStateWithLifecycle()
    val layout = remember(homeSettings.tileSize) {
        if (homeSettings.tileSize == TileSizePreference.Compact) HomeLayoutSpec.Compact else HomeLayoutSpec.Normal
    }
    val weatherWidget by rememberWeatherWidget(graph.weatherRepository, graph.inputActivity)
    val islandState by rememberIslandState(graph)
    val noInternet by vm.noInternet.collectAsStateWithLifecycle(initialValue = null)
    val banner = remember(noInternet) { noInternet?.let { Notices.noInternet(it, SystemClock.elapsedRealtime()) } }
    var quick by remember { mutableStateOf<QuickMenuState?>(null) }
    val quickScope = rememberCoroutineScope()
    val appContext = LocalContext.current.applicationContext
    val backgroundApps = remember(appContext) { BackgroundApps(appContext) }
    val powerControl = graph.powerControl
    var powerOpen by remember { mutableStateOf(false) }
    var closablePackages by remember { mutableStateOf(emptyList<String>()) }
    var usbToast by remember { mutableStateOf<Notice?>(null) }
    var ps3Notice by remember { mutableStateOf<Notice?>(null) }
    LaunchedEffect(ps3Notice) {
        val n = ps3Notice ?: return@LaunchedEffect
        delay(n.timeoutMs ?: Notices.PS3_TIMEOUT_MS)
        if (ps3Notice == n) ps3Notice = null
    }
    // «Розширений»: OK на чипі мережі відкриває бічну панель (LN-5.4), «Простий» одразу веде в налаштування.
    var networkOpen by remember { mutableStateOf(false) }
    val advanced = uiMode == UiMode.Advanced
    val actions = remember(homeActions, advanced) {
        if (advanced) homeActions.copy(onNetwork = { networkOpen = true }) else homeActions
    }
    var restoreTick by remember { mutableIntStateOf(0) }
    // Тост флешки (LN-8.2): лише на нове монтування, поки Home видимий (STARTED); перший знімок
    // і томи, змонтовані у фоні, мовчать, щоб не красти фокус у застосунку, що працює.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(graph, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var known: Set<String>? = null
            graph.storageMonitor.volumes().collect { volumes ->
                val arrived = newlyMounted(known, volumes).firstOrNull()
                known = volumes.map { it.id }.toSet()
                if (arrived != null && quick == null && !networkOpen) {
                    usbToast = Notices.usbFound(
                        sizeText = formatVolumeSize(arrived.totalBytes)?.asString(appContext.resources).orEmpty(),
                        videos = 0,
                        tracks = 0,
                        nowMs = SystemClock.elapsedRealtime(),
                        volumeId = arrived.id,
                    )
                }
            }
        }
    }
    // Стан PS3 (LN-26.4): опитування по CEC лише поки Home видимий (STARTED) і лише в збірці з CEC.
    LaunchedEffect(graph, lifecycle) {
        if (!graph.ps3Monitor.available) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                graph.ps3Monitor.refresh()
                delay(Ps3Logic.POLL_INTERVAL_MS)
            }
        }
    }
    // Фокус повертається на елемент, що мав його перед відкриттям екрана чи меню.
    val restoreKey = remember(restoreTick) { vm.focusedKey }
    val islandFocus = remember { IslandFocus() }
    val focusManager = LocalFocusManager.current
    Box {
        val seasonDecor = if (backgroundPattern) SeasonDecors.of(season) else null
        CompositionLocalProvider(LocalSeasonDecor provides seasonDecor) {
        HomeScreen(
            state = state,
            topBar = topBar,
            clock = clock,
            loader = graph.imageLoader,
            actions = actions,
            restoreFocusKey = restoreKey,
            restoreFocusTick = restoreTick,
            // Кожна кнопка пульта відкладає фонові оновлення UI (InputActivity); Menu відкриває швидке меню.
            modifier = Modifier.onPreviewKeyEvent {
                graph.inputActivity.onInput()
                if (it.type == KeyEventType.KeyDown && it.key == Key.Menu && quick == null) {
                    quick = fakeQuickMenuState().copy(
                        backgroundApps = null, estimatedFreeMb = 0, advancedMode = advanced,
                        ps3Power = graph.ps3Monitor.state.value.power.takeIf { graph.ps3Monitor.available },
                    )
                    true
                } else false
            }.onKeyEvent {
                // LN-25.6: → з краю (праворуч більше нічого) переходить на острівець.
                if (it.type != KeyEventType.KeyDown || it.key != Key.DirectionRight) return@onKeyEvent false
                focusManager.moveFocus(FocusDirection.Right) || islandFocus.enterFromEdge()
            },
            background = { HomeBackground(enabled = backgroundPattern, season = season) },
            weather = weatherWidget?.let { w -> { WeatherWidget(w.now, w.fahrenheit) } },
            island = {
                IslandHost(islandState, graph.islandMemory, onOpen = { id ->
                    navigator.push(
                        when (id) {
                            EcoFlowIsland.ID -> Screen.EcoFlowSettings
                            AlertIsland.ID -> Screen.AlertSettings
                            else -> Screen.Settings(SettingsPage.Island)
                        },
                    )
                }, focus = islandFocus)
            },
            advanced = uiMode == UiMode.Advanced,
            layout = layout,
            statusRow = {
                // Опитування /proc працює лише коли рядок видно («Розширений» і не вимкнено у «Вигляді»).
                if (ModeVisibility.showStatusBar(uiMode, homeSettings.statusBar)) {
                    val snapshot by rememberSystemSnapshot(graph.systemMonitor, graph.inputActivity)
                    StatusBar(snapshot)
                }
            },
        )
        }
        // Банер лише інформує й не бере фокус; дію виконує чип мережі (↑ з першого ряду).
        NoticeLayer(
            banner = banner,
            toast = usbToast,
            info = ps3Notice,
            onOpenMedia = {
                graph.pendingMediaSource = usbToast?.payload
                usbToast = null
                navigator.push(Screen.Media)
            },
            onLater = { usbToast = null; restoreTick++ },
            onToastExpired = { usbToast = null; restoreTick++ },
        )
        if (networkOpen && advanced) {
            NetworkPanelHost(
                onOpenSettings = { networkOpen = false; restoreTick++; homeActions.onNetwork() },
                onClose = { networkOpen = false; restoreTick++ },
            )
        }
        // Справжня памʼять з /proc/meminfo і фонові застосунки (I/O не в головному потоці, LN-14.1).
        val quickOpen = quick != null
        LaunchedEffect(quickOpen) {
            if (!quickOpen) return@LaunchedEffect
            val mem = withContext(Dispatchers.IO) {
                runCatching { MemInfoParser.parse(java.io.File("/proc/meminfo").readText()) }.getOrNull()
            } ?: return@LaunchedEffect
            val mb = 1024.0 * 1024
            quick = quick?.copy(
                memUsedMb = Math.round((mem.totalBytes - mem.availableBytes) / mb).toInt(),
                memTotalMb = Math.round(mem.totalBytes / mb).toInt(),
            )
            val apps = withContext(Dispatchers.IO) { runCatching { backgroundApps.snapshot() }.getOrNull() } ?: return@LaunchedEffect
            closablePackages = apps.packages
            quick = quick?.copy(backgroundApps = apps.labels, estimatedFreeMb = apps.estimateMb)
        }
        // Залишок таймера сну (LN-14.7) для підказки пункту «Живлення»; оновлюється, поки меню відкрите.
        val sleepLeft by graph.sleepTimer.remaining.collectAsStateWithLifecycle()
        LaunchedEffect(quickOpen) { if (quickOpen) graph.sleepTimer.trackWhileVisible() }
        quick?.let { menu ->
            QuickMenu(
                state = menu.copy(sleepTimerText = sleepLeft?.let { SleepTimerLogic.label(it).asString() }),
                onAction = { action ->
                    if (action == QuickAction.FreeMemory) {
                        val packages = closablePackages
                        quickScope.launch {
                            val freed = withContext(Dispatchers.IO) { backgroundApps.kill(packages) }
                            closablePackages = emptyList()
                            quick = quick?.copy(freedMb = freed, backgroundApps = emptyList())
                        }
                    } else {
                        quick = null
                        when (action) {
                            QuickAction.Settings -> navigator.push(Screen.Settings())
                            QuickAction.Sleep -> navigator.push(Screen.Idle)
                            QuickAction.ToggleMode -> toggleMode(uiMode == UiMode.Advanced)
                            QuickAction.Power -> powerOpen = true
                            QuickAction.Ps3 -> {
                                restoreTick++
                                quickScope.launch { runPs3Toggle(graph.ps3Monitor, appContext.resources) { ps3Notice = it } }
                            }
                            else -> restoreTick++
                        }
                    }
                },
                onDismiss = { quick = null; restoreTick++ },
            )
        }
        if (powerOpen) {
            com.tvshot.launcher.feature.home.PowerDialog(powerControl, graph.sleepTimer, onDismiss = { powerOpen = false; restoreTick++ })
        }
    }
}

@Composable
private fun MediaEntry(
    navigator: Navigator,
    graph: AppGraph,
    platform: PlatformActions,
    pop: () -> Unit,
    advanced: Boolean,
) {
    val vm: MediaViewModel = viewModel(factory = MediaViewModel.factory(graph))
    val baseState by vm.state.collectAsStateWithLifecycle()
    val mini by graph.audio.miniState.collectAsStateWithLifecycle(initialValue = null)
    val context = LocalContext.current.applicationContext
    val network by produceState(emptyList<NetworkSource>()) {
        value = withContext(Dispatchers.IO) { NetworkSources.list(context.packageManager.installedOf(NetworkSources.MEDIA_CENTER)) }
    }
    val state = remember(baseState, mini, network) { baseState.copy(miniPlayer = mini, network = network) }
    val permission by platform.storagePermission.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(vm) {
        vm.open(graph.pendingMediaSource)
        graph.pendingMediaSource = null
    }
    LaunchedEffect(vm, permission) { vm.setPermission(permission) }
    LaunchedEffect(vm, advanced) { vm.setAdvanced(advanced) }
    // Томи слухаються лише поки екран видимий (STARTED).
    LaunchedEffect(vm, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { vm.observeVolumes() }
    }
    val actions = remember(vm, navigator, platform, advanced) {
        MediaActions(
            onItemMenu = vm::onItemMenu,
            onFileAction = vm::onFileAction,
            onConfirmDelete = vm::confirmDelete,
            onSubmitName = vm::submitName,
            onDismissDialog = vm::dismissDialog,
            onNewFolder = vm::onNewFolder,
            onPaste = vm::paste,
            onCancelClip = vm::cancelClip,
            onCancelOperation = vm::cancelOperation,
            onBack = { if (vm.onBack()) pop() },
            onFilter = vm::setFilter,
            onSort = vm::nextSort,
            onSource = vm::selectSource,
            onPermission = { platform.storagePermission.perform(platform.storagePermission.state.value.action()) },
            onOpenSystemStorage = platform.openAndroidSetting,
            onNetworkSource = { id -> NetworkSources.packageOf(id)?.let(platform.openAppGated) },
            onMiniPlayPause = graph.audio::toggle,
            onMiniNext = graph.audio::next,
            onItem = { path ->
                vm.onItem(path)?.let { target ->
                    when (target.kind) {
                        MediaKind.Video -> navigator.push(Screen.VideoPlayer(target.path, target.sort))
                        MediaKind.Audio -> navigator.push(Screen.MusicPlayer(target.path, target.sort))
                        MediaKind.Photo -> navigator.push(Screen.PhotoViewer(target.path, target.sort, target.gallery))
                        MediaKind.Folder -> Unit
                        MediaKind.File if PdfLogic.isPdf(target.path) -> navigator.push(Screen.PdfViewer(target.path))
                        MediaKind.File if PdfLogic.isPresentation(target.path) ->
                            vm.showNotice(UiText.res(R.string.media_notice_presentation))
                        MediaKind.File -> when (openExternalFile(context, target.path, advanced)) {
                            FileOpenResult.NoHandler -> vm.showNotice(UiText.res(R.string.media_notice_no_handler))
                            FileOpenResult.AdvancedOnly -> vm.showNotice(UiText.res(R.string.media_notice_advanced_only))
                            FileOpenResult.Opened -> Unit
                        }
                    }
                }
            },
            onContinue = { path ->
                vm.onContinue(path)?.let { target -> navigator.push(Screen.VideoPlayer(target.path, target.sort)) }
            },
        )
    }
    MediaScreen(state, actions)
}

/** Екран PIN на [LockViewModel]: цифри з D-pad і пульта, перевірка й створення PIN. */
@Composable
private fun PinEntry(vm: LockViewModel, uiMode: UiMode, pop: () -> Unit, launchPackage: (String) -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(s.finished) {
        if (!s.finished) return@LaunchedEffect
        pop()
        s.unlockedPackage?.let(launchPackage)
    }
    val actions = remember(vm, pop) { PinActions(vm::onDigit, vm::onBackspace, vm::onConfirm, pop) }
    val flow = s.flow
    val ui = PinUiState(
        entry = s.entry,
        mode = if (uiMode == UiMode.Advanced) LauncherModeUi.Advanced else LauncherModeUi.Simple,
        title = flow?.let(PinFlowLogic::title) ?: UiText.Empty,
        subtitle = flow?.let(PinFlowLogic::subtitle) ?: UiText.Empty,
        notice = flow?.let(PinFlowLogic::notice),
        showModes = flow?.purpose != PinPurpose.UnlockApp,
    )
    PinScreen(ui, actions)
}

@Composable
private fun OnboardingEntry(navigator: Navigator, graph: AppGraph, pop: () -> Unit, platform: PlatformActions) {
    OnboardingRoute(
        settings = graph.launcherSettings,
        weather = graph.weatherRepository,
        onOtherCity = { navigator.push(Screen.WeatherSettings) },
        onOpenHomePicker = platform.openHomePicker,
        onClose = pop,
    )
}

/**
 * Дія «Увімкнути/Вимкнути PS3» зі швидкого меню (LN-26.5): надсилає кадри, показує банер
 * ([onNotice]) і через [Ps3Logic.REFRESH_AFTER_ACTION_MS] перечитує стан.
 */
private suspend fun runPs3Toggle(monitor: com.tvshot.launcher.core.system.cec.Ps3Monitor, resources: android.content.res.Resources, onNotice: (Notice) -> Unit) {
    val hdmi = monitor.state.value.hdmiPort
    val message = when (monitor.toggle()) {
        com.tvshot.launcher.core.system.cec.Ps3Power.Standby -> Ps3Logic.powerOnNotice(hdmi)
        com.tvshot.launcher.core.system.cec.Ps3Power.On -> Ps3Logic.POWER_OFF_NOTICE
        else -> Ps3Logic.SEND_FAILED_NOTICE
    }
    onNotice(Notices.ps3(message.asString(resources), SystemClock.elapsedRealtime()))
    delay(Ps3Logic.REFRESH_AFTER_ACTION_MS)
    monitor.refresh()
}
