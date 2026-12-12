package com.tvshot.launcher.core.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager

/** Як змінювати параметр: напряму чи лише показати й перейти в TvSettings. */
enum class ChangeMode { Direct, ViaAndroidSettings }

/**
 * Які привілейовані дозволи надано (LN-23). Їх видає лише платформний підпис, тобто збірка
 * `system`; у звичайних збірках усе `false`. Сторінки завжди показують значення, а змінюють
 * їх напряму лише за [changeMode] == [ChangeMode.Direct]; інакше пункт веде в TvSettings
 * (`AndroidSettingsLinks.resolve` + фолбек). Читання дозволів дешеве, але не для кожної рекомпозиції:
 * тримай екземпляр у `remember`.
 */
class SystemCapabilities(context: Context) {
    private val app = context.applicationContext

    fun granted(permission: String): Boolean =
        app.checkCallingOrSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    val writeSecureSettings: Boolean get() = granted(Manifest.permission.WRITE_SECURE_SETTINGS)
    val writeSettings: Boolean get() = granted(Manifest.permission.WRITE_SETTINGS)
    val reboot: Boolean get() = granted(Manifest.permission.REBOOT)
    val changeComponentEnabledState: Boolean get() = granted(Manifest.permission.CHANGE_COMPONENT_ENABLED_STATE)

    /** Режим зміни для параметра, що потребує [permission]. */
    fun changeMode(permission: String): ChangeMode = changeModeFor(granted(permission))

    companion object {
        /** Чиста логіка вибору: дозвіл є — змінюємо самі, ні — відкриваємо системний екран. */
        fun changeModeFor(permissionGranted: Boolean): ChangeMode =
            if (permissionGranted) ChangeMode.Direct else ChangeMode.ViaAndroidSettings
    }
}
