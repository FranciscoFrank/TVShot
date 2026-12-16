package com.tvshot.launcher.feature.settings

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.i18n.DateNames
import com.tvshot.launcher.core.system.ClockContent
import com.tvshot.launcher.core.system.ClockFormat
import com.tvshot.launcher.core.system.DateFormatChoice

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
    fun time(m: PreviewMoment, hour24: Boolean, seconds: Boolean): String {
        val h = if (hour24) m.hour else ((m.hour + 11) % 12) + 1
        val hh = if (hour24) h.toString().padStart(2, '0') else h.toString()
        val base = "$hh:${m.minute.toString().padStart(2, '0')}"
        val withSeconds = if (seconds) "$base:${m.second.toString().padStart(2, '0')}" else base
        return if (hour24) withSeconds else withSeconds + if (m.hour < 12) " AM" else " PM"
    }

    /** «Четвер · 3 грудня» / «Чт, 3 груд.» / «03.12» мовою [names]. */
    fun date(m: PreviewMoment, format: DateFormatChoice, names: DateNames): String =
        names.capitalize(ClockFormat.date(m.dayOfWeek, m.day, m.month, format, names))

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
fun ClockPreviewFormatter.idleCaption(m: PreviewMoment, showDate: Boolean, temperature: String?, names: DateNames): String {
    val parts = buildList {
        if (showDate) add(names.long(m.dayOfWeek, m.day, m.month, shortWeekday = true))
        if (temperature != null) add(temperature)
    }
    return names.upper(parts.joinToString(" · "))
}
