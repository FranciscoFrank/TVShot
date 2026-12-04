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
