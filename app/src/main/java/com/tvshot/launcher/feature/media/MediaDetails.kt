package com.tvshot.launcher.feature.media

import android.graphics.BitmapFactory
import android.media.MediaExtractor
import android.media.MediaMetadataRetriever
import android.media.MediaFormat
import android.util.LruCache
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.feature.player.codecLabel
import com.tvshot.launcher.feature.player.formatTrackLength
import com.tvshot.launcher.feature.player.sampleRateLabel
import java.util.Collections
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext

/** Підпис картки з метаданих (LN-9.5). Чиста логіка, без Android. */
internal object MediaDetailsFormat {
    /** `1920×1080 · H.264 · 1:02:03`; невідомі частини пропускаються, порожнє = `null`. */
    fun video(width: Int, height: Int, codec: String?, durationMs: Long): UiText? =
        join(resolution(width, height), codec?.let(UiText::Raw), duration(durationMs))

    /** `3:45 · MP3 · 44,1 кГц`. */
    fun audio(codec: String?, sampleRateHz: Int, durationMs: Long): UiText? =
        join(duration(durationMs), codec?.let(UiText::Raw), sampleRateLabel(sampleRateHz))

    /** `4000×3000 · 2,4 МБ`. */
    fun photo(width: Int, height: Int, sizeLabel: UiText?): UiText? = join(resolution(width, height), sizeLabel)

    fun resolution(width: Int, height: Int): UiText? =
        if (width > 0 && height > 0) UiText.Raw("$width×$height") else null

    private fun duration(ms: Long): UiText? = if (ms > 0) UiText.Raw(formatTrackLength(ms)) else null

    private fun join(vararg parts: UiText?): UiText? {
        val shown = parts.filterNotNull().filterNot { it is UiText.Raw && it.value.isBlank() }
        return when (shown.size) {
            0 -> null
            1 -> shown[0]
            2 -> UiText.res(R.string.media_meta_join2, shown[0], shown[1])
            else -> UiText.res(R.string.media_meta_join3, shown[0], shown[1], shown[2])
        }
    }
}

/**
 * Метадані карток Медіа: роздільна здатність, кодек, тривалість (LN-9.5). Читаються лише для
 * видимих карток (`MediaExtractor` чи межі зображення, без декодування), не більше двох файлів
 * одночасно. Кеш підписів (UiText, мову обирає показ) на весь процес: ~[MAX_ENTRIES] коротких рядків, це десятки КБ.
 */
internal object MediaDetails {
    private const val MAX_ENTRIES = 1000
    private val memory = LruCache<String, UiText>(MAX_ENTRIES)
    private val failed: MutableSet<String> = Collections.synchronizedSet(HashSet())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val reader = Dispatchers.IO.limitedParallelism(2)

    fun cached(path: String): UiText? = memory.get(path)

    suspend fun load(path: String, kind: MediaKind, sizeLabel: UiText): UiText? {
        if (kind == MediaKind.Folder || kind == MediaKind.File || path in failed) return null
        memory.get(path)?.let { return it }
        return withContext(reader) {
            memory.get(path) ?: runCatching { read(path, kind, sizeLabel) }.getOrNull().also { text ->
                if (text != null) memory.put(path, text) else failed += path
            }
        }
    }

    private fun read(path: String, kind: MediaKind, sizeLabel: UiText): UiText? = when (kind) {
        MediaKind.Photo -> {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            MediaDetailsFormat.photo(bounds.outWidth, bounds.outHeight, sizeLabel)
        }
        MediaKind.Video, MediaKind.Audio -> extract(path, kind)
        MediaKind.Folder, MediaKind.File -> null
    }

    /**
     * Розмір і тривалість з `MediaMetadataRetriever` (на приставці він надійний, ним же беруться
     * мініатюри). Кодек і частота з `MediaExtractor` лише за можливості: Amlogic-екстрактор
     * відкриває не кожен файл, тоді в підписі просто немає кодека.
     */
    private fun extract(path: String, kind: MediaKind): UiText? {
        val r = MediaMetadataRetriever()
        val durationMs: Long
        val width: Int
        val height: Int
        val containerMime: String?
        try {
            r.setDataSource(path)
            durationMs = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            width = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            height = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            containerMime = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
        } finally {
            r.release()
        }
        val prefix = if (kind == MediaKind.Video) "video/" else "audio/"
        val track = runCatching { trackFormat(path, prefix) }.getOrNull()
        val codec = codecLabel(track?.getString(MediaFormat.KEY_MIME))
        return if (kind == MediaKind.Video) {
            MediaDetailsFormat.video(width, height, codec, durationMs)
        } else {
            MediaDetailsFormat.audio(codec ?: codecLabel(containerMime), track?.intOr(MediaFormat.KEY_SAMPLE_RATE) ?: 0, durationMs)
        }
    }

    /** Перша доріжка з MIME, що починається з [prefix]. */
    private fun trackFormat(path: String, prefix: String): MediaFormat? {
        val ex = MediaExtractor()
        try {
            ex.setDataSource(path)
            for (i in 0 until ex.trackCount) {
                val f = ex.getTrackFormat(i)
                if (f.getString(MediaFormat.KEY_MIME).orEmpty().startsWith(prefix)) return f
            }
            return null
        } finally {
            ex.release()
        }
    }

    private fun MediaFormat.intOr(key: String): Int =
        if (containsKey(key)) runCatching { getInteger(key) }.getOrDefault(0) else 0
}
