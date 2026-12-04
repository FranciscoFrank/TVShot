package com.tvshot.launcher.core.system

import java.time.LocalDateTime

/** Рядки годинника: час 24 год і дата у верхньому регістрі, як у макеті («ЧЕТВЕР · 3 ГРУДНЯ»). */
data class ClockText(val time: String, val date: String)

object ClockFormat {
    // Власні масиви, щоб не залежати від локальних даних пристрою (Android 6, ICU 2015).
    private val weekdays = listOf("понеділок", "вівторок", "середа", "четвер", "п’ятниця", "субота", "неділя")
    private val months = listOf(
        "січня", "лютого", "березня", "квітня", "травня", "червня",
        "липня", "серпня", "вересня", "жовтня", "листопада", "грудня",
    )

    fun format(now: LocalDateTime): ClockText {
        val time = "%02d:%02d".format(now.hour, now.minute)
        val date = "${weekdays[now.dayOfWeek.value - 1]} · ${now.dayOfMonth} ${months[now.monthValue - 1]}"
        return ClockText(time, date.uppercase())
    }
}
