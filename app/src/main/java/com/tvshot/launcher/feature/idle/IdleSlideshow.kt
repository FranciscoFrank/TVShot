package com.tvshot.launcher.feature.idle

import android.graphics.Bitmap
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.tvshot.launcher.core.data.media.MediaBrowser
import com.tvshot.launcher.feature.player.PhotoDecoder
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Кадр слайдшоу: [bitmap] ≤ 1080p; [image] — його обгортка для Compose. */
@Stable
class SlideshowFrame(internal val bitmap: Bitmap, val caption: String) {
    val image: ImageBitmap = bitmap.asImageBitmap()
    val width: Int get() = bitmap.width
    val height: Int get() = bitmap.height
}

/**
 * Слайдшоу заставки (LN-12.2, LN-12.7). Одночасно живі не більше двох бітмапів: [current] і,
 * лише на час перехрестя, [previous]; наступне фото декодується (з IO) тільки після того, як
 * [previous] перероблено. Опитувань немає: один `delay` на інтервал, корутина живе, поки екран
 * заставки на STARTED (викликач скасовує [run]).
 */
@Stable
class IdleSlideshow(private val browser: MediaBrowser) {
    var current by mutableStateOf<SlideshowFrame?>(null)
        private set
    var previous by mutableStateOf<SlideshowFrame?>(null)
        private set

    /**
     * Показує фото папки [folder] по колу, кожне [intervalMs] мс. З [collection] (назва колекції під
     * акцент) порядок випадковий, а в підписі замість імені файлу стоїть ця назва.
     * [blurRadius] > 0 = розмиття кожного кадру з цим радіусом (LN-12.11, LN-12.14). Повертається, коли показувати
     * нічого (порожня папка чи всі файли не декодуються); при скасуванні звільняє кадри.
     */
    suspend fun run(folder: String, intervalMs: Long, collection: String? = null, blurRadius: Int = 0) {
        try {
            val sorted = IdleSceneLogic.photos(browser.list(File(folder)))
            val list = if (collection != null) sorted.shuffled() else sorted
            val authors = if (collection != null) {
                withContext(Dispatchers.IO) { IdleCollections.credits(File(folder)) }
            } else {
                emptyMap()
            }
            if (list.isEmpty()) return
            var index = 0
            var failures = 0
            while (true) {
                val entry = list[index]
                val photo = withContext(Dispatchers.IO) {
                    PhotoDecoder.decode(entry.path)?.let { if (blurRadius > 0) IdleBlur.blurred(it.bitmap, blurRadius) else it.bitmap }
                }
                if (photo != null) {
                    failures = 0
                    show(SlideshowFrame(photo, IdleSceneLogic.caption(captionLabel(entry.path, entry.name, collection, authors), index, list.size, stripExtension = collection == null)))
                } else if (++failures >= list.size) {
                    return
                }
                index = IdleSceneLogic.nextIndex(index, list.size)
                if (photo != null) {
                    delay(CROSSFADE_RELEASE_MS)
                    retirePrevious()
                    delay((intervalMs - CROSSFADE_RELEASE_MS).coerceAtLeast(0L))
                }
            }
        } finally {
            release()
        }
    }

    private fun show(frame: SlideshowFrame) {
        previous = current
        current = frame
    }

    /** Знімає [previous] зі сцени й через мить переробляє, коли Compose уже не малює його. */
    private suspend fun retirePrevious() {
        val old = previous ?: return
        previous = null
        delay(RECYCLE_DELAY_MS)
        old.bitmap.recycle()
    }

    /** «Фото: Mathilde Ro · Unsplash» для колекції з відомим автором, інакше назва колекції чи файлу. */
    private fun captionLabel(path: String, name: String, collection: String?, authors: Map<String, String>): String {
        if (collection == null) return name
        val author = authors[File(path).nameWithoutExtension] ?: return collection
        return "Фото: $author · Unsplash"
    }

    fun release() {
        val a = previous
        val b = current
        previous = null
        current = null
        a?.bitmap?.recycle()
        b?.bitmap?.recycle()
    }

    companion object {
        /** Скільки триває перехрестя (альфа 0 → 1); після цього старий кадр знімається. */
        const val CROSSFADE_MS = 600
        private const val CROSSFADE_RELEASE_MS = CROSSFADE_MS + 100L
        private const val RECYCLE_DELAY_MS = 300L
    }
}
