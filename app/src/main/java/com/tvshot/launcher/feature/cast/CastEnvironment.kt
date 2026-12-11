package com.tvshot.launcher.feature.cast

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

/** Що є на приставці для трансляції. Читає PackageManager і Settings, тож лише не в головному потоці. */
internal object CastEnvironment {
    // Ключі з Settings.Global: DEVICE_NAME з'явився в API 25, ім'я Wi-Fi Direct прихованe.
    private const val DEVICE_NAME = "device_name"
    private const val P2P_NAME = "wifi_p2p_device_name"

    fun read(context: Context): CastUiState {
        val pm = context.packageManager
        val installed = listOf(CastLogic.AIRSCREEN, CastLogic.MIRACAST).filterTo(HashSet()) { pkg ->
            try {
                pm.getApplicationInfo(pkg, 0).enabled
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
        }
        val cr = context.contentResolver
        val device = Settings.Global.getString(cr, DEVICE_NAME)?.takeIf { it.isNotBlank() } ?: Build.MODEL
        return CastLogic.state(CastLogic.receiver(installed), device, Settings.Global.getString(cr, P2P_NAME))
    }
}
