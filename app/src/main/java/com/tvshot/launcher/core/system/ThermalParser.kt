package com.tvshot.launcher.core.system

/** Одна зона `/sys/class/thermal/thermal_zoneN`: `type` і сире значення `temp`. */
data class ThermalZone(val type: String, val rawTemp: Long)

/**
 * Вибір CPU-зони та перевід у градуси Цельсія.
 *
 * На пристрої (MXQ Pro, Amlogic) зона одна: `soc_thermal`, `temp` у мілеградусах (59000 = 59 °C).
 * Частина ядер віддає градуси напряму, тому значення ≤ 1000 трактуються як градуси.
 */
object ThermalParser {

    /** Порядок пошуку: спочатку явний «cpu», далі «soc», далі будь-що з «thermal». */
    private val CPU_TYPE_HINTS = listOf("cpu", "soc", "thermal")

    private const val MILLI_THRESHOLD = 1000L
    private const val MIN_PLAUSIBLE_C = -40f
    private const val MAX_PLAUSIBLE_C = 125f

    /** Температура CPU-зони в °C або `null`, якщо підходящої зони немає чи значення неправдоподібне. */
    fun cpuTempC(zones: List<ThermalZone>): Float? {
        for (hint in CPU_TYPE_HINTS) {
            val zone = zones.firstOrNull { it.type.contains(hint, ignoreCase = true) } ?: continue
            return toCelsius(zone.rawTemp)
        }
        return null
    }

    fun toCelsius(raw: Long): Float? {
        val celsius = if (raw > MILLI_THRESHOLD) raw / 1000f else raw.toFloat()
        return celsius.takeIf { it in MIN_PLAUSIBLE_C..MAX_PLAUSIBLE_C }
    }
}
