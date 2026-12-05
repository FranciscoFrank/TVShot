package com.tvshot.launcher.feature.player

import androidx.media3.common.PlaybackException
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
internal fun channelsLabel(channels: Int): String? = when {
    channels <= 0 -> null
    channels == 1 -> "1.0"
    channels == 2 -> "2.0"
    channels == 6 -> "5.1"
    channels == 8 -> "7.1"
    else -> "$channels к."
}

/** Рядок метаданих відео: `Відео · 1080p · HEVC · 5.1`; невідомі частини пропускаються. */
internal fun videoMeta(folder: String?, height: Int, videoMime: String?, channels: Int): String =
    listOfNotNull(
        folder?.takeIf { it.isNotBlank() },
        if (height > 0) "${height}p" else null,
        codecLabel(videoMime),
        channelsLabel(channels),
    ).joinToString(" · ")

/** Підпис доріжки: мова (українською), інакше `Доріжка N`. [number] з 1. */
internal fun trackLabel(language: String?, number: Int, displayLocale: Locale = Locale("uk")): String {
    val lang = language?.takeIf { it.isNotBlank() && it != "und" }
    val name = lang?.let { Locale(it).getDisplayLanguage(displayLocale) }?.takeIf { it.isNotBlank() && it != lang }
    return (name ?: "Доріжка $number").replaceFirstChar { it.uppercase(displayLocale) }
}

/** Значення пігулки «Звук»: `Українська · 5.1`. */
internal fun audioValue(label: String, channels: Int): String =
    listOfNotNull(label, channelsLabel(channels)).joinToString(" · ")

/** Індекс наступного варіанта по колу; для субтитрів позиція 0 = «вимк.». */
internal fun cycleIndex(current: Int, count: Int): Int = if (count <= 0) 0 else (current + 1) % count

/** Позиція нижче цього при «Попередній» перемотує на початок, а не до попереднього файлу. */
internal const val RESTART_THRESHOLD_MS = 5_000L

/** Дружнє повідомлення про помилку за кодом [PlaybackException]. */
internal fun playbackErrorMessage(errorCode: Int): String = when (errorCode) {
    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
        "Файл не знайдено. Можливо, накопичувач відʼєднано."
    PlaybackException.ERROR_CODE_IO_NO_PERMISSION ->
        "Немає доступу до файлу."
    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ->
        "Приставка не може декодувати цей формат відео."
    PlaybackException.ERROR_CODE_DECODING_FAILED ->
        "Помилка під час декодування. Файл може бути пошкоджений."
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED ->
        "Файл пошкоджений або неповний."
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED ->
        "Цей формат файлу не підтримується."
    PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
    PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED ->
        "Не вдалося запустити звук."
    else -> "Не вдалося відтворити файл."
}

/** `44,1 кГц`, `48 кГц`; невідома частота дає `null`. */
internal fun sampleRateLabel(hz: Int): String? {
    if (hz <= 0) return null
    val khz = hz / 1000.0
    val text = if (hz % 1000 == 0) (hz / 1000).toString() else "%.1f".format(Locale.ROOT, khz).replace('.', ',')
    return "$text кГц"
}

/** `FLAC · 44,1 кГц · 4 з 12`. */
internal fun audioTechMeta(codec: String, sampleRateHz: Int, number: Int, total: Int): String =
    listOfNotNull(codec.takeIf { it.isNotBlank() }, sampleRateLabel(sampleRateHz), "$number з $total").joinToString(" · ")

/** Підпис міні-плеєра: `Музика · FLAC`; кодек береться з першої частини [techMeta]. */
internal fun miniSubtitle(folder: String, techMeta: String): String =
    listOf(folder, techMeta.substringBefore(" · ")).filter { it.isNotBlank() }.joinToString(" · ")
