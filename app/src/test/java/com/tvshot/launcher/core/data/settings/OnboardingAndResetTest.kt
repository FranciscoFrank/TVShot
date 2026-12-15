package com.tvshot.launcher.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tvshot.launcher.core.data.autostart.AutostartDelay
import com.tvshot.launcher.core.data.autostart.AutostartStore
import com.tvshot.launcher.core.design.Accent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * DataStore у пам'яті. Файловий DataStore для Android переносить тимчасовий файл через
 * `File.renameTo`, а на Windows той не перезаписує наявний файл: друге записування в
 * локальних тестах падало з «Unable to rename». Тут перевіряється логіка ключів, а не диск.
 */
private class InMemoryPreferences : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())
    private val mutex = Mutex()
    override val data: Flow<Preferences> = state

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        mutex.withLock { transform(state.value).also { state.value = it } }
}

class OnboardingAndResetTest {
    private fun withStore(block: suspend (DataStore<Preferences>) -> Unit) =
        runBlocking { block(InMemoryPreferences()) }

    @Test
    fun onboardingIsNotDoneUntilMarked() = withStore { ds ->
        val store = OnboardingStore(ds)
        assertFalse(store.isDone())
        store.markDone()
        assertTrue(store.isDone())
    }

    @Test
    fun resetClearsLauncherDataButKeepsForeignKeys() = withStore { ds ->
        val pin = stringPreferencesKey("pin_hash")
        val settings = LauncherSettings(ds)
        val autostart = AutostartStore(ds)
        val onboarding = OnboardingStore(ds)
        settings.setAccent(Accent.Moss)
        settings.setUiMode(UiMode.Advanced)
        autostart.setPackage("org.example.tv")
        autostart.setDelay(AutostartDelay.Long)
        onboarding.markDone()
        ds.edit { it[pin] = "keep" }

        LauncherReset.reset(ds)

        assertEquals(LauncherSettingsState(), settings.settings.first())
        assertEquals(null, autostart.read().packageName)
        assertTrue(onboarding.isDone())
        assertEquals("keep", ds.data.first()[pin])
    }
}
