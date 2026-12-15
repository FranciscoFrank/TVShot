package com.tvshot.launcher

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.core.net.toUri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import android.view.MotionEvent
import androidx.compose.runtime.CompositionLocalProvider
import com.tvshot.launcher.core.design.AppIconConfig
import com.tvshot.launcher.core.design.HintSink
import com.tvshot.launcher.core.design.LocalAppIconConfig
import com.tvshot.launcher.core.design.LocalHintSink
import com.tvshot.launcher.feature.input.InputController
import com.tvshot.launcher.feature.input.InputOverlay
import com.tvshot.launcher.feature.input.LocalCursorBusy
import com.tvshot.launcher.feature.input.LocalTypeTargets
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.tvshot.launcher.core.data.settings.LauncherSettingsState
import com.tvshot.launcher.core.data.settings.resolve
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.data.pins.BuiltinId
import java.time.LocalDateTime
import java.time.LocalTime
import com.tvshot.launcher.core.data.apps.launchIntent
import com.tvshot.launcher.feature.lock.AppGate
import com.tvshot.launcher.feature.lock.GateDecision
import com.tvshot.launcher.core.nav.NavViewModel
import com.tvshot.launcher.core.nav.Screen
import com.tvshot.launcher.core.nav.SettingsPage
import com.tvshot.launcher.feature.home.HomeTile
import com.tvshot.launcher.feature.cast.CastLogic
import com.tvshot.launcher.feature.cast.CastReceiver
import com.tvshot.launcher.feature.cast.miracast.MiracastSupport
import com.tvshot.launcher.feature.home.HomeActions
import com.tvshot.launcher.feature.home.HomeViewModel
import com.tvshot.launcher.core.system.Season
import com.tvshot.launcher.core.system.SeasonOverride
import com.tvshot.launcher.core.system.storage.StoragePermission
import com.tvshot.launcher.core.system.storage.StoragePermissionController

import com.tvshot.launcher.feature.lock.LockViewModel
import com.tvshot.launcher.feature.lock.PinPurpose
import com.tvshot.launcher.feature.settings.AndroidSettingsLinks
import com.tvshot.launcher.feature.settings.SettingsViewModel
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.core.system.NetworkKind
import com.tvshot.launcher.core.system.cpu.CpuTuner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Єдина Activity лаунчера (HOME). Back на головному екрані нічого не робить (CLAUDE.md §5).
 */
class MainActivity : ComponentActivity() {
    private val graph get() = (application as TvShotApp).graph
    private val vm: HomeViewModel by viewModels { HomeViewModel.factory(graph) }
    private val navVm: NavViewModel by viewModels()
    private val storagePermission by lazy {
        StoragePermissionController(this, graph.storagePermissionPrefs, lifecycleScope) { openAppInfo(packageName) }
    }

    private val lockVm: LockViewModel by viewModels { LockViewModel.factory(graph) }
    private val settingsVm: SettingsViewModel by viewModels { SettingsViewModel.factory(graph) }

    /** Тип елемента у фокусі для панелі підказок (LN-4). */
    private val hintSink = HintSink()

