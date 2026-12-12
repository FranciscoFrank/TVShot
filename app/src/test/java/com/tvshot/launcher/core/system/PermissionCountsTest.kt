package com.tvshot.launcher.core.system

import org.junit.Assert.assertEquals
import org.junit.Test

class PermissionCountsTest {
    private fun app(vararg p: Pair<String, Boolean>, visible: Boolean = true) =
        AppPermissions(p.map { it.first }, p.map { it.second }, visible)

    @Test fun countsOnlyGranted() {
        val apps = listOf(
            app("android.permission.READ_EXTERNAL_STORAGE" to true, "android.permission.CAMERA" to false),
            app("android.permission.WRITE_EXTERNAL_STORAGE" to true),
            app("android.permission.CAMERA" to true),
            app("android.permission.RECORD_AUDIO" to false),
        )
        val c = PermissionCounts.count(apps)
        assertEquals(2, c[PermissionGroup.Storage])
        assertEquals(1, c[PermissionGroup.Camera])
        assertEquals(0, c[PermissionGroup.Microphone])
        assertEquals(0, c[PermissionGroup.Location])
    }

    @Test fun appWithBothStoragePermissionsCountsOnce() {
        val a = app("android.permission.READ_EXTERNAL_STORAGE" to true, "android.permission.WRITE_EXTERNAL_STORAGE" to true)
        assertEquals(1, PermissionCounts.count(listOf(a))[PermissionGroup.Storage])
    }

    @Test fun systemAppsSkipped() {
        val a = app("android.permission.ACCESS_FINE_LOCATION" to true, visible = false)
        assertEquals(0, PermissionCounts.count(listOf(a))[PermissionGroup.Location])
    }

    @Test fun missingFlagsMeanNotGranted() {
        val a = AppPermissions(listOf("android.permission.CAMERA"), emptyList(), true)
        assertEquals(0, PermissionCounts.count(listOf(a))[PermissionGroup.Camera])
    }
}
