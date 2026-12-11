package com.tvshot.launcher.core.data.autostart

import org.junit.Assert.assertEquals
import org.junit.Test

class AutostartLogicTest {
    private val own = "com.tvshot.launcher"
    private val installed = setOf("org.smarttube", own)

    private fun plan(
        pkg: String?,
        delay: AutostartDelay = AutostartDelay.Short,
        locked: Set<String> = emptySet(),
    ) = AutostartLogic.plan(
        config = AutostartConfig(pkg, delay),
        ownPackage = own,
        isInstalled = { it in installed },
        isLocked = { it in locked },
    )

    @Test
    fun emptyConfigSkips() {
        assertEquals(AutostartPlan.Skip, plan(null))
        assertEquals(AutostartPlan.Skip, plan(" "))
    }

    @Test
    fun ownPackageAndUninstalledSkip() {
        assertEquals(AutostartPlan.Skip, plan(own))
        assertEquals(AutostartPlan.Skip, plan("com.removed.app"))
    }

    @Test
    fun zeroDelayLaunchesNow() {
        assertEquals(AutostartPlan.LaunchNow("org.smarttube"), plan("org.smarttube", AutostartDelay.None))
    }

    @Test
    fun delayIsScheduled() {
        assertEquals(
            AutostartPlan.LaunchAfter("org.smarttube", 10_000L),
            plan("org.smarttube", AutostartDelay.Medium),
        )
    }

    @Test
    fun pinLockedAppIsNotAutostarted() {
        assertEquals(AutostartPlan.Skip, plan("org.smarttube", locked = setOf("org.smarttube")))
    }
}
