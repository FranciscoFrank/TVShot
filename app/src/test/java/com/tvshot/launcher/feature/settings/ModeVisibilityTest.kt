package com.tvshot.launcher.feature.settings

import com.tvshot.launcher.core.data.settings.UiMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModeVisibilityTest {
    @Test
    fun simpleHidesTechnicalParts() {
        assertFalse(ModeVisibility.showStatusBar(UiMode.Simple))
        assertFalse(ModeVisibility.showTechnicalCards(UiMode.Simple))
        assertEquals(
            listOf(
                SettingsSections.APPEARANCE,
                SettingsSections.CLOCK,
                SettingsSections.ISLAND,
                SettingsSections.MEDIA,
                SettingsSections.PARENTAL,
            ),
            ModeVisibility.sections(UiMode.Simple).map { it.id },
        )
    }

    @Test
    fun advancedShowsEverything() {
        assertTrue(ModeVisibility.showStatusBar(UiMode.Advanced))
        assertTrue(ModeVisibility.showTechnicalCards(UiMode.Advanced))
        assertEquals(SettingsSections.launcher, ModeVisibility.sections(UiMode.Advanced))
    }
}
