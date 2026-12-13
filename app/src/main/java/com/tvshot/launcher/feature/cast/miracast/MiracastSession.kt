package com.tvshot.launcher.feature.cast.miracast

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.util.Log

/**
 * Спільний стан процесу `:miracast` між екраном, приймачем і службою запитів (LN-11.8).
 * Усе в одному процесі, тож досить статичних полів.
 */
internal object MiracastSession {
    /** Пристрій зі статусом INVITED: хто зараз проситься (MAC — для довірених). */
    @Volatile
    var invited: TrustedDevice? = null

    /** Тема екрана Miracast: нею ж малюємо запит поверх системного діалогу. */
    @Volatile
    var theme: MiracastSupport.Theme? = null
}

/**
 * Служба [MiracastRequestService] увімкнена лише поки працює наш приймач: вона натискає кнопки
 * системного діалогу «Запрошення на з'єднання», над яким показує наш запит. Запис у
 * `Settings.Secure` — дозвіл `WRITE_SECURE_SETTINGS` (збірка `system`). Що було до нас, повертаємо;
 * позначка «повернути» у файлі переживе й аварійне завершення процесу (як [CertMode]).
 */
internal object MiracastAccess {
    private const val PREFS = "miracast_access"
    private const val ADDED = "added"
    private const val WAS_ENABLED = "was_enabled"

    private fun component(context: Context) =
        ComponentName(context, MiracastRequestService::class.java).flattenToString()

    fun enable(context: Context) {
        val cr = context.contentResolver
        val me = component(context)
        runCatching {
            val list = Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            val enabled = Settings.Secure.getInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 0) == 1
            if (list.orEmpty().split(':').contains(me) && enabled) return
            prefs(context).edit().putBoolean(ADDED, true).putBoolean(WAS_ENABLED, enabled).apply()
            Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, MiracastRequestLogic.withService(list, me))
            Settings.Secure.putInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
        }.onFailure { Log.w(TAG, "accessibility on", it) }
    }

    fun restore(context: Context) {
        val p = prefs(context)
        if (!p.getBoolean(ADDED, false)) return
        val cr = context.contentResolver
        runCatching {
            val rest = MiracastRequestLogic.withoutService(
                Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES),
                component(context),
            )
            Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, rest)
            if (!p.getBoolean(WAS_ENABLED, false) && rest.isEmpty()) {
                Settings.Secure.putInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 0)
            }
            p.edit().clear().apply()
        }.onFailure { Log.w(TAG, "accessibility restore", it) }
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private const val TAG = "TvShotWfd"
}
