package com.tvshot.launcher.core.system

/**
 * Накопичені лічильники одного ядра з `/proc/stat`, у jiffies (USER_HZ), від завантаження.
 * Поля відповідають порядку колонок `cpuN user nice system idle iowait irq softirq steal`.
 */
data class CpuTimes(
    val user: Long,
    val nice: Long,
    val system: Long,
    val idle: Long,
    val iowait: Long,
    val irq: Long,
    val softirq: Long,
    val steal: Long,
) {
    val total: Long get() = user + nice + system + idle + iowait + irq + softirq + steal

    /** Час, зайнятий роботою: усе, крім простою й очікування I/O. */
    val busy: Long get() = total - idle - iowait
}

/** Парсер `/proc/stat` і розрахунок завантаження по ядрах із дельт двох знімків. */
object CpuStatParser {

    private const val CPU_PREFIX = "cpu"
    private const val FIELD_COUNT = 8

    /**
     * Повертає лічильники по індексах ядер (`cpu0` → 0). Агрегатний рядок `cpu` ігнорується.
     * Ядра, яких немає у файлі (offline), просто відсутні в мапі.
     */
    fun parse(text: String): Map<Int, CpuTimes> {
        val result = HashMap<Int, CpuTimes>()
        for (line in text.lineSequence()) {
            if (!line.startsWith(CPU_PREFIX)) continue
            val fields = line.trim().split(WHITESPACE)
            val index = fields[0].removePrefix(CPU_PREFIX).toIntOrNull() ?: continue
            result[index] = parseValues(fields.drop(1))
        }
        return result
    }

    /**
     * Завантаження кожного ядра у діапазоні 0..1 за дельтою між [prev] і [cur].
     *
     * Розмір списку = найбільший індекс ядра в будь-якому знімку + 1. Значення `null`, якщо ядро
     * відсутнє в одному зі знімків (offline), дельта нульова (немає нових тиків) або лічильники
     * скинулися назад. Офлайн-ядра, що йдуть за останнім онлайн-ядром, у список не потрапляють.
     */
    fun cpuLoad(prev: Map<Int, CpuTimes>, cur: Map<Int, CpuTimes>): List<Float?> {
        val size = maxOf(prev.keys.maxOrNull() ?: -1, cur.keys.maxOrNull() ?: -1) + 1
        return List(size) { index ->
            val before = prev[index]
            val after = cur[index]
            if (before == null || after == null) null else busyFraction(before, after)
        }
    }

    private fun busyFraction(before: CpuTimes, after: CpuTimes): Float? {
        val deltaTotal = after.total - before.total
        val deltaBusy = after.busy - before.busy
        if (deltaTotal <= 0L || deltaBusy < 0L) return null
        return (deltaBusy.toFloat() / deltaTotal.toFloat()).coerceIn(0f, 1f)
    }

    private fun parseValues(raw: List<String>): CpuTimes {
        val v = LongArray(FIELD_COUNT) { i -> raw.getOrNull(i)?.toLongOrNull() ?: 0L }
        return CpuTimes(
            user = v[0],
            nice = v[1],
            system = v[2],
            idle = v[3],
            iowait = v[4],
            irq = v[5],
            softirq = v[6],
            steal = v[7],
        )
    }

    private val WHITESPACE = Regex("\\s+")
}
