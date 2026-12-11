package com.tvshot.launcher.core.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.media.MediaMetadataRetriever
import android.util.LruCache
import com.tvshot.launcher.core.data.image.decodeSampled
import java.io.File
import java.io.FileOutputStream
import java.util.Collections
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext

/**
 * Мініатюри карток медіа (LN-9.4): фото, кадр відео, обкладинка музики.
 *
 * Живе стільки, скільки екран Медіа: кеш у пам'яті ≤ [MEMORY_BYTES] звільняється разом з ним
 * ([clear]). На диску — JPEG у `cacheDir/thumbs` до [DISK_BYTES], тож повторний вхід у папку не
 * декодує файли заново. Декодування з IO, не більше двох одночасно (слабкий CPU приставки).
 * Бітмапи не перероблюються вручну: картка може ще малювати витіснений з кешу.
 */
class MediaThumbnails(context: Context) {
    private val dir = File(context.cacheDir, DIR)
    private val failed: MutableSet<String> = Collections.synchronizedSet(HashSet())
    private val memory = object : LruCache<String, Bitmap>(MEMORY_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    @Volatile private var writes = 0

    /** Мініатюра з кешу без декодування (для першого кадру картки). */
    fun cached(path: String): Bitmap? = memory.get(path)

    /** Мініатюра файлу [path] типу [type] або `null` (папка, формат без превʼю, помилка). */
    suspend fun load(path: String, type: MediaType): Bitmap? {
        if (type == MediaType.Other || path in failed) return null
        memory.get(path)?.let { return it }
        return withContext(decoder) {
            memory.get(path) ?: produce(path, type).also { bmp ->
                if (bmp != null) memory.put(path, bmp) else failed += path
            }
        }
    }

    /** Звільнити пам'ять: екран Медіа закрито. Дисковий кеш лишається. */
    fun clear() {
        memory.evictAll()
        failed.clear()
    }

    private fun produce(path: String, type: MediaType): Bitmap? {
        val file = File(path)
        if (!file.isFile) return null
        val key = ThumbnailLogic.key(path, file.length(), file.lastModified())
        val cachedFile = File(dir, "$key.jpg")
        if (cachedFile.isFile) {
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
            val bmp = runCatching { BitmapFactory.decodeFile(cachedFile.path, opts) }.getOrNull()
            if (bmp != null) {
                cachedFile.setLastModified(System.currentTimeMillis())
                return bmp
            }
        }
        val raw = runCatching { decode(path, type) }.getOrNull() ?: return null
        val thumb = fit(raw)
        save(thumb, cachedFile)
        return thumb
    }

    private fun decode(path: String, type: MediaType): Bitmap? = when (type) {
        MediaType.Photo -> decodeSampled(path, ThumbnailLogic.WIDTH, ThumbnailLogic.HEIGHT)
        MediaType.Video -> retrieve(path) { r ->
            val duration = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            r.getFrameAtTime(ThumbnailLogic.frameTimeUs(duration), MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        }
        MediaType.Music -> retrieve(path) { r ->
            r.embeddedPicture?.let { bytes ->
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = com.tvshot.launcher.core.data.image.calculateInSampleSize(
                        bounds.outWidth, bounds.outHeight, ThumbnailLogic.WIDTH, ThumbnailLogic.HEIGHT,
                    )
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            }
        }
        MediaType.Other -> null
    }

    private inline fun retrieve(path: String, block: (MediaMetadataRetriever) -> Bitmap?): Bitmap? {
        val r = MediaMetadataRetriever()
        return try {
            r.setDataSource(path)
            block(r)
        } finally {
            r.release()
        }
    }

    /** Обрізати по центру під 16:9 і зменшити до [ThumbnailLogic.WIDTH]×[ThumbnailLogic.HEIGHT] у RGB_565. */
    private fun fit(src: Bitmap): Bitmap {
        val w = ThumbnailLogic.WIDTH
        val h = ThumbnailLogic.HEIGHT
        val srcRatio = src.width.toFloat() / src.height
        val dstRatio = w.toFloat() / h
        val crop = if (srcRatio > dstRatio) {
            val cw = (src.height * dstRatio).toInt()
            Rect((src.width - cw) / 2, 0, (src.width + cw) / 2, src.height)
        } else {
            val ch = (src.width / dstRatio).toInt()
            Rect(0, (src.height - ch) / 2, src.width, (src.height + ch) / 2)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
        Canvas(out).drawBitmap(src, crop, Rect(0, 0, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
        src.recycle()
        return out
    }

    private fun save(bmp: Bitmap, target: File) {
        runCatching {
            if (!dir.isDirectory) dir.mkdirs()
            val tmp = File(dir, target.name + ".tmp")
            FileOutputStream(tmp).use { bmp.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
            tmp.renameTo(target)
        }
        if (++writes % TRIM_EVERY == 0) trimDisk()
    }

    private fun trimDisk() {
        val files = dir.listFiles() ?: return
        val evict = ThumbnailLogic.toEvict(
            files.map { ThumbnailLogic.CachedFile(it.name, it.length(), it.lastModified()) },
            DISK_BYTES,
        )
        for (name in evict) File(dir, name).delete()
    }

    companion object {
        private const val DIR = "thumbs"
        private const val MEMORY_BYTES = 4 * 1024 * 1024
        private const val DISK_BYTES = 40L * 1024 * 1024
        private const val JPEG_QUALITY = 82
        private const val TRIM_EVERY = 20

        @OptIn(ExperimentalCoroutinesApi::class)
        private val decoder = Dispatchers.IO.limitedParallelism(2)
    }
}
