package com.tvshot.launcher.feature.settings

import androidx.compose.runtime.Immutable

/** Дні тижня розкладу: порядок як у макеті (Пн … Нд), індекс 0..6. */
enum class Weekday(val short: String) {
    Mon("Пн"), Tue("Вт"), Wed("Ср"), Thu("Чт"), Fri("Пт"), Sat("Сб"), Sun("Нд"),
}

/**
 * Розклад доступу до заблокованих застосунків (LN-15.2): дні (бітова маска за [Weekday.ordinal])
 * і діапазон у хвилинах від початку доби. Чиста модель без UI.
 */
@Immutable
data class AccessSchedule(
    val dayMask: Int,
    val startMinutes: Int,
    val endMinutes: Int,
) {
    fun hasDay(day: Weekday): Boolean = dayMask and (1 shl day.ordinal) != 0

    fun toggleDay(day: Weekday): AccessSchedule = copy(dayMask = dayMask xor (1 shl day.ordinal))

    fun withStart(minutes: Int): AccessSchedule {
        val s = minutes.coerceIn(0, MAX_START)
        return copy(startMinutes = s, endMinutes = maxOf(endMinutes, s + STEP))
    }

    fun withEnd(minutes: Int): AccessSchedule {
        val e = minutes.coerceIn(STEP, DAY)
        return copy(endMinutes = e, startMinutes = minOf(startMinutes, e - STEP))
    }

    fun shiftStart(steps: Int): AccessSchedule = withStart(startMinutes + steps * STEP)

    fun shiftEnd(steps: Int): AccessSchedule = withEnd(endMinutes + steps * STEP)

    /** «16:00 — 20:00». */
    fun rangeLabel(): String = "${formatMinutes(startMinutes)} — ${formatMinutes(endMinutes)}"

    /** Чи дозволено запуск у вказаний день і хвилину доби. */
    fun allows(day: Weekday, minuteOfDay: Int): Boolean =
        hasDay(day) && minuteOfDay >= startMinutes && minuteOfDay < endMinutes

    /** Короткий підсумок днів: «щодня», «Пн–Пт», «Сб, Нд», «без днів». */
    fun daysLabel(): String {
        val days = Weekday.entries.filter { hasDay(it) }
        return when {
            days.isEmpty() -> "без днів"
            days.size == 7 -> "щодня"
            days.size > 2 && days.last().ordinal - days.first().ordinal == days.size - 1 ->
                "${days.first().short}–${days.last().short}"
            else -> days.joinToString(", ") { it.short }
        }
    }

    companion object {
        const val STEP = 30
        const val DAY = 24 * 60
        private const val MAX_START = DAY - STEP

        /** Пн–Пт, 16:00 — 20:00 (макет). */
        val Default = AccessSchedule(dayMask = 0b0011111, startMinutes = 16 * 60, endMinutes = 20 * 60)

        /** «HH:MM»; 24:00 для кінця доби. */
        fun formatMinutes(minutes: Int): String {
            val m = minutes.coerceIn(0, DAY)
            return "%02d:%02d".format(m / 60, m % 60)
        }
    }
}
