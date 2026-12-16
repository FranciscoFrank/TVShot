package com.tvshot.launcher.core.i18n

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import com.tvshot.launcher.R
import java.util.Locale

/**
 * Names of days and months and the order of date parts in the UI language (LN-37.3), from
 * `strings_date.xml` (`values/`, `values-uk/`).
 *
 * Not `java.time` text styles: on Android 6 they come from 2015 ICU data through desugaring, and
 * Ukrainian needs two month forms (genitive «16 грудня», nominative «Грудень 2026») that the old data
 * does not tell apart reliably. Resources give the same text on the box and in unit tests.
 *
 * Weekday numbers are 1 = Monday … 7 = Sunday ([java.time.DayOfWeek.getValue]); months are 1..12.
 */
@Immutable
class DateNames(
    /** Ukrainian in lower case («середа»): a date reads as one phrase; callers capitalize when needed. */
    private val weekdays: List<String>,
    private val weekdaysShort: List<String>,
    /** The form after a day number: «16 грудня», "December 16". */
    private val monthsInDate: List<String>,
    private val monthsShort: List<String>,
    /** The form on its own: «Грудень 2026», "December 2026". */
    private val monthsStandalone: List<String>,
    /** `%1$s` weekday, `%2$d` day, `%3$s` month. */
    private val longPattern: String,
    private val shortPattern: String,
    /** `%1$d` day, `%2$d` month. */
    private val numericPattern: String,
    /** `%1$d` day, `%2$d` month, `%3$d` year. */
    private val fullNumericPattern: String,
    /** `%1$s` month, `%2$d` year. */
    private val monthYearPattern: String,
    /** `%1$d` day, `%2$s` month, `%3$s` time. */
    private val dayMonthTimePattern: String,
    /** For upper/lower case and digits. */
    val locale: Locale,
) {
    init {
        require(weekdays.size == 7 && weekdaysShort.size == 7) { "7 weekdays expected" }
        require(listOf(monthsInDate, monthsShort, monthsStandalone).all { it.size == 12 }) { "12 months expected" }
    }

    fun weekday(dayOfWeek: Int): String = weekdays[(dayOfWeek - 1).coerceIn(0, 6)]

    fun weekdayShort(dayOfWeek: Int): String = weekdaysShort[(dayOfWeek - 1).coerceIn(0, 6)]

    /** «середа · 16 грудня», "Wednesday · December 16"; [shortWeekday]: «ср · 16 грудня». */
    fun long(dayOfWeek: Int, day: Int, month: Int, shortWeekday: Boolean = false): String =
        String.format(
            locale, longPattern,
            if (shortWeekday) weekdayShort(dayOfWeek) else weekday(dayOfWeek), day, inDate(month),
        )

    /** «ср, 16 груд.», "Wed, Dec 16". */
    fun short(dayOfWeek: Int, day: Int, month: Int): String =
        String.format(locale, shortPattern, weekdayShort(dayOfWeek), day, monthsShort[index(month)])

    /** «16.12», "12/16". */
    fun numeric(day: Int, month: Int): String = String.format(locale, numericPattern, day, month)

    /** «16.12.2026», "12/16/2026". */
    fun fullNumeric(day: Int, month: Int, year: Int): String =
        String.format(locale, fullNumericPattern, day, month, year)

    /** «Грудень 2026», "December 2026". */
    fun monthYear(month: Int, year: Int): String =
        capitalize(String.format(locale, monthYearPattern, monthsStandalone[index(month)], year))

    /** «5 грудня, 10:30», "December 5, 10:30". */
    fun dayMonthTime(day: Int, month: Int, time: String): String =
        String.format(locale, dayMonthTimePattern, day, inDate(month), time)

    fun upper(text: String): String = text.uppercase(locale)

    fun capitalize(text: String): String = text.replaceFirstChar { it.titlecase(locale) }

    private fun inDate(month: Int) = monthsInDate[index(month)]

    private fun index(month: Int) = (month - 1).coerceIn(0, 11)

    companion object {
        /** Reads the names for the current configuration; call again after a language change. */
        @Suppress("DEPRECATION") // Configuration.locales is API 24+.
        fun from(resources: Resources): DateNames = DateNames(
            weekdays = resources.getStringArray(R.array.date_weekdays).toList(),
            weekdaysShort = resources.getStringArray(R.array.date_weekdays_short).toList(),
            monthsInDate = resources.getStringArray(R.array.date_months_in_date).toList(),
            monthsShort = resources.getStringArray(R.array.date_months_short).toList(),
            monthsStandalone = resources.getStringArray(R.array.date_months_standalone).toList(),
            longPattern = resources.getString(R.string.date_long),
            shortPattern = resources.getString(R.string.date_short),
            numericPattern = resources.getString(R.string.date_numeric),
            fullNumericPattern = resources.getString(R.string.date_full_numeric),
            monthYearPattern = resources.getString(R.string.date_month_year),
            dayMonthTimePattern = resources.getString(R.string.date_day_month_time),
            locale = resources.configuration.locale ?: Locale.getDefault(),
        )
    }
}

/** [DateNames] for the composition's resources, read again after a language change. */
@Composable
fun rememberDateNames(): DateNames {
    val resources = LocalResources.current
    val configuration = LocalConfiguration.current
    return remember(resources, configuration) { DateNames.from(resources) }
}
