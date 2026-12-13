package com.tvshot.launcher.core.data.backup

import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tvshot.launcher.core.data.apps.HiddenAppsStore
import com.tvshot.launcher.core.data.pins.PinnedStore
import com.tvshot.launcher.core.data.settings.LauncherSettingsCodec
import com.tvshot.launcher.core.data.settings.LauncherSettingsState
import com.tvshot.launcher.core.data.settings.ThemePreference
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.core.design.Accent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class BackupMergeTest {
    private val pinHash = stringPreferencesKey("pin_hash")
    private val pinSalt = stringPreferencesKey("pin_salt")
    private val pinIter = intPreferencesKey("pin_iterations")

    private fun current() = mutablePreferencesOf().also {
        LauncherSettingsCodec.encode(LauncherSettingsState(theme = ThemePreference.Light, uiMode = UiMode.Advanced), it)
        it[PinnedStore.Key] = "a.app,builtin:cast"
        it[HiddenAppsStore.Key] = "x.hidden"
        it[pinHash] = "SECRETHASH"
        it[pinSalt] = "SECRETSALT"
        it[pinIter] = 1000
    }

    @Test
    fun export_neverContainsPin() {
        val doc = BackupMerge.fromPreferences(current(), "0.1.0", "2026-12-05T10:00:00")
        val text = BackupCodec.encode(doc)
        assertFalse(text.contains("SECRETHASH"))
        assertFalse(text.contains("SECRETSALT"))
        assertEquals(listOf("a.app", "builtin:cast"), doc.pinned)
        assertEquals(listOf("x.hidden"), doc.hiddenApps)
        assertEquals("Light", doc.appearance?.theme)
    }

    @Test
    fun export_unsetPinsStayNull() {
        assertNull(BackupMerge.fromPreferences(mutablePreferencesOf(), "v", "t").pinned)
    }

    @Test
    fun apply_overwritesPresentAndKeepsMissing() {
        val prefs = current()
        val doc = BackupDocument(
            schemaVersion = 1,
            appearance = AppearanceSection(theme = "Dark", accent = "Nonsense"),
            pinned = listOf("b.app", "builtin:media", "builtin:bogus"),
        )
        BackupMerge.apply(prefs, doc)
        val s = LauncherSettingsCodec.decode(prefs)
        assertEquals(ThemePreference.Dark, s.theme)
        assertEquals(Accent.Olive, s.accent) // невідоме значення: лишилось
        assertEquals("b.app,builtin:media", prefs[PinnedStore.Key])
        assertEquals("x.hidden", prefs[HiddenAppsStore.Key]) // розділу немає: лишилось
    }

    @Test
    fun apply_neverEnablesAdvancedMode() {
        val prefs = mutablePreferencesOf()
        BackupMerge.apply(prefs, BackupDocument(1, appearance = AppearanceSection(uiMode = "Advanced")))
        assertEquals(UiMode.Simple, LauncherSettingsCodec.decode(prefs).uiMode)
        // «Простий» з файлу застосовується.
        val adv = current()
        BackupMerge.apply(adv, BackupDocument(1, appearance = AppearanceSection(uiMode = "Simple")))
        assertEquals(UiMode.Simple, LauncherSettingsCodec.decode(adv).uiMode)
    }

    @Test
    fun apply_doesNotTouchPin() {
        val prefs = current()
        BackupMerge.apply(prefs, BackupMerge.fromPreferences(mutablePreferencesOf(), "v", "t"))
        assertEquals("SECRETHASH", prefs[pinHash])
        assertEquals("SECRETSALT", prefs[pinSalt])
    }

    @Test
    fun apply_weather() {
        val prefs = mutablePreferencesOf()
        val doc = BackupDocument(
            1,
            weather = WeatherSection(CitySection("Львів", "Львівська", 49.84, 24.03), enabled = false, fahrenheit = null),
        )
        BackupMerge.apply(prefs, doc)
        val back = BackupMerge.fromPreferences(prefs, "v", "t").weather
        assertEquals("Львів", back?.city?.name)
        assertEquals(24.03, back?.city?.longitude)
        assertEquals(false, back?.enabled)
        assertEquals(false, back?.fahrenheit) // типове: лишилось
    }

    @Test
    fun alerts_roundTripRegionAndCalmDot() {
        val prefs = mutablePreferencesOf()
        BackupMerge.apply(prefs, BackupDocument(1, alerts = AlertsSection(true, "12", "345", calmDot = false)))
        val back = BackupMerge.fromPreferences(prefs, "v", "t").alerts
        assertEquals(AlertsSection(true, "12", "345", false), back)
    }

    @Test
    fun alerts_disabledClearsRegionAndLegacyName() {
        val prefs = mutablePreferencesOf().also {
            it[com.tvshot.launcher.core.data.alerts.AlertsStore.StateKey] = "12"
            it[com.tvshot.launcher.core.data.alerts.AlertsStore.LegacyRegionKey] = "Волинська область"
        }
        BackupMerge.apply(prefs, BackupDocument(1, alerts = AlertsSection(enabled = false)))
        val back = BackupMerge.fromPreferences(prefs, "v", "t").alerts
        assertEquals(false, back?.enabled)
        assertEquals(null, back?.stateId)
        assertEquals(true, back?.calmDot) // типове: лишилось
    }

    @Test
    fun alerts_missingSectionKeepsCurrent() {
        val prefs = mutablePreferencesOf().also { it[com.tvshot.launcher.core.data.alerts.AlertsStore.StateKey] = "7" }
        BackupMerge.apply(prefs, BackupDocument(1))
        assertEquals("7", BackupMerge.fromPreferences(prefs, "v", "t").alerts?.stateId)
    }

    @Test
    fun sanitize_dropsMissingAppsButKeepsBuiltins() {
        val doc = BackupDocument(1, pinned = listOf("have", "gone", "builtin:cast", "builtin:zzz"), hiddenApps = listOf("b", "a", "a"))
        val out = BackupMerge.sanitize(doc, installed = setOf("have"))
        assertEquals(listOf("have", "builtin:cast"), out.pinned)
        assertEquals(listOf("a", "b"), out.hiddenApps)
        assertEquals(listOf("have", "gone", "builtin:cast"), BackupMerge.sanitize(doc, null).pinned)
    }

}
