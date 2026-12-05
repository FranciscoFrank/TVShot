package com.tvshot.launcher.core.data.pins

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Закріплені елементи «Головного» в DataStore. `null` = ще ніколи не зберігали (перший запуск). */
class PinnedStore(private val dataStore: DataStore<Preferences>) {
    private val key = Key

    val pins: Flow<List<PinRef>?> = dataStore.data.map { prefs -> prefs[key]?.let(PinCodec::decode) }

    suspend fun save(pins: List<PinRef>) {
        dataStore.edit { it[key] = PinCodec.encode(pins) }
    }

    /** Атомарно змінює збережений список (послідовні зміни не губляться). */
    suspend fun update(transform: (List<PinRef>) -> List<PinRef>) {
        dataStore.edit { prefs ->
            val current = prefs[key]?.let(PinCodec::decode).orEmpty()
            prefs[key] = PinCodec.encode(transform(current))
        }
    }

    companion object {
        /** Ключ спільного сховища; потрібен резервній копії (LN-16). */
        val Key = stringPreferencesKey("pinned")
    }
}
