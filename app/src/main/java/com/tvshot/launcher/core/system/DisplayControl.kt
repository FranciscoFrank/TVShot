package com.tvshot.launcher.core.system

import android.content.Context
import android.provider.Settings
import com.tvshot.launcher.core.system.cpu.SystemControl
import java.io.File

/**
 * Режим виводу й HDMI-CEC приставки Amlogic (LN-23.4).
 *
 * Читання: `/sys/class/display/mode` (поточний), `/sys/class/amhdmitx/amhdmitx0/disp_cap`
 * (що підтримує телевізор), `edid` (назва телевізора), `hpd_state`. Усі файли читаються без
 * root. Запис режиму: лише через сервіс `system_control` ([SystemControl.writeSysFs]), якому
 * потрібен `droidlogic.permission.SYSTEM_CONTROL` (платформний підпис, збірка `system`).
 * CEC: `Settings.Global.hdmi_control_enabled`, запис потребує `WRITE_SECURE_SETTINGS`.
 * Читання файлів блокує: з IO-диспетчера.
 */
class DisplayControl(context: Context, private val caps: SystemCapabilities = SystemCapabilities(context)) {
    private val resolver = context.applicationContext.contentResolver

    val resolutionMode: ChangeMode get() = caps.changeMode(PERMISSION_SYSTEM_CONTROL)
    val cecMode: ChangeMode get() = caps.changeMode(android.Manifest.permission.WRITE_SECURE_SETTINGS)

    fun readMode(): String? = read(MODE)
    fun readCapabilities(): String? = read(DISP_CAP)
    fun readEdid(): String? = read(EDID)
    fun readHotplug(): String? = read(HPD)

    fun cecEnabled(): Boolean? = runCatching { Settings.Global.getInt(resolver, CEC_KEY) != 0 }.getOrNull()

    fun setCec(on: Boolean): Boolean {
        if (cecMode != ChangeMode.Direct) return false
        return runCatching { Settings.Global.putInt(resolver, CEC_KEY, if (on) 1 else 0) }.getOrDefault(false)
    }

    /** Перемикає режим, повертає `false`, якщо немає права чи сервіс відмовив. */
    fun setMode(id: String): Boolean {
        if (resolutionMode != ChangeMode.Direct) return false
        return SystemControl.writeSysFs(MODE, id)
    }

    private fun read(path: String): String? = try {
        File(path).readText()
    } catch (_: Exception) {
        null
    }

    companion object {
        const val PERMISSION_SYSTEM_CONTROL = "droidlogic.permission.SYSTEM_CONTROL"
        const val MODE = "/sys/class/display/mode"
        const val DISP_CAP = "/sys/class/amhdmitx/amhdmitx0/disp_cap"
        const val EDID = "/sys/class/amhdmitx/amhdmitx0/edid"
        const val HPD = "/sys/class/amhdmitx/amhdmitx0/hpd_state"
        /** `Settings.Global.HDMI_CONTROL_ENABLED` (API 17+). */
        const val CEC_KEY = "hdmi_control_enabled"
    }
}
