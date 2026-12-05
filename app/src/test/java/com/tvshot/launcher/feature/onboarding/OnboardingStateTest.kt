package com.tvshot.launcher.feature.onboarding

import com.tvshot.launcher.core.data.settings.ThemePreference
import com.tvshot.launcher.core.design.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OnboardingStateTest {
    @Test fun themeCardsMapToExplicitPreference() {
        assertEquals(ThemePreference.Dark, ThemeMode.Dark.toPreference())
        assertEquals(ThemePreference.Light, ThemeMode.Light.toPreference())
    }

    @Test fun stepsAreThreeAndChained() {
        assertEquals(3, OnboardingStep.COUNT)
        assertNull(OnboardingStep.Theme.previous())
        assertEquals(OnboardingStep.City, OnboardingStep.Theme.next())
        assertNull(OnboardingStep.Home.next())
    }
}
