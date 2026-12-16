package com.tvshot.launcher.feature.player

import androidx.media3.common.PlaybackException
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import java.util.Locale

/** Підписи плеєра, що готуються з даних Media3 (чисті функції без залежності від Android). */

/** Назва для показу: ім'я файлу без розширення. */
internal fun titleFromFileName(name: String): String {
    val dot = name.lastIndexOf('.')
    return if (dot > 0) name.substring(0, dot) else name
}

/** Короткий підпис кодека за MIME: `video/hevc` → `HEVC`. Невідомий MIME дає `null`. */
internal fun codecLabel(mime: String?): String? = when (mime) {
    null -> null
    "video/hevc" -> "HEVC"
    "video/avc" -> "H.264"
    "video/x-vnd.on2.vp9" -> "VP9"
    "video/x-vnd.on2.vp8" -> "VP8"
    "video/av01" -> "AV1"
    "video/mp4v-es" -> "MPEG-4"
    "video/mpeg2" -> "MPEG-2"
    "video/mpeg" -> "MPEG-1"
    "video/wvc1", "video/x-ms-wmv" -> "VC-1"
    "audio/flac" -> "FLAC"
    "audio/mpeg" -> "MP3"
    "audio/mp4a-latm" -> "AAC"
    "audio/vorbis" -> "Vorbis"
    "audio/opus" -> "Opus"
    "audio/ac3" -> "AC-3"
    "audio/eac3" -> "E-AC-3"
    "audio/raw" -> "PCM"
    else -> null
}

/** `2.0`, `5.1`, `7.1`; невідома чи нульова кількість каналів дає `null`. */
internal fun channelsLabel(channels: Int): UiText? = when {
    channels <= 0 -> null
    channels == 1 -> UiText.Raw("1.0")
    channels == 2 -> UiText.Raw("2.0")
    channels == 6 -> UiText.Raw("5.1")
    channels == 8 -> UiText.Raw("7.1")
    else -> UiText.res(R.string.player_channels_other, channels)
}

/** З'єднує частини підпису через « · »; порожні й `null` пропускаються, нічого — `null`. */
internal fun joinMeta(vararg parts: UiText?): UiText? =
    parts.filterNotNull().filterNot { it is UiText.Raw && it.value.isBlank() }
        .reduceOrNull { acc, next -> UiText.res(R.string.player_meta_join, acc, next) }

/** Рядок метаданих відео: `Відео · 1080p · HEVC · 5.1`; невідомі частини пропускаються. */
internal fun videoMeta(folder: UiText?, height: Int, videoMime: String?, channels: Int): UiText =
    joinMeta(
        folder,
        if (height > 0) UiText.Raw("${height}p") else null,
        codecLabel(videoMime)?.let(UiText::Raw),
        channelsLabel(channels),
    ) ?: UiText.Empty

/**
 * Підпис доріжки: мова мовою інтерфейсу ([displayLocale]), інакше `Доріжка N`. [number] з 1.
 * Назва мови береться з даних доріжки в момент події, тож мова інтерфейсу — та, що була тоді.
 */
internal fun trackLabel(language: String?, number: Int, displayLocale: Locale): UiText {
    val lang = language?.takeIf { it.isNotBlank() && it != "und" }
    val name = lang?.let { Locale(it).getDisplayLanguage(displayLocale) }?.takeIf { it.isNotBlank() && it != lang }
    return if (name != null) UiText.Raw(name.replaceFirstChar { it.uppercase(displayLocale) })
    else UiText.res(R.string.player_track_fallback, number)
}

/** Значення пігулки «Звук»: `Українська · 5.1`. */
internal fun audioValue(label: UiText, channels: Int): UiText =
    joinMeta(label, channelsLabel(channels)) ?: label

/** Індекс наступного варіанта по колу; для субтитрів позиція 0 = «вимк.». */
internal fun cycleIndex(current: Int, count: Int): Int = if (count <= 0) 0 else (current + 1) % count

/** Позиція нижче цього при «Попередній» перемотує на початок, а не до попереднього файлу. */
internal const val RESTART_THRESHOLD_MS = 5_000L

/** Дружнє повідомлення про помилку за кодом [PlaybackException]. */
internal fun playbackErrorMessage(errorCode: Int): UiText = UiText.res(
    when (errorCode) {
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> R.string.player_error_file_not_found
        PlaybackException.ERROR_CODE_IO_NO_PERMISSION -> R.string.player_error_no_access
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED -> R.string.player_error_cannot_decode
        PlaybackException.ERROR_CODE_DECODING_FAILED -> R.string.player_error_decoding
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED -> R.string.player_error_corrupt
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
        PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED -> R.string.player_error_unsupported
        PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
        PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED -> R.string.player_error_audio
        else -> R.string.player_error_generic
    },
)

/** `44,1 кГц`, `48 кГц`; невідома частота дає `null`. */
internal fun sampleRateLabel(hz: Int): UiText? = when {
    hz <= 0 -> null
    hz % 1000 == 0 -> UiText.res(R.string.player_sample_rate_whole, hz / 1000)
    else -> UiText.res(R.string.player_sample_rate_tenths, hz / 1000.0)
}

/** `FLAC · 44,1 кГц · 4 з 12`. */
internal fun audioTechMeta(codec: String, sampleRateHz: Int, number: Int, total: Int): UiText =
    joinMeta(
        codec.takeIf { it.isNotBlank() }?.let(UiText::Raw),
        sampleRateLabel(sampleRateHz),
        UiText.res(R.string.player_track_number, number, total),
    )!!

/** Підпис міні-плеєра: `Музика · FLAC`; кодек — перша частина підпису треку. */
internal fun miniSubtitle(folder: UiText, codec: String): UiText =
    joinMeta(folder, codec.takeIf { it.isNotBlank() }?.let(UiText::Raw)) ?: UiText.Empty
