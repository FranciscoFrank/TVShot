package com.tvshot.launcher.feature.player

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.tvshot.launcher.core.data.image.decodeSampledBytes

/**
 * Вбудована обкладинка аудіофайлу (ID3 APIC, FLAC PICTURE тощо) під розмір [sizePx].
 * Блокуюча: викликати з `Dispatchers.IO`. Потоки http(s) не читаються: це мережевий запит.
 */
internal fun loadAudioCover(context: Context, path: String, sizePx: Int): Bitmap? {
    if (path.startsWith("http://") || path.startsWith("https://")) return null
    val r = MediaMetadataRetriever()
    return try {
        if (isUriSource(path)) r.setDataSource(context, Uri.parse(path)) else r.setDataSource(path)
        r.embeddedPicture?.let { decodeSampledBytes(it, sizePx, sizePx) }
    } catch (_: RuntimeException) {
        null
    } finally {
        r.release()
    }
}
