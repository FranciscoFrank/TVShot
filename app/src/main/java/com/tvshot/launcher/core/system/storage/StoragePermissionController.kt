package com.tvshot.launcher.core.system.storage

import android.app.Activity
import com.tvshot.launcher.core.data.media.StoragePermissionPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Стан дозволу `READ_EXTERNAL_STORAGE` для UI. [refresh] викликати в `onResume` і
 * `onRequestPermissionsResult`; [request] запам'ятовує, що користувача вже питали.
 */
class StoragePermissionController(
    private val activity: Activity,
    private val prefs: StoragePermissionPrefs,
    private val scope: CoroutineScope,
    private val openAppSettings: () -> Unit,
) {
    private val _state = MutableStateFlow(
        if (StoragePermission.isGranted(activity)) StoragePermissionState.Granted else StoragePermissionState.NotAsked,
    )
    val state: StateFlow<StoragePermissionState> = _state

    fun refresh() {
        scope.launch { _state.value = StoragePermission.state(activity, prefs.askedBefore.first()) }
    }

    fun perform(action: StoragePermissionAction) {
        when (action) {
            StoragePermissionAction.Request -> scope.launch {
                prefs.markAsked()
                StoragePermission.request(activity)
            }
            StoragePermissionAction.OpenSettings -> openAppSettings()
            StoragePermissionAction.None -> Unit
        }
    }
}
