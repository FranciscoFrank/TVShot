package com.tvshot.launcher.feature.media

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import com.tvshot.launcher.core.data.media.MediaClassifier
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Файловий менеджер (LN-28.3): чисті правила підпису й типу файлу. */
internal object FileOpenLogic {
    const val APK_MIME = "application/vnd.android.package-archive"

    private val dateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    /** Типи, яких може не знати `MimeTypeMap` старого Android. */
    private val known = mapOf(
        "apk" to APK_MIME,
        "pdf" to "application/pdf",
        "txt" to "text/plain",
        "log" to "text/plain",
        "srt" to "text/plain",
        "json" to "application/json",
        "zip" to "application/zip",
        "html" to "text/html",
        "htm" to "text/html",
    )

    fun isApk(name: String): Boolean = MediaClassifier.extension(name) == "apk"

    fun knownMime(name: String): String? = known[MediaClassifier.extension(name)]

    /** `12,4 МБ · 03.12.2026`; без дати, якщо файлова система її не дала. */
    fun fileMeta(sizeLabel: String, modifiedMs: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        if (modifiedMs <= 0L) sizeLabel
        else sizeLabel + " · " + Instant.ofEpochMilli(modifiedMs).atZone(zone).format(dateFormat)
}

/** Чим закінчилася спроба відкрити файл. */
internal enum class FileOpenResult { Opened, NoHandler, AdvancedOnly }

/**
 * Відкриває не-медіа файл застосунком системи (`ACTION_VIEW`), APK — системним встановлювачем.
 * Встановлення застосунків лише в «Розширеному» режимі: у «Простому» приставкою користуються всі.
 * На API 23 `file://` ще дозволений, `FileProvider` не потрібен.
 */
internal fun openExternalFile(context: Context, path: String, advanced: Boolean): FileOpenResult {
    val name = File(path).name
    if (FileOpenLogic.isApk(name) && !advanced) return FileOpenResult.AdvancedOnly
    val mime = FileOpenLogic.knownMime(name)
        ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(MediaClassifier.extension(name))
        ?: "*/*"
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(Uri.fromFile(File(path)), mime)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (intent.resolveActivity(context.packageManager) == null) return FileOpenResult.NoHandler
    return try {
        context.startActivity(intent)
        FileOpenResult.Opened
    } catch (_: ActivityNotFoundException) {
        FileOpenResult.NoHandler
    } catch (_: SecurityException) {
        FileOpenResult.NoHandler
    }
}
