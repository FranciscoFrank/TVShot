package com.tvshot.launcher.core.system

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import java.util.Locale
import java.util.TimeZone

/**
 * Дата, час і мова системи (LN-23.8). Усі записи потребують привілейованих дозволів, які дає
 * лише платформний підпис (збірка `system`): `WRITE_SECURE_SETTINGS` (час з мережі),
 * `SET_TIME_ZONE`, `SET_TIME`, `CHANGE_CONFIGURATION` (мова). Без дозволу відповідні `can*`
 * повертають `false`, а сторінка веде в TvSettings.
 */
class DateLangControl(context: Context) {
    private val app = context.applicationContext
    private val alarms = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun granted(permission: String) =
        app.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    val canSetAutoTime: Boolean get() = granted(WRITE_SECURE_SETTINGS)
    val canSetTimeZone: Boolean get() = granted(SET_TIME_ZONE)
    val canSetTime: Boolean get() = granted(SET_TIME)
    val canSetLocale: Boolean get() = granted(CHANGE_CONFIGURATION)

    val autoTime: Boolean
        get() = Settings.Global.getInt(app.contentResolver, Settings.Global.AUTO_TIME, 0) == 1

    fun setAutoTime(on: Boolean): Boolean =
        canSetAutoTime && runCatching { Settings.Global.putInt(app.contentResolver, Settings.Global.AUTO_TIME, if (on) 1 else 0) }
            .getOrDefault(false)

    val timeZoneId: String get() = TimeZone.getDefault().id

    fun setTimeZone(id: String): Boolean =
        canSetTimeZone && runCatching { alarms.setTimeZone(id); true }.getOrDefault(false)

    fun setTime(epochMillis: Long): Boolean =
        canSetTime && runCatching { alarms.setTime(epochMillis); true }.getOrDefault(false)

    /**
     * Мова системи, як це робить екран «Мова» в TvSettings: `LocalePicker.updateLocale` (прихований
     * внутрішній клас: оновлює конфігурацію й зберігає `persist.sys.locale`). Рефлексія: API 23
     * не обмежує приховані класи.
     */
    @SuppressLint("PrivateApi")
    fun setLocale(locale: Locale): Boolean = canSetLocale && runCatching {
        Class.forName("com.android.internal.app.LocalePicker")
            .getMethod("updateLocale", Locale::class.java)
            .invoke(null, locale)
        true
    }.getOrDefault(false)

    companion object {
        const val WRITE_SECURE_SETTINGS = "android.permission.WRITE_SECURE_SETTINGS"
        const val SET_TIME_ZONE = "android.permission.SET_TIME_ZONE"
        const val SET_TIME = "android.permission.SET_TIME"
        const val CHANGE_CONFIGURATION = "android.permission.CHANGE_CONFIGURATION"
    }
}
