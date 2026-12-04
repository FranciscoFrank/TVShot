package com.tvshot.launcher.core.system

/** Парсер формату діапазонів ядер ядра Linux (`/sys/devices/system/cpu/present`): `0-3`, `0,2-3`. */
object CpuPresentParser {

    /** Кількість ядер у діапазонах; `null`, якщо рядок порожній або некоректний. */
    fun coreCount(text: String): Int? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        var count = 0
        for (part in trimmed.split(',')) {
            val bounds = part.trim().split('-')
            when (bounds.size) {
                1 -> bounds[0].toIntOrNull()?.takeIf { it >= 0 } ?: return null
                2 -> {
                    val from = bounds[0].toIntOrNull() ?: return null
                    val to = bounds[1].toIntOrNull() ?: return null
                    if (from < 0 || to < from) return null
                    count += to - from
                }
                else -> return null
            }
            count += 1
        }
        return count
    }
}
