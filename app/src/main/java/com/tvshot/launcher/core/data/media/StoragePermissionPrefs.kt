package com.tvshot.launcher.core.data.media

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Чи просили вже дозвіл на читання сховища (потрібно, щоб відрізнити «не питали» від «більше не питати»). */
class StoragePermissionPrefs(private val dataStore: DataStore<Preferences>) {
    private val key = booleanPreferencesKey("storage_permission_asked")

    val askedBefore: Flow<Boolean> = dataStore.data.map { it[key] ?: false }

    suspend fun markAsked() {
        dataStore.edit { it[key] = true }
    }
}
