package com.tvshot.launcher.core.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tvshot.launcher.core.data.autostart.AutostartDelay
import com.tvshot.launcher.core.data.autostart.AutostartStore
import com.tvshot.launcher.core.design.Accent
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingAndResetTest {
    private fun withStore(block: suspend (androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>) -> Unit) {
        val file = File.createTempFile("prefs", ".preferences_pb").also { it.delete(); it.deleteOnExit() }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            runBlocking { block(PreferenceDataStoreFactory.create(scope = scope) { file }) }
        } finally {
            scope.cancel()
        }
    }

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
        assertFalse(onboarding.isDone())
        assertEquals("keep", ds.data.first()[pin])
    }
}
