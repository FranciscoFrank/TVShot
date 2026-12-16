package com.tvshot.launcher.core.system

import com.tvshot.launcher.core.i18n.DateNames
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale
import java.util.TimeZone

/** Часовий пояс зі списку вибору: id з tzdata і назва міста для людини. */
data class ZoneChoice(val id: String, val city: String)

/** Поля дати й часу для ручного редагування (LN-23.8). Усі зміни лишають значення коректним. */
data class DateTimeParts(val year: Int, val month: Int, val day: Int, val hour: Int, val minute: Int) {
    fun toLocal(): LocalDateTime = LocalDateTime.of(year, month, day, hour, minute)

    fun addYears(n: Int) = of(toLocal().plusYears(n.toLong()))
    fun addMonths(n: Int) = of(toLocal().plusMonths(n.toLong()))
    fun addDays(n: Int) = of(toLocal().plusDays(n.toLong()))
    fun addHours(n: Int) = of(toLocal().plusHours(n.toLong()))
    fun addMinutes(n: Int) = of(toLocal().plusMinutes(n.toLong()))

    /** Момент у [zone] як epoch-мілісекунди для `AlarmManager.setTime`. */
    fun toEpochMillis(zone: ZoneId): Long = toLocal().atZone(zone).toInstant().toEpochMilli()

    companion object {
        fun of(t: LocalDateTime) = DateTimeParts(t.year, t.monthValue, t.dayOfMonth, t.hour, t.minute)
    }
}

/** Чиста логіка сторінки «Дата і мова»: підписи поясів, мов і зразків формату. */
object DateLangLogic {
    /** Нижня межа року: `AlarmManager.setTime` не приймає дат до епохи, а Android 6 — понад 2037 (32 біти). */
    const val MIN_YEAR = 2020
    const val MAX_YEAR = 2037

    val zones: List<ZoneChoice> = listOf(
        ZoneChoice("Europe/Kiev", "Київ"),
        ZoneChoice("Europe/Warsaw", "Варшава"),
        ZoneChoice("Europe/Berlin", "Берлін"),
        ZoneChoice("Europe/Prague", "Прага"),
        ZoneChoice("Europe/Rome", "Рим"),
        ZoneChoice("Europe/Paris", "Париж"),
        ZoneChoice("Europe/London", "Лондон"),
        ZoneChoice("Europe/Lisbon", "Лісабон"),
        ZoneChoice("Europe/Istanbul", "Стамбул"),
        ZoneChoice("America/New_York", "Нью-Йорк"),
        ZoneChoice("America/Chicago", "Чикаго"),
        ZoneChoice("America/Toronto", "Торонто"),
        ZoneChoice("America/Los_Angeles", "Лос-Анджелес"),
    )

    /** `GMT+2`, `GMT-5`, `GMT+5:30`, `GMT` за зсувом у мілісекундах. */
    fun gmtLabel(offsetMillis: Int): String {
        val minutes = offsetMillis / 60_000
        if (minutes == 0) return "GMT"
        val sign = if (minutes < 0) "-" else "+"
        val abs = Math.abs(minutes)
        val h = abs / 60
        val m = abs % 60
        return if (m == 0) "GMT$sign$h" else "GMT$sign$h:%02d".format(m)
    }

    /** Назви міст для поясів, яких немає у списку вибору, але які часто стоять у системі. */
    private val extraCities: Map<String, String> = mapOf(
        "Europe/Kyiv" to "Київ",
        "Europe/Helsinki" to "Гельсінкі",
        "Europe/Riga" to "Рига",
        "Europe/Vilnius" to "Вільнюс",
        "Europe/Tallinn" to "Таллінн",
        "Europe/Bucharest" to "Бухарест",
        "Europe/Sofia" to "Софія",
        "Europe/Athens" to "Афіни",
        "Europe/Chisinau" to "Кишинів",
        "Europe/Minsk" to "Мінськ",
        "Europe/Moscow" to "Москва",
        "Europe/Madrid" to "Мадрид",
        "Europe/Vienna" to "Відень",
        "Europe/Amsterdam" to "Амстердам",
        "Europe/Brussels" to "Брюссель",
        "Europe/Budapest" to "Будапешт",
        "Europe/Stockholm" to "Стокгольм",
        "Europe/Oslo" to "Осло",
        "Europe/Copenhagen" to "Копенгаген",
        "Europe/Dublin" to "Дублін",
        "Europe/Zurich" to "Цюріх",
        "Asia/Dubai" to "Дубай",
        "Asia/Tbilisi" to "Тбілісі",
        "Asia/Yerevan" to "Єреван",
        "Asia/Jerusalem" to "Єрусалим",
        "UTC" to "UTC",
        "GMT" to "GMT",
    )

    /**
     * Людська назва міста за id пояса: зі списку вибору, з [extraCities], інакше частина id після `/`
     * з пробілами замість `_`.
     */
    fun cityName(id: String): String =
        zones.firstOrNull { it.id == id }?.city
            ?: extraCities[id]
            ?: id.substringAfterLast('/').replace('_', ' ')

    /** «Київ · GMT+2»; для пояса поза списком — його id. */
    fun zoneLabel(id: String, offsetMillis: Int): String {
        val city = cityName(id)
        return "$city · ${gmtLabel(offsetMillis)}"
    }

    fun zoneLabel(id: String, atMillis: Long): String =
        zoneLabel(id, TimeZone.getTimeZone(id).getOffset(atMillis))

    enum class Language(val tag: String, val label: String) {
        Ukrainian("uk", "Українська"),
        English("en", "English");

        val locale: Locale get() = Locale(tag)
    }

    /** Мова з коду локалі системи; інша мова = `null` (сегмент не вибраний). */
    fun languageOf(tag: String?): Language? = Language.entries.firstOrNull { it.tag == tag?.lowercase(Locale.ROOT) }

    /** Приклад чисел і дати за мовою: «1 234,5 · 03.12.2026» / «1,234.5 · 12/03/2026». */
    fun numberDateSample(lang: Language?, date: LocalDateTime): String {
        val d = "%02d".format(date.dayOfMonth)
        val m = "%02d".format(date.monthValue)
        return when (lang) {
            Language.English -> "1,234.5 · $m/$d/${date.year}"
            else -> "1\u00A0234,5 · $d.$m.${date.year}"
        }
    }

    /** «03.12.2026 · 09:52» (англійською «12/03/2026 · 09:52») для рядка ручної дати. */
    fun manualLabel(t: LocalDateTime, names: DateNames): String =
        names.fullNumeric(t.dayOfMonth, t.monthValue, t.year) + " · " + ClockFormat.time(t, hour24 = true, seconds = false)

    /** Рік у допустимих межах; поза ними зміна ігнорується. */
    fun yearInRange(parts: DateTimeParts): Boolean = parts.year in MIN_YEAR..MAX_YEAR
}
