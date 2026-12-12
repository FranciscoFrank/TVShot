package com.tvshot.launcher.core.data.alerts

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Налаштування тривог: область (`null` = вимкнено) і крапка «спокій» на острівці. */
class AlertsStore(private val dataStore: DataStore<Preferences>) {
    companion object {
        val RegionKey = stringPreferencesKey("alerts_region")
        val CalmDotKey = booleanPreferencesKey("alerts_calm_dot")
    }

    val region: Flow<String?> = dataStore.data.map { it[RegionKey]?.takeIf(String::isNotBlank) }

    /** Показувати крапку, коли тривоги немає (типово так). */
    val calmDot: Flow<Boolean> = dataStore.data.map { it[CalmDotKey] ?: true }

    suspend fun setRegion(region: String?) {
        dataStore.edit { if (region == null) it.remove(RegionKey) else it[RegionKey] = region }
    }

    suspend fun setCalmDot(value: Boolean) {
        dataStore.edit { it[CalmDotKey] = value }
    }
}
