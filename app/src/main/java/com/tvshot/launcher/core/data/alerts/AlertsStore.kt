package com.tvshot.launcher.core.data.alerts

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Налаштування тривог: область і район (id alerts.in.ua) (`null` = вимкнено) і крапка «спокій» на
 * острівці. Назва області зі старого LN-25.2 ([LegacyRegionKey]) читається як вибір цієї області,
 * доки користувач не вибере щось нове (тоді старий ключ стирається).
 */
class AlertsStore(private val dataStore: DataStore<Preferences>) {
    companion object {
        val StateKey = stringPreferencesKey("alerts_state_id")
        val DistrictKey = stringPreferencesKey("alerts_district_id")
        /** LN-25.2: назва області ubilling.net.ua. Лише читається для перенесення. */
        val LegacyRegionKey = stringPreferencesKey("alerts_region")
        val CalmDotKey = booleanPreferencesKey("alerts_calm_dot")

        /** Вибір із сирих налаштувань, з перенесенням старої назви області. */
        fun selectionOf(prefs: Preferences): AlertSelection? {
            val state = prefs[StateKey]?.takeIf(String::isNotBlank)
            if (state != null) return AlertSelection(state, prefs[DistrictKey]?.takeIf(String::isNotBlank))
            return prefs[LegacyRegionKey]?.takeIf(String::isNotBlank)?.let(AlertRegions::migrateLegacy)
        }
    }

    val selection: Flow<AlertSelection?> = dataStore.data.map(::selectionOf).distinctUntilChanged()

    /** Показувати крапку, коли тривоги немає (типово так). */
    val calmDot: Flow<Boolean> = dataStore.data.map { it[CalmDotKey] ?: true }

    suspend fun setSelection(selection: AlertSelection?) {
        dataStore.edit {
            it.remove(LegacyRegionKey)
            if (selection == null) {
                it.remove(StateKey)
                it.remove(DistrictKey)
            } else {
                it[StateKey] = selection.stateId
                val district = selection.districtId
                if (district == null) it.remove(DistrictKey) else it[DistrictKey] = district
            }
        }
    }

    suspend fun setCalmDot(value: Boolean) {
        dataStore.edit { it[CalmDotKey] = value }
    }
}
