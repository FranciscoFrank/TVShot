package com.tvshot.launcher.core.system.storage

import org.junit.Assert.assertEquals
import org.junit.Test

class StoragePermissionTest {
    @Test fun grantedWins() =
        assertEquals(StoragePermissionState.Granted, decideStoragePermission(true, askedBefore = true, shouldShowRationale = false))

    @Test fun neverAskedIsNotAsked() =
        assertEquals(StoragePermissionState.NotAsked, decideStoragePermission(false, false, false))

    @Test fun deniedOnceCanAskAgain() =
        assertEquals(StoragePermissionState.DeniedCanAsk, decideStoragePermission(false, true, true))

    @Test fun deniedWithoutRationaleIsPermanent() =
        assertEquals(StoragePermissionState.DeniedPermanently, decideStoragePermission(false, true, false))

    @Test fun actions() {
        assertEquals(StoragePermissionAction.Request, StoragePermissionState.NotAsked.action())
        assertEquals(StoragePermissionAction.Request, StoragePermissionState.DeniedCanAsk.action())
        assertEquals(StoragePermissionAction.OpenSettings, StoragePermissionState.DeniedPermanently.action())
        assertEquals(StoragePermissionAction.None, StoragePermissionState.Granted.action())
    }
}
