package com.tvshot.launcher.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.tvshot.launcher.core.data.apps.HiddenAppsStore
import com.tvshot.launcher.core.data.autostart.AutostartStore
import com.tvshot.launcher.core.data.pins.PinnedStore
import com.tvshot.launcher.core.data.weather.DataStoreWeatherStorage

/**
 * «Скинути налаштування лаунчера» (LN-20.2): повертає типові налаштування, закріплені, приховані,
 * місто погоди й автозапуск. PIN, позиції перегляду й решта лишаються. Позначку майстра теж
 * знімають, щоб він показався знову.
 */
object LauncherReset {
    private val keys: List<Preferences.Key<*>> = listOf(
        LauncherSettingsCodec.ThemeKey,
        LauncherSettingsCodec.AccentKey,
        LauncherSettingsCodec.AnimationKey,
        LauncherSettingsCodec.PatternKey,
        LauncherSettingsCodec.UiModeKey,
        PinnedStore.Key,
        HiddenAppsStore.Key,
        DataStoreWeatherStorage.K.name,
        DataStoreWeatherStorage.K.region,
        DataStoreWeatherStorage.K.lat,
        DataStoreWeatherStorage.K.lon,
        DataStoreWeatherStorage.K.rLat,
        DataStoreWeatherStorage.K.rLon,
        DataStoreWeatherStorage.K.temp,
        DataStoreWeatherStorage.K.code,
        DataStoreWeatherStorage.K.day,
        DataStoreWeatherStorage.K.at,
        DataStoreWeatherStorage.K.enabled,
        DataStoreWeatherStorage.K.fahrenheit,
        AutostartStore.PackageKey,
        AutostartStore.DelayKey,
        OnboardingStore.Key,
    )

    suspend fun reset(dataStore: DataStore<Preferences>) {
        dataStore.edit { prefs -> keys.forEach { prefs.remove(it) } }
    }
}
