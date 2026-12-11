package com.tvshot.launcher.core.system.autostart

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.SystemClock
import android.util.Log
import com.tvshot.launcher.core.data.autostart.AutostartLogic
import com.tvshot.launcher.core.data.autostart.AutostartPlan
import com.tvshot.launcher.core.data.autostart.AutostartStore
import com.tvshot.launcher.core.data.lock.ParentalStore
import com.tvshot.launcher.core.data.settingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "TvShotAutostart"

/** Запускний Intent застосунку (звичайний, інакше leanback) або `null`, якщо запускати нічого. */
private fun PackageManager.launchIntentFor(packageName: String): Intent? =
    (getLaunchIntentForPackage(packageName) ?: getLeanbackLaunchIntentForPackage(packageName))
        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

/**
 * `BOOT_COMPLETED` (LN-13.1): читає налаштування з DataStore через `goAsync()` (без повного
 * [com.tvshot.launcher.core.data.AppGraph]) і або одразу запускає вибраний застосунок, або
 * ставить `AlarmManager` на [AutostartLaunchReceiver]. Чекати затримку в самому ресивері не можна:
 * ліміт `onReceive` ~10 с.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                val config = withTimeoutOrNull(READ_TIMEOUT_MS) { AutostartStore(app.settingsDataStore).read() }
                    ?: return@launch
                // Без відповіді від DataStore вважаємо, що застосунок може бути під PIN, і не запускаємо.
                val parental = withTimeoutOrNull(READ_TIMEOUT_MS) { ParentalStore(app.settingsDataStore).config.first() }
                    ?: return@launch
                val pm = app.packageManager
                val plan = AutostartLogic.plan(
                    config = config,
                    ownPackage = app.packageName,
                    isInstalled = { pm.launchIntentFor(it) != null },
                    isLocked = parental::isLocked,
                )
                when (plan) {
                    AutostartPlan.Skip -> Unit
                    is AutostartPlan.LaunchNow -> launchApp(app, plan.packageName)
                    is AutostartPlan.LaunchAfter -> schedule(app, plan.packageName, plan.delayMillis)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Автозапуск не вдався", e)
            } finally {
                pending.finish()
            }
        }
    }

    private fun schedule(context: Context, packageName: String, delayMillis: Long) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AutostartLaunchReceiver::class.java).putExtra(EXTRA_PACKAGE, packageName)
        val pi = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT)
        alarm.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + delayMillis, pi)
    }

    private companion object {
        const val READ_TIMEOUT_MS = 5_000L
    }
}

/** Внутрішній (не експортований) ресивер будильника: запускає застосунок після затримки. */
class AutostartLaunchReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pkg = intent.getStringExtra(EXTRA_PACKAGE) ?: return
        launchApp(context.applicationContext, pkg)
    }
}

internal const val EXTRA_PACKAGE = "package"

private fun launchApp(context: Context, packageName: String) {
    val intent = context.packageManager.launchIntentFor(packageName) ?: return
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        Log.w(TAG, "Не вдалося запустити $packageName", e)
    }
}
