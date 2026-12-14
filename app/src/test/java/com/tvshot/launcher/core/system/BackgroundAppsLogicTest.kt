package com.tvshot.launcher.core.system

import org.junit.Assert.assertEquals
import org.junit.Test

class BackgroundAppsLogicTest {
    private fun p(pid: Int, pkg: String, importance: Int, pss: Int = 0) = BackgroundProcess(pid, listOf(pkg), importance, pss)

    @Test
    fun keepsOwnCoreAndVisibleProcesses() {
        val list = listOf(
            p(1, "com.tvshot.launcher", 400),
            p(2, "com.android.systemui", 400),
            p(3, "com.netflix.ninja", 100),
            p(4, "com.google.android.gms", 300),
            p(5, "org.chromium.chrome", 400),
        )
        assertEquals(listOf(4, 5), BackgroundAppsLogic.closable(list, "com.tvshot.launcher").map { it.pid })
    }

    @Test
    fun ordersByWeightAndEstimates() {
        val list = listOf(p(1, "a", 400, 10_240), p(2, "b", 400, 51_200), p(3, "a", 400, 1024))
        assertEquals(listOf("b", "a"), BackgroundAppsLogic.packagesByWeight(list))
        assertEquals(61, BackgroundAppsLogic.estimateMb(list))
    }

    @Test
    fun freedNeverNegative() {
        val mb = 1024L * 1024
        assertEquals(40, BackgroundAppsLogic.freedMb(100 * mb, 140 * mb))
        assertEquals(0, BackgroundAppsLogic.freedMb(140 * mb, 100 * mb))
    }
}
