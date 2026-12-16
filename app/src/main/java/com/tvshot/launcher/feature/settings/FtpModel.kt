package com.tvshot.launcher.feature.settings

import java.security.SecureRandom
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import androidx.annotation.StringRes
import java.util.Random

/** Автовимкнення FTP (LN-18.4): 1 год / 3 год / ніколи. */
enum class FtpAutoOff(@StringRes val label: Int, val hours: Int?) {
    OneHour(R.string.settings_ftp_auto_off_1h, 1),
    ThreeHours(R.string.settings_ftp_auto_off_3h, 3),
    Never(R.string.settings_ftp_auto_off_never, null);

    /** Час вимкнення «HH:MM» за поточною хвилиною доби; `null` для [Never]. */
    fun offAt(nowMinutes: Int): String? =
        hours?.let { AccessSchedule.formatMinutes((nowMinutes + it * 60) % AccessSchedule.DAY) }
}

/** Корінь FTP: «Медіа на приставці» або флешка (LN-18.3). */
enum class FtpRoot(@StringRes val label: Int) {
    Media(R.string.settings_ftp_root_media),
    Usb(R.string.settings_ftp_root_usb),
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
fun ftpStatusText(enabled: Boolean, autoOff: FtpAutoOff, nowMinutes: Int): UiText {
    if (!enabled) return UiText.res(R.string.settings_ftp_status_off)
    val at = autoOff.offAt(nowMinutes) ?: return UiText.res(R.string.settings_ftp_status_on_manual)
    return UiText.res(R.string.settings_ftp_status_on_until, at)
}

/** Тривалість підключення: «щойно», «5 хв», «1 год 5 хв». */
fun ftpDuration(ms: Long): UiText {
    val min = (ms / 60_000).coerceAtLeast(0)
    return when {
        min < 1 -> UiText.res(R.string.settings_ftp_duration_now)
        min < 60 -> UiText.res(R.string.settings_ftp_duration_minutes, min)
        else -> UiText.res(R.string.settings_ftp_duration_hours, min / 60, min % 60)
    }
}

/** Розмір для «вільно на приставці»: «2,4 ГБ», «850 МБ». */
fun ftpFreeSpace(bytes: Long?): UiText = when {
    bytes == null || bytes < 0 -> UiText.Raw("—")
    bytes >= 1L shl 30 -> UiText.res(R.string.settings_ftp_free_gb, bytes / (1L shl 30).toDouble())
    else -> UiText.res(R.string.settings_ftp_free_mb, bytes / (1L shl 20))
}

/** Пояснення під вибором папки, коли з нею щось не так; `null`, якщо все гаразд. */
fun ftpRootNote(root: FtpRoot, available: Boolean, writable: Boolean): UiText? = when {
    !available -> UiText.res(if (root == FtpRoot.Usb) R.string.settings_ftp_root_note_usb_missing else R.string.settings_ftp_root_note_unavailable)
    !writable -> UiText.res(
        if (root == FtpRoot.Usb) R.string.settings_ftp_root_note_usb_read_only else R.string.settings_ftp_root_note_read_only,
    )
    else -> null
}

/** Відбиток SHA-256 (32 байти `AB:CD:…`) у чотири рядки по 8 байтів, щоб влізти в праву колонку. */
fun fingerprintLines(fingerprint: String): List<String> = fingerprint.split(':').chunked(8).map { it.joinToString(":") }
