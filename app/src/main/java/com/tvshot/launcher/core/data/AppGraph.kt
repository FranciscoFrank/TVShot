package com.tvshot.launcher.core.data

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import androidx.datastore.preferences.preferencesDataStore
import com.tvshot.launcher.BuildConfig
import com.tvshot.launcher.core.data.apps.AppRepository
import com.tvshot.launcher.core.ftp.FtpController
import com.tvshot.launcher.core.ftp.FtpRoots
import com.tvshot.launcher.core.ftp.FtpRuntime
import com.tvshot.launcher.core.ftp.FtpSettingsStore
import com.tvshot.launcher.core.data.backup.BackupRepository
import com.tvshot.launcher.core.data.apps.HiddenAppsStore
import com.tvshot.launcher.core.data.image.AppImageLoader
import com.tvshot.launcher.core.data.media.MediaBrowser
import com.tvshot.launcher.core.data.media.PlaybackPositionStore
import com.tvshot.launcher.core.data.media.StoragePermissionPrefs
import com.tvshot.launcher.feature.player.AudioPlayback
import com.tvshot.launcher.core.system.storage.StorageMonitor
import com.tvshot.launcher.core.data.pins.PinnedStore
import com.tvshot.launcher.core.data.lock.AdvancedModeTimeout
import com.tvshot.launcher.core.data.lock.ParentalStore
import com.tvshot.launcher.core.data.lock.PinStore
import com.tvshot.launcher.core.data.lock.PinThrottle
import com.tvshot.launcher.core.data.lock.UnlockGrace
import com.tvshot.launcher.core.data.autostart.AutostartStore
import com.tvshot.launcher.core.data.settings.LauncherReset
import com.tvshot.launcher.core.data.settings.LauncherSettings
import com.tvshot.launcher.core.data.settings.OnboardingStore
import com.tvshot.launcher.feature.idle.IdleSettingsStore

import com.tvshot.launcher.core.data.weather.DataStoreWeatherStorage
import com.tvshot.launcher.core.data.weather.UrlConnectionFetcher
import com.tvshot.launcher.core.data.weather.WeatherRepository
import com.tvshot.launcher.core.system.net.TlsConfig
import com.tvshot.launcher.core.system.ClockMonitor
import com.tvshot.launcher.core.system.InputActivity
import com.tvshot.launcher.core.system.NetworkMonitor
import com.tvshot.launcher.core.system.SystemMonitor
import com.tvshot.launcher.core.system.SleepTimer
import com.tvshot.launcher.core.system.SleepTimerLogic
import com.tvshot.launcher.core.system.UsbMonitor

/** Єдиний екземпляр DataStore: його ж читає й ресивер автозапуску. */
internal val Context.settingsDataStore by preferencesDataStore(name = "settings")

/**
 * Ручний DI: усі довгоживучі сервіси застосунку. Створюється в [com.tvshot.launcher.TvShotApp];
 * монітори нічого не роблять, доки їх не викликали `start()` (на `Lifecycle.STARTED`).
 */
class AppGraph(context: Context) {
    private val appContext = context.applicationContext

    /** Resources for resolving [com.tvshot.launcher.core.i18n.UiText] in ViewModels that still hold plain strings. */
    val resources: android.content.res.Resources get() = appContext.resources
    val appRepository = AppRepository(appContext)
    val imageLoader = AppImageLoader(appContext)
    val deviceInfoReader = com.tvshot.launcher.core.system.DeviceInfoReader(appContext)
    val pinnedStore = PinnedStore(appContext.settingsDataStore)
    val hiddenAppsStore = HiddenAppsStore(appContext.settingsDataStore)
    val launcherSettings = LauncherSettings(appContext.settingsDataStore)
    /** Налаштування медіа й плеєра (LN-33.6). */
    val mediaSettings = com.tvshot.launcher.core.data.settings.MediaSettings(appContext.settingsDataStore)
    val onboardingStore = OnboardingStore(appContext.settingsDataStore)
    val autostartStore = AutostartStore(appContext.settingsDataStore)
    /** Скидання даних лаунчера (LN-20.2). */
    fun resetLauncher() {
        // Власний scope: екран, що викликав скидання, одразу закривається.
        resetScope.launch { LauncherReset.reset(appContext.settingsDataStore) }
    }
    private val resetScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val idleSettings = IdleSettingsStore(appContext.settingsDataStore)
    val customStations = com.tvshot.launcher.feature.radio.CustomStationsStore(appContext.settingsDataStore)
    val radioLists = com.tvshot.launcher.feature.radio.RadioListsStore(appContext.settingsDataStore)
    /** «Зараз в ефірі» з o.tavr.media (LN-27.3): HTTPS через власний TLS, короткі таймаути. */
    val tavrMedia by lazy {
        com.tvshot.launcher.feature.radio.TavrMediaApi(UrlConnectionFetcher(TlsConfig.socketFactory(appContext), 5_000))
    }
    val backupRepository = BackupRepository(appContext, appContext.settingsDataStore, BuildConfig.VERSION_NAME)
    val storagePermissionPrefs = StoragePermissionPrefs(appContext.settingsDataStore)
    val storageMonitor = StorageMonitor(appContext)
    val ftpStore = FtpSettingsStore(appContext.settingsDataStore)
    val ftpRuntime = FtpRuntime()
    val ftpRoots = FtpRoots(storageMonitor)
    val ftpController = FtpController(appContext)
    val mediaBrowser = MediaBrowser()
    val idleCollections = com.tvshot.launcher.feature.idle.IdleCollections(appContext)
    val screensaver = com.tvshot.launcher.core.system.ScreensaverControl(appContext)
    /** Том, який відкрити в Медіа при наступному вході (з тоста флешки); читається один раз. */
    @Volatile var pendingMediaSource: String? = null
    val playbackPositions = PlaybackPositionStore(appContext.settingsDataStore)
    /** Аудіосесія, що переживає екран плеєра (MediaSession у [com.tvshot.launcher.feature.player.MusicService]). */
    val audio = AudioPlayback(appContext, mediaBrowser)

