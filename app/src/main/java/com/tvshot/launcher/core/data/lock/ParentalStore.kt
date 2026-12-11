package com.tvshot.launcher.core.data.lock

import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tvshot.launcher.core.data.apps.HiddenCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Налаштування батьківського контролю (LN-15). Розклад один на всі заблоковані застосунки:
 * дні (бітова маска Пн = біт 0) і діапазон у хвилинах від початку доби.
 */
@Immutable
data class ParentalConfig(
    val enabled: Boolean = false,
    val locked: Set<String> = emptySet(),
    val scheduleEnabled: Boolean = false,
    val dayMask: Int = DEFAULT_DAY_MASK,
    val startMinutes: Int = DEFAULT_START,
    val endMinutes: Int = DEFAULT_END,
) {
    fun isLocked(packageName: String): Boolean = enabled && packageName in locked

    companion object {
        /** Пн–Пт. */
        const val DEFAULT_DAY_MASK = 0b0011111
        const val DEFAULT_START = 16 * 60
        const val DEFAULT_END = 20 * 60
    }
}

/** Батьківський контроль у DataStore: лише імена пакетів і числа розкладу. */
class ParentalStore(private val dataStore: DataStore<Preferences>) {
    val config: Flow<ParentalConfig> = dataStore.data.map { p ->
        ParentalConfig(
            enabled = p[EnabledKey] ?: false,
            locked = HiddenCodec.decode(p[LockedKey].orEmpty()),
            scheduleEnabled = p[ScheduleOnKey] ?: false,
            dayMask = p[DaysKey] ?: ParentalConfig.DEFAULT_DAY_MASK,
            startMinutes = p[StartKey] ?: ParentalConfig.DEFAULT_START,
            endMinutes = p[EndKey] ?: ParentalConfig.DEFAULT_END,
        )
    }

    suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { it[EnabledKey] = enabled }
    }

    suspend fun setLocked(packageName: String, locked: Boolean) {
        dataStore.edit { p ->
            val set = HiddenCodec.decode(p[LockedKey].orEmpty())
            p[LockedKey] = HiddenCodec.encode(if (locked) set + packageName else set - packageName)
        }
    }

    suspend fun setScheduleEnabled(enabled: Boolean) {
        dataStore.edit { it[ScheduleOnKey] = enabled }
    }

    suspend fun setSchedule(dayMask: Int, startMinutes: Int, endMinutes: Int) {
        dataStore.edit {
            it[DaysKey] = dayMask
            it[StartKey] = startMinutes
            it[EndKey] = endMinutes
        }
    }

    private companion object {
        val EnabledKey = booleanPreferencesKey("parental_enabled")
        val LockedKey = stringPreferencesKey("parental_locked")
        val ScheduleOnKey = booleanPreferencesKey("parental_schedule_on")
        val DaysKey = intPreferencesKey("parental_days")
        val StartKey = intPreferencesKey("parental_start")
        val EndKey = intPreferencesKey("parental_end")
    }
}
