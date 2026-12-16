package com.tvshot.launcher.core.system

import com.tvshot.launcher.core.i18n.DateNames
import com.tvshot.launcher.R
import androidx.annotation.StringRes
import java.time.LocalDate
import java.time.LocalDateTime

/** Рядки годинника: час і дата у верхньому регістрі, як у макеті («ЧЕТВЕР · 3 ГРУДНЯ»). Порожній рядок = не показувати. */
data class ClockText(
    val time: String,
    val date: String,
    /** Час для шапок інших екранів: показується завжди, навіть якщо головний годинник «лише дата». */
    val headerTime: String = time,
)

/** Що показує годинник (головний екран і налаштування). */
enum class ClockContent(@StringRes val label: Int) {
    TimeAndDate(R.string.core_clock_content_time_date),
    TimeOnly(R.string.core_clock_content_time_only),
    DateOnly(R.string.core_clock_content_date_only),
}

/** Вигляд дати; підпис у налаштуваннях — зразок цієї дати мовою інтерфейсу ([ClockFormat.sample]). */
enum class DateFormatChoice { Long, Short, Numeric }

/** Параметри годинника головного екрана (LN-7.6). Типові збігаються з виглядом до появи налаштувань. */
data class ClockOptions(
    val content: ClockContent = ClockContent.TimeAndDate,
    val hour24: Boolean = true,
    val seconds: Boolean = false,
    val dateFormat: DateFormatChoice = DateFormatChoice.Long,
)

object ClockFormat {
    /** Дата для зразків у налаштуваннях: четвер, 3 грудня. */
    val SampleDate: LocalDate = LocalDate.of(2026, 12, 3)

    fun format(now: LocalDateTime, names: DateNames, options: ClockOptions = ClockOptions()): ClockText {
        val showTime = options.content != ClockContent.DateOnly
        val showDate = options.content != ClockContent.TimeOnly
        return ClockText(
            time = if (showTime) time(now, options.hour24, options.seconds) else "",
            date = if (showDate) names.upper(date(now.toLocalDate(), options.dateFormat, names)) else "",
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

    /** «середа · 16 грудня» / «ср, 16 груд.» / «16.12» мовою [names], без зміни регістру. */
    fun date(date: LocalDate, format: DateFormatChoice, names: DateNames): String =
        date(date.dayOfWeek.value, date.dayOfMonth, date.monthValue, format, names)

    /** [dayOfWeek]: 1 = понеділок … 7 = неділя; [month]: 1..12. */
    fun date(dayOfWeek: Int, day: Int, month: Int, format: DateFormatChoice, names: DateNames): String =
        when (format) {
            DateFormatChoice.Long -> names.long(dayOfWeek, day, month)
            DateFormatChoice.Short -> names.short(dayOfWeek, day, month)
            DateFormatChoice.Numeric -> names.numeric(day, month)
        }

    /** Підпис варіанта в налаштуваннях: «Четвер · 3 грудня», «Чт, 3 груд.», «03.12». */
    fun sample(format: DateFormatChoice, names: DateNames): String =
        names.capitalize(date(SampleDate, format, names))
}
