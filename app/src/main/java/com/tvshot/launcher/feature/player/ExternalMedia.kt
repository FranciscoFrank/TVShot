package com.tvshot.launcher.feature.player

import com.tvshot.launcher.core.data.media.MediaClassifier
import com.tvshot.launcher.core.data.media.MediaType
import com.tvshot.launcher.core.i18n.UiText
import java.net.URLDecoder

/** Який плеєр відкриває зовнішній `VIEW` і з яким джерелом. */
sealed interface ExternalTarget {
    /** Файл-шлях (`file://`) або рядок URI (`content://`, `http(s)://`). */
    val source: String

    data class Video(override val source: String) : ExternalTarget
    data class Audio(override val source: String) : ExternalTarget
}

/**
 * Чиста логіка вибору плеєра для `ACTION_VIEW` з інших застосунків (LN-10.8): без Android-типів,
 * тож тестується юніт-тестами.
 */
object ExternalMedia {
    /**
     * [scheme] і [path] — з `Uri` (path лише для `file`), [uri] — повний рядок, [mime] — тип з intent.
     * `file://` стає звичайним шляхом: черга папки працює як у браузері медіа. `content://` і
     * `http(s)://` лишаються рядком URI з черги в один елемент. Невідомі схеми й типи дають `null`.
     */
    fun resolve(scheme: String?, path: String?, uri: String?, mime: String?): ExternalTarget? {
        val source = when (scheme?.lowercase()) {
            "file" -> path?.takeIf { it.isNotBlank() }
            "content", "http", "https" -> uri?.takeIf { it.isNotBlank() }
            else -> null
        } ?: return null
        val type = mimeType(mime) ?: nameType(source)
        return when (type) {
            MediaType.Video -> ExternalTarget.Video(source)
            MediaType.Music -> ExternalTarget.Audio(source)
            else -> null
        }
    }

    private fun mimeType(mime: String?): MediaType? {
        val m = mime?.substringBefore(';')?.trim()?.lowercase() ?: return null
        return when {
            m.startsWith("video/") -> MediaType.Video
            m.startsWith("audio/") -> MediaType.Music
            m == "application/ogg" || m == "application/x-flac" -> MediaType.Music
            m == "application/vnd.apple.mpegurl" || m == "application/x-mpegurl" || m == "application/dash+xml" -> MediaType.Video
            else -> null
        }
    }

    /** Запасний варіант для довільного типу й `octet-stream`: за розширенням у назві. */
    private fun nameType(source: String): MediaType =
        MediaClassifier.classify(sourceName(source))
}

/** `content://`, `http(s)://` тощо: усе, що не є абсолютним шляхом файла. */
internal fun isUriSource(source: String): Boolean = source.contains("://")

/** Назва для показу: останній сегмент шляху без параметрів, розкодований. */
internal fun sourceName(source: String): String {
    if (!isUriSource(source)) return source.replace('\\', '/').substringAfterLast('/')
    val last = source.substringBefore('#').substringBefore('?').trimEnd('/').substringAfterLast('/')
    return try {
        URLDecoder.decode(last.replace("+", "%2B"), "UTF-8")
    } catch (_: IllegalArgumentException) {
        last
    }
}

/** Підпис «папки» для потоку: хост `http(s)`; для `content://` порожньо. */
internal fun sourceFolderLabel(source: String): UiText {
    if (!isUriSource(source)) return folderLabelOf(source)
    val scheme = source.substringBefore("://").lowercase()
    if (scheme != "http" && scheme != "https") return UiText.Empty
    return UiText.Raw(source.substringAfter("://").substringBefore('/').substringBefore('?').substringAfter('@'))
}
