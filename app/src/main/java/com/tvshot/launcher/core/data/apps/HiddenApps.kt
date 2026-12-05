package com.tvshot.launcher.core.data.apps

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Серіалізація множини прихованих пакетів: імена через `,` (у назві пакета коми немає), відсортовано. */
object HiddenCodec {
    fun encode(packages: Set<String>): String = packages.sorted().joinToString(",")

    fun decode(raw: String): Set<String> =
        raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
}

/** Застосунки без прихованих (порядок зберігається). */
fun visibleApps(apps: List<AppEntry>, hidden: Set<String>): List<AppEntry> =
    if (hidden.isEmpty()) apps else apps.filter { it.packageName !in hidden }

/** Встановлені застосунки, які приховано (для екрана «Приховані застосунки»). */
fun hiddenApps(apps: List<AppEntry>, hidden: Set<String>): List<AppEntry> =
    if (hidden.isEmpty()) emptyList() else apps.filter { it.packageName in hidden }

/** Приховані застосунки в DataStore: лише імена пакетів. Нічого не видаляється. */
class HiddenAppsStore(private val dataStore: DataStore<Preferences>) {
    private val key = Key

    val hidden: Flow<Set<String>> = dataStore.data.map { HiddenCodec.decode(it[key].orEmpty()) }

    suspend fun hide(packageName: String) = update { it + packageName }

    suspend fun unhide(packageName: String) = update { it - packageName }

    private suspend fun update(transform: (Set<String>) -> Set<String>) {
        dataStore.edit { prefs ->
            prefs[key] = HiddenCodec.encode(transform(HiddenCodec.decode(prefs[key].orEmpty())))
        }
    }

    companion object {
        /** Ключ спільного сховища; потрібен резервній копії (LN-16). */
        val Key = stringPreferencesKey("hidden_apps")
    }
}
