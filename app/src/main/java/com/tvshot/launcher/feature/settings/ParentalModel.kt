package com.tvshot.launcher.feature.settings

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import androidx.annotation.StringRes
import java.time.DayOfWeek
import java.time.LocalDateTime

/** Дні тижня розкладу: порядок як у макеті (Пн … Нд), індекс 0..6. */
enum class Weekday(@StringRes val shortRes: Int) {
    Mon(R.string.settings_weekday_mon),
    Tue(R.string.settings_weekday_tue),
    Wed(R.string.settings_weekday_wed),
    Thu(R.string.settings_weekday_thu),
    Fri(R.string.settings_weekday_fri),
    Sat(R.string.settings_weekday_sat),
    Sun(R.string.settings_weekday_sun);

    /**
     * Українська коротка назва для коду, що ще збирає рядок без `Context` (`AppGate`, LN-37.4 lock).
     * Тимчасовий місток: після переходу споживача на [shortRes] прибрати.
     */
    val short: String get() = LEGACY_SHORT[ordinal]

    val previous: Weekday get() = entries[(ordinal + 6) % 7]

    companion object {
        fun of(day: DayOfWeek): Weekday = entries[day.value - 1]

        private val LEGACY_SHORT = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд")
    }
}

/**
 * Розклад доступу до заблокованих застосунків (LN-15.2): дні (бітова маска за [Weekday.ordinal])
 * і діапазон у хвилинах від початку доби. Чиста модель без UI.
 *
 * Якщо [endMinutes] не пізніше за [startMinutes] (22:00 — 06:00), вікно переходить через північ:
 * його дні рахуються за днем початку, тож «Пт 22:00 — 06:00» діє й у суботу до 06:00.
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

    /** Зсув початку по колу доби; не збігається з кінцем (вікно не стає порожнім). */
    fun shiftStart(steps: Int): AccessSchedule {
        var s = wrap(startMinutes + steps * STEP)
        if (s == endMinutes % DAY) s = wrap(s + steps * STEP)
        return copy(startMinutes = s)
    }

    /** Зсув кінця по колу доби; не збігається з початком. */
    fun shiftEnd(steps: Int): AccessSchedule {
        var e = wrap(endMinutes + steps * STEP)
        if (e == startMinutes) e = wrap(e + steps * STEP)
        return copy(endMinutes = e)
    }

    /** Вікно переходить через північ. */
    val crossesMidnight: Boolean get() = endMinutes <= startMinutes

    /** «16:00 — 20:00». */
    fun rangeLabel(): String = "${formatMinutes(startMinutes)} — ${formatMinutes(endMinutes)}"

    /** Чи дозволено запуск у вказаний день і хвилину доби. */
    fun allows(day: Weekday, minuteOfDay: Int): Boolean =
        if (!crossesMidnight) hasDay(day) && minuteOfDay >= startMinutes && minuteOfDay < endMinutes
        else (hasDay(day) && minuteOfDay >= startMinutes) || (hasDay(day.previous) && minuteOfDay < endMinutes)

    fun allows(at: LocalDateTime): Boolean = allows(Weekday.of(at.dayOfWeek), at.hour * 60 + at.minute)

    /** Найближчий початок вікна строго після [from]; `null`, якщо не вибрано жодного дня. */
    fun nextStart(from: LocalDateTime): LocalDateTime? {
        if (dayMask and ALL_DAYS == 0) return null
        for (offset in 0L..7L) {
            val date = from.toLocalDate().plusDays(offset)
            if (!hasDay(Weekday.of(date.dayOfWeek))) continue
            val candidate = date.atTime(startMinutes / 60 % 24, startMinutes % 60)
            if (candidate.isAfter(from)) return candidate
        }
        return null
    }

    /** Короткий підсумок днів: «щодня», «Пн–Пт», «Сб, Нд», «без днів». */
    fun daysLabel(): UiText {
        val days = Weekday.entries.filter { hasDay(it) }
        return when {
            days.isEmpty() -> UiText.res(R.string.settings_parental_days_none)
            days.size == 7 -> UiText.res(R.string.settings_parental_days_all)
            days.size > 2 && days.last().ordinal - days.first().ordinal == days.size - 1 ->
                UiText.res(R.string.settings_parental_days_range, UiText.res(days.first().shortRes), UiText.res(days.last().shortRes))
            // «Сб, Нд»: список збирається вкладеними форматами, роздільник лишається в ресурсі.
            else -> days.map { UiText.res(it.shortRes) }
                .reduceRight { day, rest -> UiText.res(R.string.settings_parental_days_join, day, rest) }
        }
    }

    companion object {
        const val STEP = 30
        const val DAY = 24 * 60
        private const val MAX_START = DAY - STEP
        private const val ALL_DAYS = 0b1111111

        private fun wrap(minutes: Int): Int = ((minutes % DAY) + DAY) % DAY

        /** Пн–Пт, 16:00 — 20:00 (макет). */
        val Default = AccessSchedule(dayMask = 0b0011111, startMinutes = 16 * 60, endMinutes = 20 * 60)

        /** «HH:MM»; 24:00 для кінця доби. */
        fun formatMinutes(minutes: Int): String {
            val m = minutes.coerceIn(0, DAY)
            return "%02d:%02d".format(m / 60, m % 60)
        }
    }
}

/** Рядки списку «Застосунки під PIN»: за абеткою, без [excluded] (сам лаунчер). */
fun lockItems(
    apps: List<com.tvshot.launcher.core.data.apps.AppEntry>,
    locked: Set<String>,
    excluded: Set<String> = emptySet(),
): List<AppLockItem> = apps
    .filter { it.packageName !in excluded }
    .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    .map { AppLockItem(it.packageName, it.label, it.label.take(2), it.packageName in locked, it) }
