package com.tvshot.launcher.core.system

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager

/**
 * Привілейовані дії над чужими застосунками (LN-23.6). Усі методи прихованого API, тож через
 * рефлексію й `runCatching`; кожну дію дозволяє лише платформний підпис (збірка `system`):
 * `FORCE_STOP_PACKAGES`, `DELETE_CACHE_FILES`, `CLEAR_APP_USER_DATA`. Чи надано дозвіл, дивимось
 * [granted] (`checkSelfPermission`), без нього сторінка веде в системний екран. Методи блокують
 * потік (binder-виклик), викликати з IO. Спостерігач результату не потрібен (`null`): прибирання йде
 * у фоні, а розмір сторінка перечитує сама.
 */
class PackageControl(context: Context) {
    private val app = context.applicationContext
    private val pm: PackageManager get() = app.packageManager
    private val am: ActivityManager get() = app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

    private fun granted(permission: String): Boolean =
        app.checkCallingOrSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    val canForceStop: Boolean get() = granted("android.permission.FORCE_STOP_PACKAGES")
    val canClearCache: Boolean get() = granted("android.permission.DELETE_CACHE_FILES")
    val canClearData: Boolean get() = granted("android.permission.CLEAR_APP_USER_DATA")

    /** Видимі всі процеси (а не лише наш): потрібен `REAL_GET_TASKS`. */
    val canSeeAllProcesses: Boolean get() = granted("android.permission.REAL_GET_TASKS")

    fun forceStop(packageName: String): Boolean {
        if (!canForceStop) return false
        return runCatching {
            ActivityManager::class.java.getMethod("forceStopPackage", String::class.java).invoke(am, packageName)
        }.isSuccess
    }

    fun clearCache(packageName: String): Boolean {
        if (!canClearCache) return false
        return invokeWithNullObserver("deleteApplicationCacheFiles", packageName)
    }

    /** Незворотно: стирає всі дані застосунку (як «Очистити дані» в системі). Викликач питає підтвердження й PIN. */
    fun clearData(packageName: String): Boolean {
        if (!canClearData) return false
        return invokeWithNullObserver("clearApplicationUserData", packageName)
    }

    /** Пакети з працюючими процесами; без `REAL_GET_TASKS` це лише наш процес. */
    fun runningPackages(): Set<String> = runCatching {
        am.runningAppProcesses.orEmpty().flatMap { it.pkgList?.asList().orEmpty() }.toSet()
    }.getOrDefault(emptySet())

    private fun invokeWithNullObserver(name: String, packageName: String): Boolean = runCatching {
        val observer = Class.forName("android.content.pm.IPackageDataObserver")
        PackageManager::class.java.getMethod(name, String::class.java, observer).invoke(pm, packageName, null)
    }.isSuccess
}