    /** Режим вводу (пульт / миша / клавіатура), Esc як Back і друк у поле (LN-19). */
    private val input = InputController(
        onBack = { onBackPressedDispatcher.onBackPressed() },
        // Повтор клавіші після переведення фокуса на поле: вдруге вона вже проходить повз.
        replay = { e -> window.decorView.post { window.decorView.dispatchKeyEvent(e) } },
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Репозиторій і монітори працюють лише поки екран видимий (STARTED).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.start()
                try {
                    awaitCancellation()
                } finally {
                    vm.stop()
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { watchAdvancedTimeout() }
        }
        // «Швидкий відгук процесора» (LN-14.6): при кожному поверненні, бо система може скинути governor.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                graph.launcherSettings.settings.map { it.fastCpu }.distinctUntilChanged().collect { fast ->
                    withContext(Dispatchers.IO) { CpuTuner.apply(applicationContext, fast) }
                }
            }
        }
        // Перший запуск: Home малюється одразу, майстер зверху лише після асинхронного читання
        // DataStore, тож холодний старт не чекає на нього. Позначка ставиться до показу (раз).
        lifecycleScope.launch {
            if (!graph.onboardingStore.isDone()) {
                graph.onboardingStore.markDone()
                navVm.navigator.push(Screen.Onboarding)
            }
        }
        openDebugScreen(intent)
        if (savedInstanceState == null) {
            openIdleSettingsIfRequested(intent)
            showIdleIfRequested(intent)
        }
        setContent {
            val navigator = navVm.navigator
            val settings by graph.launcherSettings.settings
                .collectAsStateWithLifecycle(initialValue = LauncherSettingsState())
            // Хвилинний тик годинника перераховує автотему (світла/темна за часом доби).
            // Лише зміна хвилини: з секундами текст годинника тікає щосекунди, а читання тут
            // рекомпонувало б увесь екран раз на секунду (LN-17.5).
            val minuteTicks = remember {
                graph.clockMonitor.text.map { System.currentTimeMillis() / 60_000L }.distinctUntilChanged()
            }
            val clockTick by minuteTicks.collectAsStateWithLifecycle(initialValue = System.currentTimeMillis() / 60_000L)
            val themeMode = remember(settings.theme, clockTick) { settings.theme.resolve(LocalTime.now()) }
            // Сезон перевіряється при старті й на хвилинному тику (опівночі змінюється дата), LN-29.
            val season = remember(clockTick, settings.seasonalDecor) {
                if (settings.seasonalDecor) SeasonOverride.current() else Season.None
            }
            val actions = remember {
                HomeActions(
                    onTile = ::openTile,
                    onApp = { entry -> launchGated(launchIntent(entry)) },
                    onPinHint = ::showPinHint,
                    onPin = vm::pin,
                    onUnpin = vm::unpin,
                    onMove = vm::movePinned,
                    onHide = { vm.hide(it.packageName) },
                    onInfo = ::openAppInfo,
                    onUninstall = ::uninstall,
                    onNetwork = ::openNetworkSettings,
                    onUsb = { openSettings(Settings.ACTION_INTERNAL_STORAGE_SETTINGS) },
                    onSettings = { navigator.push(Screen.Settings()) },
                    onFocusKey = { vm.focusedKey = it },
                    onContinue = { path -> navigator.push(Screen.VideoPlayer(path)) },
                )
            }
            val platform = remember {
                PlatformActions(
                    openCastReceiver = ::openCastReceiver,
                    openAndroidSetting = ::openSettings,
                    openHomePicker = { openSettings(Settings.ACTION_HOME_SETTINGS) },
                    storagePermission = storagePermission,
                    launchPackage = ::launchAfterUnlock,
                    openAppGated = ::openAppGated,
                    launchGated = ::launchClip,
                )
            }
            val iconConfig = remember(settings.appIconStyle, settings.monogramsForUnmapped) {
                AppIconConfig(settings.appIconStyle, settings.monogramsForUnmapped)
            }
            TvShotTheme(mode = themeMode, accent = settings.accent, animationMode = settings.animationMode) {
                // Кожна кнопка на будь-якому екрані відкладає автоповернення з «Розширеного» (LN-3.4).
                CompositionLocalProvider(
                    LocalHintSink provides hintSink,
                    LocalTypeTargets provides input.typeTargets,
                    LocalCursorBusy provides input.busy,
                    LocalAppIconConfig provides iconConfig,
                ) {
                Box(
                    Modifier.onPreviewKeyEvent {
                        graph.advancedTimeout.onInput()
                        input.onKey(it.nativeKeyEvent)
                    },
                ) {
                AppNavHost(
                    navigator, vm, graph, actions, platform,
                    backgroundPattern = settings.backgroundPattern,
                    season = season,
                    uiMode = settings.uiMode,
                    settingsVm = settingsVm,
                    lockVm = lockVm,
                )
                InputOverlay(input, hintSink, settings.uiMode, settings.showHints, canGoBack = navigator.canPop)
                }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        input.start(this)
    }

    override fun onStop() {
        input.stop()
        super.onStop()
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        input.onMotion(ev)
        return super.dispatchGenericMotionEvent(ev)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        input.onMotion(ev)
        return super.dispatchTouchEvent(ev)
    }

    override fun onResume() {
        super.onResume()
        storagePermission.refresh()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == StoragePermission.REQUEST_CODE) storagePermission.refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // HOME на пульті, поки відкрито наш екран (Радіо, Медіа, налаштування): назад на головний.
        // Відколи MboxLauncher вимкнено, інакше HOME з глибини лаунчера нічого не робив.
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            navVm.navigator.popToRoot()
        }
        openDebugScreen(intent)
        openIdleSettingsIfRequested(intent)
        showIdleIfRequested(intent)
    }

    /** Таймер сну без права на сон (LN-14.7) просить показати заставку. */
    private fun showIdleIfRequested(intent: Intent?) {
        if (intent?.getBooleanExtra(com.tvshot.launcher.core.system.SleepTimerLogic.ExtraShowIdle, false) == true) {
            navVm.navigator.push(Screen.Idle)
        }
    }

    /**
     * Поки екран видимий і режим «Розширений», чекає кінця тайм-ауту й повертає «Простий».
     * Режим, збережений до перезапуску процесу, теж отримує відлік. Поза STARTED не працює.
     */
    private suspend fun watchAdvancedTimeout() {
        val timeout = graph.advancedTimeout
        graph.launcherSettings.settings.map { it.uiMode }.distinctUntilChanged().collectLatest { mode ->
            if (mode != UiMode.Advanced) {
                timeout.onSimpleEntered()
                return@collectLatest
            }
            if (!timeout.isActive) timeout.onAdvancedEntered()
            while (true) {
                val wait = timeout.remainingMs() ?: break
                delay(wait.coerceAtLeast(1_000L))
                if (timeout.shouldReturnToSimple()) {
                    graph.launcherSettings.setUiMode(UiMode.Simple)
                    break
                }
            }
        }
    }

    /** Кнопка налаштувань системної заставки запускає activity-alias: відкриваємо вкладку «Заставка». */
    private fun openIdleSettingsIfRequested(intent: Intent?) {
        if (intent?.component?.className == IDLE_SETTINGS_ALIAS) {
            navVm.navigator.push(Screen.Settings(SettingsPage.IdleTab))
        }
    }

    /** Плитки «Медіа» й «Трансляція» відкривають власні екрани, решта запускає застосунок. */
    private fun openTile(tile: HomeTile) {
        when ((tile as? HomeTile.Builtin)?.id) {
            BuiltinId.Media -> navVm.navigator.push(Screen.Media)
            BuiltinId.Cast -> openCastTile()
            BuiltinId.Radio -> navVm.navigator.push(Screen.Radio)
            null -> vm.intentFor(tile)?.let(::launchGated)
        }
    }

    /**
     * Лише debug-збірка: `adb shell am start -n <pkg>/.MainActivity --es screen idle|pin|onboarding|weather|…`
     * відкриває екран без пункту меню (заставка, PIN, майстер, погода).
     */
    private fun openDebugScreen(intent: Intent?) {
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0) return
        Screen.forDebugName(intent?.getStringExtra("screen"))?.let {
            if (it == Screen.Pin) lockVm.begin(PinPurpose.EnterAdvanced)
            navVm.navigator.push(it)
        }
    }

    /**
     * Запуск застосунку з лаунчера через ворота батьківського контролю (LN-15): заблокований
     * застосунок спершу просить PIN. Це зручність, а не захист: системні налаштування й інші
     * лаунчери ворота обходять.
     */
    private fun launchGated(intent: Intent, resumeAfterPin: Boolean = false, gatePackage: String? = null) {
        // Кожен запуск перезаписує intent, що чекає PIN: скасований кліп не має «вистрілити»
        // пізніше, коли той самий застосунок відкриють із плитки.
        val pkg = gatePackage ?: intent.component?.packageName ?: intent.`package`
        pendingGated = if (resumeAfterPin) intent else null
        pendingGatePkg = if (resumeAfterPin) pkg ?: intent.`package` else null
        if (pkg == null) {
            launch(intent)
            return
        }
        lifecycleScope.launch {
            val now = LocalDateTime.now()
            val decision = AppGate.decide(
                config = graph.parentalStore.config.first(),
                pinSet = graph.pinStore.isSet.first(),
                packageName = pkg,
                now = now,
                graceActive = graph.unlockGrace.isActive(),
            )
            when (decision) {
                GateDecision.Allow -> {
                    pendingGated = null
                    launch(intent)
                }
                GateDecision.NeedPin -> {
                    lockVm.beginUnlock(pkg)
                    navVm.navigator.push(Screen.Pin)
                }
                is GateDecision.Unavailable -> {
                    lockVm.beginUnlock(pkg, decision.message)
                    navVm.navigator.push(Screen.Pin)
                }
            }
        }
    }

    /**
     * Плитка «Трансляція»: одразу власна сторінка Miracast (LN-11.7), якщо збірка її має;
     * інакше екран-інструкція з вибором приймача.
     */
    private fun openCastTile() {
        lifecycleScope.launch {
            val own = withContext(Dispatchers.IO) { MiracastSupport.isAvailable(applicationContext) }
            if (own) openMiracast() else navVm.navigator.push(Screen.Cast)
        }
    }

    /**
     * Кнопка екрана «Трансляція» (LN-11.1): приймач запускається через батьківський контроль,
     * а якщо приймача немає, відкривається «Медіа»: APK приймача ставиться з флешки (Play Маркет вимкнено).
     */
    private fun openCastReceiver(receiver: CastReceiver) {
        val pkg = when (receiver) {
            CastReceiver.AirScreen -> CastLogic.AIRSCREEN
            CastReceiver.Miracast -> {
                openMiracast()
                return
            }
            CastReceiver.None -> {
                navVm.navigator.push(Screen.Media)
                return
            }
        }
        openAppGated(pkg)
    }

    /**
     * Власний приймач (LN-11.7) у збірці `system`, інакше стоковий `com.droidlogic.miracast`.
     * Батьківський контроль рахує обидва як стоковий пакет: обмеження для Miracast однакове.
     */
    private fun openMiracast() {
        lifecycleScope.launch {
            val own = withContext(Dispatchers.IO) { MiracastSupport.isAvailable(applicationContext) }
            if (!own) {
                openAppGated(CastLogic.MIRACAST)
                return@launch
            }
            val s = graph.launcherSettings.settings.first()
            val intent = MiracastSupport.intent(
                this@MainActivity,
                s.theme.resolve(LocalTime.now()),
                s.accent,
                s.animationMode,
            )
            launchGated(intent, resumeAfterPin = true, gatePackage = CastLogic.MIRACAST)
        }
    }

    /** Запускає застосунок за пакетом через батьківський контроль. */
    private fun openAppGated(pkg: String) {
        val intent = packageManager.getLaunchIntentForPackage(pkg)
            ?: packageManager.getLeanbackLaunchIntentForPackage(pkg)
            ?: return
        launchGated(intent)
    }

    /** Intent, що чекає PIN (кліп з радіо): після розблокування запускаємо саме його, а не головний екран застосунку. */
    private var pendingGated: Intent? = null

    /** Пакет, за яким ворота перевіряли [pendingGated] (власний Miracast перевіряється як стоковий). */
    private var pendingGatePkg: String? = null

    private fun launchClip(intent: Intent) = launchGated(intent, resumeAfterPin = true)

    /** Після правильного PIN: запускає застосунок без повторної перевірки. */
    private fun launchAfterUnlock(packageName: String) {
        pendingGated?.takeIf { (pendingGatePkg ?: it.`package`) == packageName }?.let {
            pendingGated = null
            launch(it)
            return
        }
        graph.appRepository.apps.value.firstOrNull { it.packageName == packageName }
            ?.let { launch(launchIntent(it)) }
    }

    private fun launch(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "Немає активності для $intent", e)
        } catch (e: SecurityException) {
            Log.w(TAG, "Заборонено запуск $intent", e)
        }
    }

    /** Відкриває екран налаштувань Android; фолбек — загальні налаштування (CLAUDE.md §7). */
    private fun openSettings(action: String) {
        val resolved = AndroidSettingsLinks.resolve(action) { a ->
            Intent(a).resolveActivity(packageManager) != null
        }
        launch(Intent(resolved).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /**
     * Налаштування мережі: для Ethernet спершу `ETHERNET_SETTINGS` (є не на всіх прошивках), потім Wi-Fi,
     * потім загальні налаштування; береться перший, що має обробник.
     */
    private fun openNetworkSettings() {
        val candidates = buildList {
            if (vm.topBar.value.network.kind == NetworkKind.Ethernet) add(ETHERNET_SETTINGS_ACTION)
            add(Settings.ACTION_WIFI_SETTINGS)
        }
        val intent = candidates.map { Intent(it).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            .firstOrNull { it.resolveActivity(packageManager) != null }
            ?: Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        launch(intent)
    }

    /** «Закріпити» в сітці лише підказує, як закріпити (повний потік: меню дій на довге OK). */
    private fun showPinHint() {
        Toast.makeText(this, "Утримуйте OK на застосунку, щоб закріпити його", Toast.LENGTH_LONG).show()
    }

    /** Екран «Про застосунок»; фолбек — загальні налаштування (CLAUDE.md §7). */
    private fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri())
        launch(resolvable(intent) ?: Intent(Settings.ACTION_SETTINGS))
    }

    /** Системний діалог видалення; у меню пункт прихований для системних застосунків. */
    private fun uninstall(packageName: String) {
        val uri = "package:$packageName".toUri()
        resolvable(Intent(Intent.ACTION_DELETE, uri))?.let(::launch)
    }

    private fun resolvable(intent: Intent): Intent? =
        intent.takeIf { it.resolveActivity(packageManager) != null }

    private companion object {
        const val TAG = "TvShotHome"
        const val IDLE_SETTINGS_ALIAS = "com.tvshot.launcher.IdleSettingsEntry"
        const val ETHERNET_SETTINGS_ACTION = "android.settings.ETHERNET_SETTINGS"
    }
}
