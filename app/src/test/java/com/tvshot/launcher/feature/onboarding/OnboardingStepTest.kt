package com.tvshot.launcher.feature.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OnboardingStepTest {

    @Test
    fun wizard_hasThreeStepsNumberedFromOne() {
        assertEquals(3, OnboardingStep.COUNT)
        assertEquals(listOf(1, 2, 3), OnboardingStep.values().map { it.number })
    }

    @Test
    fun next_walksForwardAndStopsAtLast() {
        assertEquals(OnboardingStep.City, OnboardingStep.Theme.next())
        assertEquals(OnboardingStep.Home, OnboardingStep.City.next())
        assertNull(OnboardingStep.Home.next())
    }

    @Test
    fun previous_walksBackAndStopsAtFirst() {
        assertEquals(OnboardingStep.City, OnboardingStep.Home.previous())
        assertEquals(OnboardingStep.Theme, OnboardingStep.City.previous())
        assertNull(OnboardingStep.Theme.previous())
    }
}
