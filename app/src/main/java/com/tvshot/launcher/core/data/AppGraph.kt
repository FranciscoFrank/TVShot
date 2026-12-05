package com.tvshot.launcher.core.data

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.tvshot.launcher.core.data.apps.AppRepository
import com.tvshot.launcher.core.data.apps.HiddenAppsStore
import com.tvshot.launcher.core.data.image.AppImageLoader
import com.tvshot.launcher.core.data.media.MediaBrowser
import com.tvshot.launcher.core.data.media.StoragePermissionPrefs
import com.tvshot.launcher.core.system.storage.StorageMonitor
import com.tvshot.launcher.core.data.pins.PinnedStore
import com.tvshot.launcher.core.data.settings.LauncherSettings

import com.tvshot.launcher.core.data.weather.DataStoreWeatherStorage
import com.tvshot.launcher.core.data.weather.UrlConnectionFetcher
import com.tvshot.launcher.core.data.weather.WeatherRepository
import com.tvshot.launcher.core.system.net.TlsConfig
import com.tvshot.launcher.core.system.ClockMonitor
import com.tvshot.launcher.core.system.InputActivity
import com.tvshot.launcher.core.system.NetworkMonitor
import com.tvshot.launcher.core.system.SystemMonitor
import com.tvshot.launcher.core.system.UsbMonitor

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

/**
 * Ручний DI: усі довгоживучі сервіси застосунку. Створюється в [com.tvshot.launcher.TvShotApp];
 * монітори нічого не роблять, доки їх не викликали `start()` (на `Lifecycle.STARTED`).
 */
class AppGraph(context: Context) {
    private val appContext = context.applicationContext
    val appRepository = AppRepository(appContext)
    val imageLoader = AppImageLoader(appContext)
    val pinnedStore = PinnedStore(appContext.settingsDataStore)
    val hiddenAppsStore = HiddenAppsStore(appContext.settingsDataStore)
    val launcherSettings = LauncherSettings(appContext.settingsDataStore)
    val storagePermissionPrefs = StoragePermissionPrefs(appContext.settingsDataStore)
    val storageMonitor = StorageMonitor(appContext)
    val mediaBrowser = MediaBrowser()

    // TLS-фабрика (парсинг PEM) створюється лише при першому запиті до мережі.
    val weatherRepository by lazy {
        WeatherRepository(
            fetcher = UrlConnectionFetcher(TlsConfig.socketFactory(appContext)),
            storage = DataStoreWeatherStorage(appContext.settingsDataStore),
        )
    }
    val networkMonitor = NetworkMonitor(appContext)
    val usbMonitor = UsbMonitor(appContext)
    val clockMonitor = ClockMonitor(appContext)
    // Холодний потік: опитує /proc, лише поки його збирають (рядок стану на STARTED).
    val systemMonitor = SystemMonitor()
    val inputActivity = InputActivity()
}
