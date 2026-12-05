package com.tvshot.launcher.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Чи вже показували майстер першого запуску (LN-20.1). Відсутній ключ = ще ні. */
class OnboardingStore(private val dataStore: DataStore<Preferences>) {
    val done: Flow<Boolean> = dataStore.data.map { it[Key] ?: false }

    suspend fun isDone(): Boolean = done.first()

    suspend fun markDone() {
        dataStore.edit { it[Key] = true }
    }

    companion object {
        val Key = booleanPreferencesKey("onboarding_done")
    }
}