    /** Сон і перезавантаження (LN-14.3), спільні для діалогу й таймера сну. */
    val powerControl = com.tvshot.launcher.core.system.PowerControl(appContext)

    /** CEC-клієнт і стан PS3 (LN-26); працює лише в збірці system з дозволами READ_LOGS і SYSTEM_CONTROL. */
    val ps3Monitor = com.tvshot.launcher.core.system.cec.Ps3Monitor(com.tvshot.launcher.core.system.cec.CecClient.create(appContext))

    /**
     * Таймер сну (LN-14.7). Коли спрацьовує: пауза музики/радіо й сон через [powerControl]; без
     * дозволу `DEVICE_POWER` лише пауза й заставка (запуск `MainActivity` з [SleepTimerLogic.ExtraShowIdle]).
     */
    val sleepTimer = SleepTimer.create(appContext) {
        audio.player?.playWhenReady = false
        if (!powerControl.sleep()) {
            runCatching {
                appContext.startActivity(
                    Intent(appContext, com.tvshot.launcher.MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        .putExtra(SleepTimerLogic.ExtraShowIdle, true),
                )
            }
        }
    }

    val pinStore = PinStore(appContext.settingsDataStore, PinThrottle(now = SystemClock::elapsedRealtime))

    val parentalStore = ParentalStore(appContext.settingsDataStore)

    /** Після PIN заблоковані застосунки відкриваються без запиту 5 хв (LN-15.1). */
    val unlockGrace = UnlockGrace(durationMs = 5 * 60_000L, now = SystemClock::elapsedRealtime)

    /** «Розширений» повертається в «Простий» після 10 хв без кнопок (LN-3.4). */
    val advancedTimeout = AdvancedModeTimeout(timeoutMs = 10 * 60_000L, now = SystemClock::elapsedRealtime)

    // TLS-фабрика (парсинг PEM) створюється лише при першому запиті до мережі.
    val weatherRepository by lazy {
        WeatherRepository(
            fetcher = UrlConnectionFetcher(TlsConfig.socketFactory(appContext)),
            storage = DataStoreWeatherStorage(appContext.settingsDataStore),
        )
    }
    // Повітряні тривоги для острівця (LN-25.2, по районах LN-25.10/11): alerts.in.ua через
    // ubilling.net.ua (`?source=aiu&raw`), ланцюг
    // Let's Encrypt -> ISRG Root X1 (TlsConfig). Дерево регіонів — asset, читається на IO.
    val alertsStore = com.tvshot.launcher.core.data.alerts.AlertsStore(appContext.settingsDataStore)
    val alertsRepository by lazy {
        com.tvshot.launcher.core.data.alerts.AlertsRepository(
            fetcher = UrlConnectionFetcher(TlsConfig.socketFactory(appContext), timeoutMs = 8_000),
            regionsText = ::readAlertRegions,
            clock = SystemClock::elapsedRealtime,
        )
    }

    /** Блокуюче читання дерева регіонів тривог (asset ~13 КБ); лише з `Dispatchers.IO`. */
    fun readAlertRegions(): String =
        appContext.assets.open(com.tvshot.launcher.core.data.alerts.AlertRegionTree.ASSET)
            .bufferedReader(Charsets.UTF_8).use { it.readText() }
    val networkMonitor = NetworkMonitor(appContext)
    val usbMonitor = UsbMonitor(appContext)
    val clockMonitor = ClockMonitor(appContext)
    // Холодний потік: опитує /proc, лише поки його збирають (рядок стану на STARTED).
    val systemMonitor = SystemMonitor()
    val inputActivity = InputActivity()
    // Зарядна станція EcoFlow (LN-25.3): акаунт у DataStore, пароль і сесія — зашифровані Keystore.
    val ecoflowStore = com.tvshot.launcher.core.data.ecoflow.EcoFlowStore(appContext.settingsDataStore)
    val ecoflowRepository by lazy {
        com.tvshot.launcher.core.data.ecoflow.EcoFlowRepository(
            ecoflowStore,
            com.tvshot.launcher.core.data.ecoflow.EcoFlowSecrets(appContext),
        )
    }
    /** Пам'ять розгортань острівця (LN-25.1): переживає вихід з головного екрана. */
    val islandMemory = com.tvshot.launcher.feature.island.IslandMemory()
}
