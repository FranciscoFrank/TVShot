package com.tvshot.launcher.core.system

/**
 * Пам'ять системи в байтах.
 * [usesMemAvailable] = false, якщо ядро не віддало `MemAvailable` (старі ядра, зокрема Android 6);
 * тоді доступна пам'ять оцінюється як MemFree + Buffers + Cached.
 */
data class MemInfo(
    val totalBytes: Long,
    val availableBytes: Long,
    val usesMemAvailable: Boolean,
)

/** Парсер `/proc/meminfo`. Значення у файлі в кілобайтах (kB, тобто 1024 байти). */
object MemInfoParser {

    private const val KB = 1024L

    fun parse(text: String): MemInfo? {
        val values = HashMap<String, Long>()
        for (line in text.lineSequence()) {
            val colon = line.indexOf(':')
            if (colon <= 0) continue
            val kb = line.substring(colon + 1).trim().split(WHITESPACE).firstOrNull()?.toLongOrNull()
                ?: continue
            values[line.substring(0, colon)] = kb * KB
        }

        val total = values["MemTotal"] ?: return null
        val memAvailable = values["MemAvailable"]
        val available = if (memAvailable != null) {
            memAvailable
        } else {
            val free = values["MemFree"] ?: return null
            free + (values["Buffers"] ?: 0L) + (values["Cached"] ?: 0L)
        }
        return MemInfo(
            totalBytes = total,
            availableBytes = available.coerceIn(0L, total),
            usesMemAvailable = memAvailable != null,
        )
    }

    private val WHITESPACE = Regex("\\s+")
}
