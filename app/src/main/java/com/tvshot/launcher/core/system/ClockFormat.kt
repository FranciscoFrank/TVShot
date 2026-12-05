package com.tvshot.launcher.core.system

import java.time.LocalDateTime

/** Рядки годинника: час і дата у верхньому регістрі, як у макеті («ЧЕТВЕР · 3 ГРУДНЯ»). Порожній рядок = не показувати. */
data class ClockText(
    val time: String,
    val date: String,
    /** Час для шапок інших екранів: показується завжди, навіть якщо головний годинник «лише дата». */
    val headerTime: String = time,
)

/** Що показує годинник (головний екран і налаштування). */
enum class ClockContent(val label: String) {
    TimeAndDate("Час і дата"),
    TimeOnly("Лише час"),
    DateOnly("Лише дата"),
}

enum class DateFormatChoice(val label: String) {
    Long("Четвер · 3 грудня"),
    Short("Чт, 3 груд."),
    Numeric("03.12"),
}

/** Параметри годинника головного екрана (LN-7.6). Типові збігаються з виглядом до появи налаштувань. */
data class ClockOptions(
    val content: ClockContent = ClockContent.TimeAndDate,
    val hour24: Boolean = true,
    val seconds: Boolean = false,
    val dateFormat: DateFormatChoice = DateFormatChoice.Long,
)

object ClockFormat {
    // Власні масиви, щоб не залежати від локальних даних пристрою (Android 6, ICU 2015).
    private val weekdays = listOf("понеділок", "вівторок", "середа", "четвер", "п’ятниця", "субота", "неділя")
    private val weekdaysShort = listOf("пн", "вт", "ср", "чт", "пт", "сб", "нд")
    private val months = listOf(
        "січня", "лютого", "березня", "квітня", "травня", "червня",
        "липня", "серпня", "вересня", "жовтня", "листопада", "грудня",
    )
    private val monthsShort = listOf(
        "січ.", "лют.", "бер.", "квіт.", "трав.", "черв.",
        "лип.", "серп.", "вер.", "жовт.", "лист.", "груд.",
    )

    fun format(now: LocalDateTime, options: ClockOptions = ClockOptions()): ClockText {
        val showTime = options.content != ClockContent.DateOnly
        val showDate = options.content != ClockContent.TimeOnly
        return ClockText(
            time = if (showTime) time(now, options.hour24, options.seconds) else "",
            date = if (showDate) date(now, options.dateFormat).uppercase() else "",
            headerTime = time(now, options.hour24, seconds = false),
        )
    }

    /** 24 год: «09:52»; 12 год: «9:52 PM». [seconds] додає «:07». */
    fun time(now: LocalDateTime, hour24: Boolean, seconds: Boolean): String {
        val h = if (hour24) now.hour else ((now.hour + 11) % 12) + 1
        val hh = if (hour24) "%02d".format(h) else h.toString()
        val base = "$hh:%02d".format(now.minute) + if (seconds) ":%02d".format(now.second) else ""
        return if (hour24) base else base + if (now.hour < 12) " AM" else " PM"
    }

    fun date(now: LocalDateTime, format: DateFormatChoice): String {
        val wd = now.dayOfWeek.value - 1
        val mo = now.monthValue - 1
        return when (format) {
            DateFormatChoice.Long -> "${weekdays[wd]} · ${now.dayOfMonth} ${months[mo]}"
            DateFormatChoice.Short -> "${weekdaysShort[wd]}, ${now.dayOfMonth} ${monthsShort[mo]}"
            DateFormatChoice.Numeric -> "%02d.%02d".format(now.dayOfMonth, now.monthValue)
        }
    }
}
