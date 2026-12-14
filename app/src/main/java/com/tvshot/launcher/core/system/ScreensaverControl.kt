package com.tvshot.launcher.core.system

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import com.tvshot.launcher.feature.idle.IdleDreamService

/** Через скільки бездіяльності вмикається заставка (`screen_off_timeout`, LN-12.12). */
enum class IdleTimeout(val label: String, val millis: Int) {
    Minutes5("5 хв", 5 * 60_000),
    Minutes10("10 хв", 10 * 60_000),
    Minutes15("15 хв", 15 * 60_000),
    Minutes30("30 хв", 30 * 60_000),
    Hour1("1 год", 60 * 60_000);

    companion object {
        /** Найближчий варіант до системного значення (воно могло бути задане не нами). */
        fun nearest(millis: Int): IdleTimeout = entries.minBy { kotlin.math.abs(it.millis.toLong() - millis) }
    }
}

/**
 * Системний тайм-аут заставки. `WRITE_SETTINGS` на API 23 видається платформним підписом (збірка
 * `system`, LN-14) або вручну через «Зміна системних налаштувань»; без нього лише читаємо.
 * `WRITE_SECURE_SETTINGS` (теж лише з платформним підписом) дає ще й вибрати нашу заставку як
 * системну, щоб замість неї не вмикався чорний годинник `deskclock`. Усе блокує: викликати з IO.
 */
class ScreensaverControl(context: Context) {
    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver

    fun canWrite(): Boolean = Settings.System.canWrite(appContext)

    /** Поточний тайм-аут або `null`, якщо система його не віддала. */
    fun timeout(): IdleTimeout? =
        Settings.System.getInt(resolver, Settings.System.SCREEN_OFF_TIMEOUT, -1)
            .takeIf { it > 0 }
            ?.let(IdleTimeout::nearest)

    /** Записує тайм-аут і, якщо можна, робить нашу заставку системною. `false` = немає дозволу. */
    fun setTimeout(value: IdleTimeout): Boolean {
        if (!canWrite()) return false
        val ok = runCatching {
            Settings.System.putInt(resolver, Settings.System.SCREEN_OFF_TIMEOUT, value.millis)
        }.getOrDefault(false)
        if (ok) selectOurDream()
        return ok
    }

    private fun selectOurDream() {
        val granted = appContext.checkSelfPermission(WRITE_SECURE) == PackageManager.PERMISSION_GRANTED
        if (!granted) return
        val dream = ComponentName(appContext, IdleDreamService::class.java).flattenToString()
        runCatching {
            Settings.Secure.putString(resolver, SCREENSAVER_COMPONENTS, dream)
            Settings.Secure.putInt(resolver, SCREENSAVER_ENABLED, 1)
            Settings.Secure.putInt(resolver, SCREENSAVER_ACTIVATE_ON_SLEEP, 1)
        }
    }

    private companion object {
        const val WRITE_SECURE = "android.permission.WRITE_SECURE_SETTINGS"
        // Ключі приховані (@hide) у Settings.Secure, але стабільні з API 17.
        const val SCREENSAVER_COMPONENTS = "screensaver_components"
        const val SCREENSAVER_ENABLED = "screensaver_enabled"
        const val SCREENSAVER_ACTIVATE_ON_SLEEP = "screensaver_activate_on_sleep"
    }
}
