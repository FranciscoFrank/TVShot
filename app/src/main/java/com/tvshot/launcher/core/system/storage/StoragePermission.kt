package com.tvshot.launcher.core.system.storage

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/** Стан дозволу на читання сховища для екрана Медіа. */
enum class StoragePermissionState {
    Granted,
    /** Ще не просили: показати пояснення, потім запит. */
    NotAsked,
    /** Користувач відмовив, але система ще дозволяє запит: пояснити й спитати знову. */
    DeniedCanAsk,
    /** «Більше не питати»: лише через налаштування застосунку. */
    DeniedPermanently,
}

/** Чиста логіка: `shouldShowRationale` = true лише після першої відмови без «більше не питати». */
fun decideStoragePermission(granted: Boolean, askedBefore: Boolean, shouldShowRationale: Boolean): StoragePermissionState =
    when {
        granted -> StoragePermissionState.Granted
        !askedBefore -> StoragePermissionState.NotAsked
        shouldShowRationale -> StoragePermissionState.DeniedCanAsk
        else -> StoragePermissionState.DeniedPermanently
    }

/** Обгортка над API дозволів. [askedBefore] зберігає викликач (наприклад, DataStore). */
object StoragePermission {
    const val PERMISSION = Manifest.permission.READ_EXTERNAL_STORAGE
    const val REQUEST_CODE = 4101

    fun isGranted(activity: Activity): Boolean =
        ContextCompat.checkSelfPermission(activity, PERMISSION) == PackageManager.PERMISSION_GRANTED

    fun state(activity: Activity, askedBefore: Boolean): StoragePermissionState = decideStoragePermission(
        granted = isGranted(activity),
        askedBefore = askedBefore,
        shouldShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(activity, PERMISSION),
    )

    /** Запис потрібен лише для папки «Моєї заставки» (LN-12.17); група та сама, діалог один. */
    const val WRITE = Manifest.permission.WRITE_EXTERNAL_STORAGE

    fun isWriteGranted(activity: Activity): Boolean =
        ContextCompat.checkSelfPermission(activity, WRITE) == PackageManager.PERMISSION_GRANTED

    /** Результат прийде в `onRequestPermissionsResult` з [REQUEST_CODE]. */
    fun request(activity: Activity) {
        ActivityCompat.requestPermissions(activity, arrayOf(PERMISSION, WRITE), REQUEST_CODE)
    }

    /**
     * Читання вже дозволено, а запис ні (застосунок оновився з версії без нього): на Android 6
     * система дає дозвіл з тієї ж групи одразу, без діалогу.
     */
    fun requestWrite(activity: Activity) {
        ActivityCompat.requestPermissions(activity, arrayOf(WRITE), REQUEST_CODE)
    }
}

/** Що робить кнопка пояснення на екрані Медіа. */
enum class StoragePermissionAction { Request, OpenSettings, None }

fun StoragePermissionState.action(): StoragePermissionAction = when (this) {
    StoragePermissionState.Granted -> StoragePermissionAction.None
    StoragePermissionState.NotAsked, StoragePermissionState.DeniedCanAsk -> StoragePermissionAction.Request
    StoragePermissionState.DeniedPermanently -> StoragePermissionAction.OpenSettings
}
