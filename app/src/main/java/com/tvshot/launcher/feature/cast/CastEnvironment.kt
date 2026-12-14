package com.tvshot.launcher.feature.cast

import android.content.Context
import com.tvshot.launcher.core.data.apps.installedOf
import android.os.Build
import android.provider.Settings
import com.tvshot.launcher.feature.cast.miracast.MiracastSupport

/** Що є на приставці для трансляції. Читає PackageManager і Settings, тож лише не в головному потоці. */
internal object CastEnvironment {
    // Ключі з Settings.Global: DEVICE_NAME з'явився в API 25, ім'я Wi-Fi Direct прихованe.
    private const val DEVICE_NAME = "device_name"
    private const val P2P_NAME = "wifi_p2p_device_name"

    fun read(context: Context): CastUiState {
        // Власний приймач (збірка system, LN-11.7) рахується як Miracast і без стокового застосунку.
        val installed = context.packageManager.installedOf(CastLogic.AIRSCREEN, CastLogic.MIRACAST) +
            if (MiracastSupport.isAvailable(context)) setOf(CastLogic.MIRACAST) else emptySet()
        val cr = context.contentResolver
        val device = Settings.Global.getString(cr, DEVICE_NAME)?.takeIf { it.isNotBlank() } ?: Build.MODEL
        return CastLogic.state(CastLogic.receiver(installed), device, Settings.Global.getString(cr, P2P_NAME))
    }
}
