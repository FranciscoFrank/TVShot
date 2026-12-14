package com.tvshot.launcher.core.system.cpu

import android.content.Context
import android.content.pm.PackageManager
import java.io.File

/**
 * «Швидкий відгук процесора» (LN-14.6).
 *
 * Стоковий governor `hotplug` у спокої лишає одне ядро на 100–250 МГц і розганяється із
 * запізненням: на приставці 58–69 % кадрів під час руху фокуса пропускалися (90-й перцентиль
 * 38 мс). З `interactive` усі ядра лишаються ввімкненими, а частота так само падає в спокої:
 * 9 % пропущених кадрів, 90-й перцентиль 16 мс, температура в спокої та сама (58–59 °C).
 * Межа частоти не змінюється: розгону немає.
 */
object CpuTuner {
    const val FAST = "interactive"
    const val STOCK = "hotplug"
    const val PERMISSION = "droidlogic.permission.SYSTEM_CONTROL"

    private const val CPUFREQ = "/sys/devices/system/cpu/cpu0/cpufreq"
    const val GOVERNOR_PATH = "$CPUFREQ/scaling_governor"
    private const val AVAILABLE_PATH = "$CPUFREQ/scaling_available_governors"

    /** Чи може застосунок керувати процесором (лише збірка `system` з платформним підписом). */
    fun isAvailable(context: Context): Boolean =
        context.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED

    /**
     * Який governor записати, або `null`, якщо нічого міняти не треба. Вимкнення повертає
     * стоковий лише тоді, коли стоїть наш: чужий вибір (наприклад, `performance`) не чіпаємо.
     */
    fun target(fast: Boolean, current: String?, available: Collection<String>): String? = when {
        current == null -> null
        fast && current != FAST && FAST in available -> FAST
        !fast && current == FAST && STOCK in available -> STOCK
        else -> null
    }

    /** Застосовує вибір. Читає й пише sysfs, тож викликати лише не в головному потоці. */
    fun apply(context: Context, fast: Boolean): Boolean {
        if (!isAvailable(context)) return false
        val current = read(GOVERNOR_PATH)
        val available = read(AVAILABLE_PATH)?.split(' ')?.filter { it.isNotBlank() }.orEmpty()
        val next = target(fast, current, available) ?: return false
        return SystemControl.writeSysFs(GOVERNOR_PATH, next)
    }

    private fun read(path: String): String? = runCatching { File(path).readText().trim() }.getOrNull()
}
