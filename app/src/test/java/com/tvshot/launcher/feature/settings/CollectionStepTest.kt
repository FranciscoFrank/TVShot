package com.tvshot.launcher.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class CollectionStepTest {
    @Test
    fun stepsForwardAndBack() {
        assertEquals(3, collectionStep(2, 21, forward = true))
        assertEquals(1, collectionStep(2, 21, forward = false))
    }

    @Test
    fun wrapsAroundBothEnds() {
        assertEquals(0, collectionStep(20, 21, forward = true))
        assertEquals(20, collectionStep(0, 21, forward = false))
    }

    @Test
    fun emptyOrSingleStaysPut() {
        assertEquals(0, collectionStep(0, 0, forward = true))
        assertEquals(0, collectionStep(0, 1, forward = false))
    }
}
