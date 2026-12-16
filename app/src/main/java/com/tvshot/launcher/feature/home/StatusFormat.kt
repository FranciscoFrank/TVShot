package com.tvshot.launcher.feature.home

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import kotlin.math.roundToInt

/** Форматування значень рядка стану. Чисті функції, десяткова кома українська. */
object StatusFormat {

    /** Прочерк для недоступних значень. */
    const val NONE = "—"

    private const val KIB = 1024L
    private const val MIB = KIB * 1024
    private const val GIB = MIB * 1024

    /** `412 МБ` до 1 ГБ, далі `1,2 ГБ` (двійкові одиниці, як у системі). */
    fun bytes(value: Long?): UiText {
        if (value == null || value < 0) return UiText.Raw(NONE)
        if (value < GIB) return UiText.res(R.string.home_unit_mb, (value.toDouble() / MIB).roundToInt())
        val tenths = (value.toDouble() / GIB * 10).roundToInt()
        return UiText.res(R.string.home_unit_gb, tenths / 10, tenths % 10)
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

/** Пара «велике значення» + «/ підсумок одиниця» (приглушена частина) для RAM і сховища. */
data class ValueOfTotal(val value: UiText, val total: UiText)

/** Значення з приглушеним суфіксом (температура: `54` + `°C`). */
data class ValueUnit(val value: String, val unit: String)

private const val MIB_BYTES = 1024L * 1024
private const val GIB_BYTES = MIB_BYTES * 1024

/**
 * `528` + `/ 818 МБ`: одиниця одна, після підсумку, і обирається за [total] (від 1 ГБ — ГБ з однією
 * десятковою комою, інакше МБ цілими). Без підсумку: `—` і порожній суфікс.
 */
fun StatusFormat.valueOfTotal(value: Long?, total: Long?): ValueOfTotal {
    if (total == null || total <= 0) return ValueOfTotal(UiText.Raw(NONE), UiText.Raw(""))
    if (value == null || value < 0) return ValueOfTotal(UiText.Raw(NONE), slashTotal(bytes(total)))
    return if (total >= GIB_BYTES) {
        ValueOfTotal(tenths(value, GIB_BYTES), slashTotal(UiText.res(R.string.home_unit_gb, tenthsOf(total, GIB_BYTES) / 10, tenthsOf(total, GIB_BYTES) % 10)))
    } else {
        val mb = (total.toDouble() / MIB_BYTES).roundToInt()
        ValueOfTotal(UiText.Raw("${(value.toDouble() / MIB_BYTES).roundToInt()}"), slashTotal(UiText.res(R.string.home_unit_mb, mb)))
    }
}

private fun slashTotal(amount: UiText) = UiText.res(R.string.home_slash_total, amount)

private fun tenthsOf(bytes: Long, unit: Long): Int = (bytes.toDouble() / unit * 10).roundToInt()

private fun tenths(bytes: Long, unit: Long): UiText {
    val t = tenthsOf(bytes, unit)
    return UiText.res(R.string.home_number_tenths, t / 10, t % 10)
}

/** `54` + `°C`. */
fun StatusFormat.temperature(value: Float?): ValueUnit =
    if (value == null || value.isNaN()) ValueUnit(NONE, "") else ValueUnit("${value.roundToInt()}", "°C")

/** Частка [part] від [total] у 0..1; `null`, якщо даних немає. */
fun StatusFormat.share(part: Long?, total: Long?): Float? =
    if (part == null || total == null || total <= 0) null else (part.toDouble() / total).toFloat().coerceIn(0f, 1f)
