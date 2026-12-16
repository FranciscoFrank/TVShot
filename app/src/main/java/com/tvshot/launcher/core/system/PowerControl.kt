package com.tvshot.launcher.core.system

import android.content.Context
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import android.content.pm.PackageManager
import android.os.PowerManager
import android.os.SystemClock

/** Дії діалогу живлення (LN-14.3). */
enum class PowerAction { Sleep, Restart }

/** Чому дія недоступна: `null` в [PowerLogic.availability] означає «доступна». */
enum class PowerBlock { NoPermission, Failed }

/**
 * Чиста логіка діалогу живлення. Пункт у швидкому меню лише в «Розширеному» режимі
 * ([entryVisible]); кожна дія залежить від свого платформного дозволу (збірка `system`).
 */
object PowerLogic {
    fun entryVisible(advanced: Boolean): Boolean = advanced

    fun availability(action: PowerAction, hasDevicePower: Boolean, hasReboot: Boolean): PowerBlock? = when (action) {
        PowerAction.Sleep -> if (hasDevicePower) null else PowerBlock.NoPermission
        PowerAction.Restart -> if (hasReboot) null else PowerBlock.NoPermission
    }

    fun note(block: PowerBlock): UiText = when (block) {
        PowerBlock.NoPermission -> UiText.res(R.string.core_power_needs_system_build)
        PowerBlock.Failed -> UiText.res(R.string.core_power_failed)
    }
}

/**
 * Сон і перезавантаження через [PowerManager]. Дозволи `DEVICE_POWER` і `REBOOT` дає лише платформний
 * підпис (збірка `system`); без них [availability] повертає [PowerBlock.NoPermission], а виклики
 * нічого не роблять.
 */
class PowerControl(context: Context) {
    private val app = context.applicationContext

    private fun granted(permission: String) =
        app.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    fun availability(action: PowerAction): PowerBlock? = PowerLogic.availability(
        action,
        hasDevicePower = granted("android.permission.DEVICE_POWER"),
        hasReboot = granted("android.permission.REBOOT"),
    )

    /** `goToSleep(long)` прихований від SDK: виклик через рефлексію. Екран вмикається будь-якою кнопкою пульта. */
    fun sleep(): Boolean {
        if (availability(PowerAction.Sleep) != null) return false
        return runCatching {
            val pm = app.getSystemService(Context.POWER_SERVICE) as PowerManager
            PowerManager::class.java.getMethod("goToSleep", Long::class.javaPrimitiveType)
                .invoke(pm, SystemClock.uptimeMillis())
            true
        }.getOrDefault(false)
    }

    /** Повертає `false`, якщо не вдалося; після успіху процес зазвичай умирає разом із системою. */
    fun reboot(): Boolean {
        if (availability(PowerAction.Restart) != null) return false
        return runCatching {
            (app.getSystemService(Context.POWER_SERVICE) as PowerManager).reboot(null)
            true
        }.getOrDefault(false)
    }
}
