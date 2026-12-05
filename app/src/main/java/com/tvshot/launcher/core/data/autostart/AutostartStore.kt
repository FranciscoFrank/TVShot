package com.tvshot.launcher.core.data.autostart

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Автозапуск застосунку після ввімкнення приставки в DataStore (LN-13). */
class AutostartStore(private val dataStore: DataStore<Preferences>) {
    val config: Flow<AutostartConfig> = dataStore.data.map(::decode).distinctUntilChanged()

    suspend fun read(): AutostartConfig = config.first()

    suspend fun setPackage(packageName: String?) {
        dataStore.edit { prefs ->
            if (packageName == null) prefs.remove(PackageKey) else prefs[PackageKey] = packageName
        }
    }

    suspend fun setDelay(delay: AutostartDelay) {
        dataStore.edit { it[DelayKey] = delay.seconds }
    }

    private fun decode(prefs: Preferences) = AutostartConfig(
        packageName = prefs[PackageKey]?.takeIf { it.isNotBlank() },
        delay = AutostartDelay.fromSeconds(prefs[DelayKey]),
    )

    companion object {
        val PackageKey = stringPreferencesKey("autostart_package")
        val DelayKey = intPreferencesKey("autostart_delay_s")
    }
}
