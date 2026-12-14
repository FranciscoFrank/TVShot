package com.tvshot.launcher.feature.settings

import java.security.SecureRandom
import java.util.Random

/** Автовимкнення FTP (LN-18.4): 1 год / 3 год / ніколи. */
enum class FtpAutoOff(val label: String, val hours: Int?) {
    OneHour("1 год", 1),
    ThreeHours("3 год", 3),
    Never("ніколи", null);

    /** Час вимкнення «HH:MM» за поточною хвилиною доби; `null` для [Never]. */
    fun offAt(nowMinutes: Int): String? =
        hours?.let { AccessSchedule.formatMinutes((nowMinutes + it * 60) % AccessSchedule.DAY) }
}

/** Корінь FTP: «Медіа на приставці» або флешка (LN-18.3). */
enum class FtpRoot(val label: String) {
    Media("Медіа на приставці"),
    Usb("Флешка USB"),
}

object FtpPassword {
    /** Без неоднозначних символів: немає 0/O, 1/I/L, 5/S, 2/Z, 8/B. */
    const val ALPHABET = "ACDEFGHJKMNPQRTUVWXY3469"
    const val GROUP = 4
    const val GROUPS = 2

    /** Пароль «XXXX-XXXX». Для криптостійкості [random] — [SecureRandom]. */
    fun generate(random: Random = SecureRandom()): String =
        (1..GROUPS).joinToString("-") {
            buildString { repeat(GROUP) { append(ALPHABET[random.nextInt(ALPHABET.length)]) } }
        }
}

/** Рядок стану під перемикачем: «працює · вимкнеться сам о 13:00» (LN-18.4). */
fun ftpStatusText(enabled: Boolean, autoOff: FtpAutoOff, nowMinutes: Int): String {
    if (!enabled) return "вимкнено"
    val at = autoOff.offAt(nowMinutes) ?: return "працює · без автовимкнення"
    return "працює · вимкнеться сам о $at"
}

/** Тривалість підключення: «щойно», «5 хв», «1 год 5 хв». */
fun ftpDuration(ms: Long): String {
    val min = (ms / 60_000).coerceAtLeast(0)
    return when {
        min < 1 -> "щойно"
        min < 60 -> "$min хв"
        else -> "${min / 60} год ${min % 60} хв"
    }
}

/** Розмір для «вільно на приставці»: «2,4 ГБ», «850 МБ». */
fun ftpFreeSpace(bytes: Long?): String = when {
    bytes == null || bytes < 0 -> "—"
    bytes >= 1L shl 30 -> String.format(java.util.Locale.forLanguageTag("uk"), "%.1f ГБ", bytes / (1L shl 30).toDouble())
    else -> "${bytes / (1L shl 20)} МБ"
}

/** Пояснення під вибором папки, коли з нею щось не так; `null`, якщо все гаразд. */
fun ftpRootNote(root: FtpRoot, available: Boolean, writable: Boolean): String? = when {
    !available -> if (root == FtpRoot.Usb) "флешку не знайдено" else "папка недоступна"
    !writable -> if (root == FtpRoot.Usb) "на флешку запис недоступний: лише читання" else "запис недоступний: лише читання"
    else -> null
}

/** Відбиток SHA-256 (32 байти `AB:CD:…`) у чотири рядки по 8 байтів, щоб влізти в праву колонку. */
fun fingerprintLines(fingerprint: String): List<String> = fingerprint.split(':').chunked(8).map { it.joinToString(":") }
