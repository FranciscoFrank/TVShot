package com.tvshot.launcher.feature.cast.miracast

import android.content.Context
import android.provider.Settings
import android.util.Log

/**
 * Режим сертифікації бездротового екрана (`wifi_display_certification_on`, на прошивці ввімкнений).
 * У ньому системний `WifiDisplayController` вважає кожне вхідне з'єднання Wi-Fi Direct своїм,
 * піднімає RTSP-джерело й через 120 с без відповіді сам видаляє групу: трансляція обривається на
 * другій хвилині. Поки працює наш приймач, режим вимкнено; попереднє значення повертаємо після.
 * Позначка «повернути» лежить у файлі, тож переживе й аварійне завершення процесу.
 * Запис у `Settings.Global` — дозвіл `WRITE_SECURE_SETTINGS` (збірка `system`).
 */
internal object CertMode {
    private const val KEY = "wifi_display_certification_on"
    private const val PREFS = "miracast_cert"
    private const val RESTORE = "restore"

    fun disable(context: Context) {
        val cr = context.contentResolver
        if (Settings.Global.getInt(cr, KEY, 0) == 0) return
        runCatching {
            Settings.Global.putInt(cr, KEY, 0)
            prefs(context).edit().putBoolean(RESTORE, true).apply()
        }.onFailure { Log.w(TAG, "certification off", it) }
    }

    fun restore(context: Context) {
        val p = prefs(context)
        if (!p.getBoolean(RESTORE, false)) return
        runCatching {
            Settings.Global.putInt(context.contentResolver, KEY, 1)
            p.edit().remove(RESTORE).apply()
        }.onFailure { Log.w(TAG, "certification restore", it) }
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private const val TAG = "TvShotWfd"
}
