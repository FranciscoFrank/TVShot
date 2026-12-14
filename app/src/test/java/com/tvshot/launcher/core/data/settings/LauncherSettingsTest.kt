package com.tvshot.launcher.core.data.settings

import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.AnimationMode
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.system.ClockContent
import com.tvshot.launcher.core.system.ClockOptions
import com.tvshot.launcher.core.system.DateFormatChoice
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherSettingsTest {
    @Test
    fun emptyPrefsGiveDefaults() {
        val s = LauncherSettingsCodec.decode(mutablePreferencesOf())
        assertEquals(LauncherSettingsState(), s)
        assertEquals(UiMode.Simple, s.uiMode)
        assertEquals(AnimationMode.Light, s.animationMode)
        assertEquals(true, s.backgroundPattern)
        assertEquals(true, s.seasonalDecor)
    }

    @Test
    fun roundTrip() {
        val state = LauncherSettingsState(
            theme = ThemePreference.Dark,
            accent = Accent.Khaki,
            animationMode = AnimationMode.Off,
            backgroundPattern = false,
            seasonalDecor = false,
            uiMode = UiMode.Advanced,
            tileSize = TileSizePreference.Compact,
            statusBar = false,
            clockContent = ClockContent.DateOnly,
            clockHour24 = false,
            clockSeconds = true,
            dateFormat = DateFormatChoice.Numeric,
        )
        val prefs = mutablePreferencesOf()
        LauncherSettingsCodec.encode(state, prefs)
        assertEquals(state, LauncherSettingsCodec.decode(prefs))
    }

    @Test
    fun unknownValuesFallBackToDefaults() {
        val prefs = mutablePreferencesOf(
            LauncherSettingsCodec.ThemeKey to "Neon",
            LauncherSettingsCodec.AccentKey to "",
            LauncherSettingsCodec.AnimationKey to "full", // регістр має значення
            LauncherSettingsCodec.UiModeKey to "Root",
        )
        assertEquals(LauncherSettingsState(), LauncherSettingsCodec.decode(prefs))
    }

    @Test
    fun autoThemeBoundaries() {
        assertEquals(ThemeMode.Dark, autoThemeFor(LocalTime.of(20, 0)))
        assertEquals(ThemeMode.Light, autoThemeFor(LocalTime.of(19, 59)))
        assertEquals(ThemeMode.Dark, autoThemeFor(LocalTime.of(6, 59)))
        assertEquals(ThemeMode.Light, autoThemeFor(LocalTime.of(7, 0)))
        assertEquals(ThemeMode.Dark, autoThemeFor(LocalTime.MIDNIGHT))
        assertEquals(ThemeMode.Light, autoThemeFor(LocalTime.NOON))
    }

    @Test
    fun resolveRespectsManualChoice() {
        assertEquals(ThemeMode.Light, ThemePreference.Light.resolve(LocalTime.MIDNIGHT))
        assertEquals(ThemeMode.Dark, ThemePreference.Dark.resolve(LocalTime.NOON))
        assertEquals(ThemeMode.Dark, ThemePreference.Auto.resolve(LocalTime.of(23, 0)))
    }

    @Test
    fun unusedKeyDoesNotAffectDecode() {
        val prefs = mutablePreferencesOf(stringPreferencesKey("pinned") to "x")
        assertEquals(LauncherSettingsState(), LauncherSettingsCodec.decode(prefs))
    }

    @Test
    fun clockOptionsFollowSettings() {
        val s = LauncherSettingsState(
            clockContent = ClockContent.TimeOnly, clockHour24 = false,
            clockSeconds = true, dateFormat = DateFormatChoice.Short,
        )
        assertEquals(ClockOptions(ClockContent.TimeOnly, false, true, DateFormatChoice.Short), s.clockOptions)
        assertEquals(ClockOptions(), LauncherSettingsState().clockOptions)
    }

    @Test
    fun everySettingKeyIsResettable() {
        val prefs = mutablePreferencesOf()
        LauncherSettingsCodec.encode(LauncherSettingsState(), prefs)
        assertEquals(prefs.asMap().keys, LauncherSettingsCodec.allKeys.toSet())
    }
}
