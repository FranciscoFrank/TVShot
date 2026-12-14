package com.tvshot.launcher.core.system

import android.annotation.SuppressLint
import java.time.LocalDate
import java.time.Month

/** Сезонне оформлення фону (LN-29): що саме прикрашає головний екран у цю пору року. */
enum class Season { None, Winter, Halloween, Summer }

/**
 * Сезон за датою годинника (чиста функція).
 *
 * - Зима: з 1 грудня до останнього дня лютого включно (28 чи 29 у високосний рік). Оформлення
 *   рахується цілими днями, тож «з 00:01 до 23:59» дає межі 1 грудня й кінця лютого.
 * - Гелловін: 25 жовтня – 1 листопада включно.
 * - Літо: червень – серпень.
 * - Решта дат — [Season.None].
 */
fun seasonFor(date: LocalDate): Season {
    val month = date.month
    val day = date.dayOfMonth
    return when {
        month == Month.DECEMBER || month == Month.JANUARY || month == Month.FEBRUARY -> Season.Winter
        month == Month.OCTOBER && day >= HALLOWEEN_FROM_DAY -> Season.Halloween
        month == Month.NOVEMBER && day == 1 -> Season.Halloween
        month == Month.JUNE || month == Month.JULY || month == Month.AUGUST -> Season.Summer
        else -> Season.None
    }
}

private const val HALLOWEEN_FROM_DAY = 25

/**
 * Налагоджувальний прапорець `debug.tvshot.season` (`adb shell setprop debug.tvshot.season halloween`):
 * `winter`, `halloween`, `summer`, `none`. Порожнє чи невідоме значення — справжня дата.
 * Не чіпає системного годинника.
 */
object SeasonOverride {
    const val PROPERTY = "debug.tvshot.season"

    /** `null` — прапорця немає (беремо дату); інакше сезон, який треба показати примусово. */
    fun parse(raw: String?): Season? = when (raw?.trim()?.lowercase()) {
        "winter" -> Season.Winter
        "halloween" -> Season.Halloween
        "summer" -> Season.Summer
        "none" -> Season.None
        else -> null
    }

    /** Сезон з урахуванням прапорця [raw] (значення системної властивості). */
    fun resolve(date: LocalDate, raw: String?): Season = parse(raw) ?: seasonFor(date)

    /** Читає системну властивість через рефлексію (`SystemProperties` прихований); збій дає порожньо. */
    @SuppressLint("PrivateApi")
    fun readProperty(): String? = runCatching {
        Class.forName("android.os.SystemProperties")
            .getMethod("get", String::class.java)
            .invoke(null, PROPERTY) as? String
    }.getOrNull()

    /** Сезон на сьогодні: прапорець, інакше дата годинника. */
    fun current(date: LocalDate = LocalDate.now()): Season = resolve(date, readProperty())
}
