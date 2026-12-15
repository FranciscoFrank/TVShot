package com.tvshot.launcher.feature.settings

import com.tvshot.launcher.core.data.settings.LauncherSettingsState
import com.tvshot.launcher.core.data.settings.ThemePreference
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.AnimationMode
import org.junit.Assert.assertEquals
import org.junit.Test

class AppearanceMappingTest {
    @Test
    fun themeChoiceRoundTrips() {
        for (c in ThemeChoice.entries) assertEquals(c, c.toPreference().toChoice())
        for (p in ThemePreference.entries) assertEquals(p, p.toChoice().toPreference())
    }

    @Test
    fun savedSettingsOverrideAppearanceState() {
        val saved = LauncherSettingsState(
            theme = ThemePreference.Auto,
            accent = Accent.entries.last(),
            animationMode = AnimationMode.Off,
            backgroundPattern = false,
        )
        val s = fakeSettingsState().withSettings(saved)
        assertEquals(ThemeChoice.Auto, s.theme)
        assertEquals(Accent.entries.last(), s.accent)
        assertEquals(AnimationMode.Off, s.animation)
        assertEquals(false, s.patterns)
        assertEquals(true, s.seasonal)
        assertEquals(TileSize.Regular, s.tileSize)
    }
}
