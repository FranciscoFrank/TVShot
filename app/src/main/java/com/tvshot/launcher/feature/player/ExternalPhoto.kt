package com.tvshot.launcher.feature.player

import java.util.Locale

/** Що робити із зовнішнім `VIEW` для зображення (LN-10.10). */
sealed interface ExternalPhoto {
    /** `file://`: звичайний шлях, ◀/▶ гортають фото тієї ж папки. */
    data class File(val path: String) : ExternalPhoto

    /** `content://`: потік копіюється в кеш, гортання немає. */
    data class Content(val uri: String) : ExternalPhoto

    /** HEIC/HEIF: Android 6 не декодує, показуємо повідомлення. */
    data object Unsupported : ExternalPhoto
}

/** Чиста логіка вибору для `ACTION_VIEW` зображень (без Android-типів, тестується юніт-тестами). */
object ExternalPhotos {
    private val heic = setOf("heic", "heif")
    private val known = setOf("jpg", "jpeg", "png", "gif", "bmp", "webp")

    /** [path] — лише для `file`, [uri] — повний рядок, [mime] — тип з intent. Невідоме дає `null`. */
    fun resolve(scheme: String?, path: String?, uri: String?, mime: String?): ExternalPhoto? {
        val file = scheme.equals("file", ignoreCase = true)
        val content = scheme.equals("content", ignoreCase = true)
        val source = (if (file) path else if (content) uri else null)?.takeIf { it.isNotBlank() } ?: return null
        val m = mime?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val ext = extensionOf(source)
        if (m == "image/heic" || m == "image/heif" || ext in heic) return ExternalPhoto.Unsupported
        val image = m.startsWith("image/") || (ext in known && (m.isEmpty() || m == "application/octet-stream"))
        if (!image) return null
        return if (file) ExternalPhoto.File(source) else ExternalPhoto.Content(source)
    }

    private fun extensionOf(source: String): String =
        sourceName(source).substringAfterLast('.', "").lowercase(Locale.ROOT)
}
