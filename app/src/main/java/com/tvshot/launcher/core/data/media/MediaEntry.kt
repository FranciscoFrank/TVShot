package com.tvshot.launcher.core.data.media

import java.util.Locale

enum class MediaType { Video, Music, Photo, Other }

/** Запис папки. [unsupported] = формат, який Android 6 не відтворює (HEIC, §7). */
data class MediaEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val modifiedMs: Long,
    val type: MediaType,
    val unsupported: Boolean = false,
)

object MediaClassifier {
    private val video = setOf("mp4", "mkv", "avi", "mov", "ts", "m2ts", "mts", "webm", "wmv", "flv", "mpg", "mpeg", "m4v", "3gp", "vob", "iso")
    private val music = setOf("mp3", "flac", "wav", "aac", "m4a", "ogg", "oga", "opus", "wma", "ape", "alac")
    private val photo = setOf("jpg", "jpeg", "png", "gif", "bmp", "webp", "heic", "heif")
    private val unsupportedExt = setOf("heic", "heif")

    fun extension(name: String): String =
        name.substringAfterLast('.', "").lowercase(Locale.ROOT)

    fun classify(name: String): MediaType {
        val ext = extension(name)
        return when (ext) {
            in video -> MediaType.Video
            in music -> MediaType.Music
            in photo -> MediaType.Photo
            else -> MediaType.Other
        }
    }

    fun isUnsupported(name: String): Boolean = extension(name) in unsupportedExt
}
