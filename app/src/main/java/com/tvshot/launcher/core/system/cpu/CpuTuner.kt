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
 *
 * LN-17.5: у спокої `interactive` скидає частоту до 100 МГц і піднімає її ~20 мс після події, тож
 * перший кадр після натискання пульта займав ~24 мс. Тому разом з `interactive` нижня межа
 * піднімається до [MIN_FREQ_KHZ] (500 МГц); верхня (1,5 ГГц) не змінюється.
 */
object CpuTuner {
    const val FAST = "interactive"
    const val STOCK = "hotplug"
    const val PERMISSION = "droidlogic.permission.SYSTEM_CONTROL"

    private const val CPUFREQ = "/sys/devices/system/cpu/cpu0/cpufreq"
    const val GOVERNOR_PATH = "$CPUFREQ/scaling_governor"
    private const val AVAILABLE_PATH = "$CPUFREQ/scaling_available_governors"
    const val MIN_FREQ_PATH = "$CPUFREQ/scaling_min_freq"
    private const val FREQS_PATH = "$CPUFREQ/scaling_available_frequencies"
    private const val HW_MIN_PATH = "$CPUFREQ/cpuinfo_min_freq"

    /** Нижня межа частоти в режимі «Швидкий відгук», кГц (крок із `scaling_available_frequencies`). */
    const val MIN_FREQ_KHZ = 500_000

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

    /**
     * Яку нижню межу частоти (кГц) записати, або `null`. Увімкнення піднімає її до [MIN_FREQ_KHZ],
     * якщо такий крок є і межа нижча; вищу чужу межу не чіпаємо. Вимкнення повертає апаратний
     * мінімум [hwMin] лише тоді, коли стоїть саме наше значення.
     */
    fun targetMinFreq(fast: Boolean, current: Int?, available: Collection<Int>, hwMin: Int?): Int? = when {
        current == null -> null
        fast && MIN_FREQ_KHZ in available && current < MIN_FREQ_KHZ -> MIN_FREQ_KHZ
        !fast && current == MIN_FREQ_KHZ && hwMin != null && hwMin < MIN_FREQ_KHZ -> hwMin
        else -> null
    }

    /** Застосовує вибір. Читає й пише sysfs, тож викликати лише не в головному потоці. */
    fun apply(context: Context, fast: Boolean): Boolean {
        if (!isAvailable(context)) return false
        val current = read(GOVERNOR_PATH)
        val available = read(AVAILABLE_PATH)?.split(' ')?.filter { it.isNotBlank() }.orEmpty()
        val minFreq = targetMinFreq(
            fast,
            current = read(MIN_FREQ_PATH)?.toIntOrNull(),
            available = read(FREQS_PATH)?.split(' ')?.mapNotNull { it.toIntOrNull() }.orEmpty(),
            hwMin = read(HW_MIN_PATH)?.toIntOrNull(),
        )
        var changed = false
        // Вимикаючи, спершу повертаємо межу, потім стоковий governor; вмикаючи — навпаки.
        if (!fast && minFreq != null) changed = SystemControl.writeSysFs(MIN_FREQ_PATH, minFreq.toString())
        target(fast, current, available)?.let { changed = SystemControl.writeSysFs(GOVERNOR_PATH, it) || changed }
        if (fast && minFreq != null) changed = SystemControl.writeSysFs(MIN_FREQ_PATH, minFreq.toString()) || changed
        return changed
    }

    private fun read(path: String): String? = runCatching { File(path).readText().trim() }.getOrNull()
}
