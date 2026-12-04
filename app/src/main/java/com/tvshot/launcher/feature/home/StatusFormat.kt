package com.tvshot.launcher.feature.home

import kotlin.math.roundToInt

/** Форматування значень рядка стану. Чисті функції, десяткова кома українська. */
object StatusFormat {

    /** Прочерк для недоступних значень. */
    const val NONE = "—"

    private const val KIB = 1024L
    private const val MIB = KIB * 1024
    private const val GIB = MIB * 1024

    /** `412 МБ` до 1 ГБ, далі `1,2 ГБ` (двійкові одиниці, як у системі). */
    fun bytes(value: Long?): String {
        if (value == null || value < 0) return NONE
        if (value < GIB) return "${(value.toDouble() / MIB).roundToInt()} МБ"
        val tenths = (value.toDouble() / GIB * 10).roundToInt()
        return "${tenths / 10},${tenths % 10} ГБ"
    }

    /** `23%` для частки 0..1 (поза діапазоном обрізається). */
    fun percent(fraction: Float?): String {
        if (fraction == null || fraction.isNaN()) return NONE
        return "${(fraction.coerceIn(0f, 1f) * 100).roundToInt()}%"
    }

    /** `58 °C`. */
    fun celsius(value: Float?): String {
        if (value == null || value.isNaN()) return NONE
        return "${value.roundToInt()} °C"
    }

    /** Середнє завантаження онлайн-ядер (0..1); `null`, якщо жодне ядро не дало значення. */
    fun averageLoad(cores: List<Float?>): Float? {
        var sum = 0f
        var n = 0
        for (c in cores) if (c != null) { sum += c; n++ }
        return if (n == 0) null else sum / n
    }
}
