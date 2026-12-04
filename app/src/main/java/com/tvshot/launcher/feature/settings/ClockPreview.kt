package com.tvshot.launcher.feature.settings

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.design.Accent

/** Що показує годинник (головний екран і заставка). */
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

/** Момент для живого перегляду (без `java.time`: це лише статичний зразок). */
@Immutable
data class PreviewMoment(
    val hour: Int,
    val minute: Int,
    val second: Int,
    /** 1 = понеділок … 7 = неділя. */
    val dayOfWeek: Int,
    val day: Int,
    /** 1..12. */
    val month: Int,
)

/** Чисте форматування для перегляду годинника в налаштуваннях. */
object ClockPreviewFormatter {
    private val weekdays = listOf("Понеділок", "Вівторок", "Середа", "Четвер", "Пʼятниця", "Субота", "Неділя")
    private val weekdaysShort = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд")
    private val monthsGenitive = listOf(
        "січня", "лютого", "березня", "квітня", "травня", "червня",
        "липня", "серпня", "вересня", "жовтня", "листопада", "грудня",
    )
    private val monthsShort = listOf(
        "січ.", "лют.", "бер.", "квіт.", "трав.", "черв.",
        "лип.", "серп.", "вер.", "жовт.", "лист.", "груд.",
    )

    fun time(m: PreviewMoment, hour24: Boolean, seconds: Boolean): String {
        val h = if (hour24) m.hour else ((m.hour + 11) % 12) + 1
        val hh = if (hour24) h.toString().padStart(2, '0') else h.toString()
        val base = "$hh:${m.minute.toString().padStart(2, '0')}"
        val withSeconds = if (seconds) "$base:${m.second.toString().padStart(2, '0')}" else base
        return if (hour24) withSeconds else withSeconds + if (m.hour < 12) " AM" else " PM"
    }

    fun date(m: PreviewMoment, format: DateFormatChoice): String {
        val wd = (m.dayOfWeek - 1).coerceIn(0, 6)
        val mo = (m.month - 1).coerceIn(0, 11)
        return when (format) {
            DateFormatChoice.Long -> "${weekdays[wd]} · ${m.day} ${monthsGenitive[mo]}"
            DateFormatChoice.Short -> "${weekdaysShort[wd]}, ${m.day} ${monthsShort[mo]}"
            DateFormatChoice.Numeric ->
                "${m.day.toString().padStart(2, '0')}.${(mo + 1).toString().padStart(2, '0')}"
        }
    }

    fun showsTime(content: ClockContent): Boolean = content != ClockContent.DateOnly

    fun showsDate(content: ClockContent): Boolean = content != ClockContent.TimeOnly
}

/** Режим заставки. */
enum class IdleMode(val label: String) {
    Clock("Годинник"),
    Photo("Фото"),
    PhotoClock("Фото + годинник"),
}

/** Вміст годинника на заставці. */
enum class IdleClockContent(val label: String) {
    TimeAndDate("Час і дата"),
    TimeOnly("Лише час"),
    None("Без годинника"),
}

/** Джерело фото заставки. [accent] = null для «Під акцент» і «З флешки». */
enum class IdlePhotoSource(val label: String, val accent: Accent?) {
    FollowAccent("Під акцент", null),
    Olive("Олива", Accent.Olive),
    Moss("Мох", Accent.Moss),
    Khaki("Хакі", Accent.Khaki),
    Usb("З флешки", null),
}

/** Чиста логіка того, що малюється у перегляді заставки. */
object IdlePreviewLogic {
    fun showsPhoto(mode: IdleMode): Boolean = mode != IdleMode.Clock

    /** Годинник показується в режимах «Годинник» і «Фото + годинник», якщо він не вимкнений. */
    fun showsClock(mode: IdleMode, content: IdleClockContent): Boolean =
        mode != IdleMode.Photo && content != IdleClockContent.None

    fun showsDate(content: IdleClockContent): Boolean = content == IdleClockContent.TimeAndDate

    /** Налаштування фото (джерело, інтервал, тонування) мають сенс лише коли є фото. */
    fun photoSettingsVisible(mode: IdleMode): Boolean = showsPhoto(mode)

    /** Налаштування годинника приховані в режимі «Фото». */
    fun clockSettingsVisible(mode: IdleMode): Boolean = mode != IdleMode.Photo
}

/** Підпис під годинником у перегляді заставки: «ЧТ · 3 ГРУДНЯ · +2 °C». */
fun ClockPreviewFormatter.idleCaption(m: PreviewMoment, showDate: Boolean, temperature: String?): String {
    val parts = buildList {
        if (showDate) {
            val shortDay = date(m, DateFormatChoice.Short).substringBefore(',')
            val longDate = date(m, DateFormatChoice.Long).substringAfter(" · ")
            add("$shortDay · $longDate")
        }
        if (temperature != null) add(temperature)
    }
    return parts.joinToString(" · ").uppercase()
}
