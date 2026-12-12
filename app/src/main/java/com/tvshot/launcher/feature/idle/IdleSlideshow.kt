package com.tvshot.launcher.feature.idle

import android.graphics.Bitmap
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.tvshot.launcher.core.data.media.MediaBrowser
import com.tvshot.launcher.core.data.media.MediaType
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.feature.player.PhotoDecoder
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Кадр слайдшоу: [bitmap] ≤ 1080p; [image] — його обгортка для Compose. */
@Stable
class SlideshowFrame(internal val bitmap: Bitmap, val caption: String, val accent: Accent? = null) {
    val image: ImageBitmap = bitmap.asImageBitmap()
    val width: Int get() = bitmap.width
    val height: Int get() = bitmap.height
}

/**
 * Відео «Моєї заставки» (LN-12.17): грає без звуку до кінця, потім слайдшоу йде далі.
 * [loop] = це єдиний файл у папці, тож відео повторюється й не завершується. Шар відео
 * викликає [finish] на кінці (`true`) чи на помилці (`false`).
 */
@Stable
class VideoSlide(val path: String, val caption: String, val loop: Boolean) {
    private val done = CompletableDeferred<Boolean>()

    fun finish(played: Boolean) {
        done.complete(played)
    }

    internal suspend fun await(): Boolean = done.await()
}

/**
 * Слайдшоу заставки (LN-12.2, LN-12.7, LN-12.17). Одночасно живі не більше двох бітмапів: [current] і,
 * лише на час перехрестя, [previous]; наступне фото декодується (з IO) тільки після того, як
 * [previous] перероблено. Відео одне на раз ([video]): поки воно грає, бітмапи фото звільнені.
 * Опитувань немає: один `delay` на інтервал, корутина живе, поки екран заставки на STARTED
 * (викликач скасовує [run]).
 */
@Stable
class IdleSlideshow(private val browser: MediaBrowser) {
    var current by mutableStateOf<SlideshowFrame?>(null)
        private set
    var previous by mutableStateOf<SlideshowFrame?>(null)
        private set
    var video by mutableStateOf<VideoSlide?>(null)
        private set

    /** Підпис того, що зараз на екрані: фото поверх відео має перевагу. */
    val caption: String? get() = current?.caption ?: video?.caption

    /**
     * Показує фото папки [folder] по колу, кожне [intervalMs] мс. З [collection] (назва колекції під
     * акцент) порядок випадковий, а в підписі замість імені файлу стоїть ця назва.
     * [withVideos] = відео папки теж ідуть у чергу (лише «Моя заставка»).
     * [pickAccent] = для кожного фото підбирається акцент за його домінантним кольором (LN-12.9, IO), інакше [fallbackAccent].
     * [blurRadius] > 0 = розмиття кожного кадру з цим радіусом (LN-12.11, LN-12.14). Повертається, коли показувати
     * нічого (порожня папка чи всі файли не відкриваються); при скасуванні звільняє кадри.
     */
    suspend fun run(
        folder: String,
        intervalMs: Long,
        collection: String? = null,
        blurRadius: Int = 0,
        withVideos: Boolean = false,
        pickAccent: Boolean = false,
        fallbackAccent: Accent = Accent.Olive,
    ) {
        try {
            val entries = browser.list(File(folder))
            val sorted = if (withVideos) IdleSceneLogic.slides(entries) else IdleSceneLogic.photos(entries)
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
                val caption = IdleSceneLogic.caption(
                    captionLabel(entry.path, entry.name, collection, authors), index, list.size, stripExtension = collection == null,
                )
                index = IdleSceneLogic.nextIndex(index, list.size)
                if (entry.type == MediaType.Video) {
                    val slide = VideoSlide(entry.path, caption, loop = list.size == 1)
                    video = slide
                    // Фото, що було під відео, більше не видно: його бітмапи звільняються.
                    delay(CROSSFADE_RELEASE_MS)
                    releaseFrames()
                    if (slide.await()) {
                        failures = 0
                    } else {
                        video = null
                        if (++failures >= list.size) return
                    }
                    continue
                }
                var picked: Accent? = null
                val photo = withContext(Dispatchers.IO) {
                    PhotoDecoder.decode(entry.path)?.let {
                        // Колір береться з готового кадру до розмиття, яке його переробляє.
                        if (pickAccent) picked = IdleAccentPalette.pick(it.bitmap, fallbackAccent)
                        if (blurRadius > 0) IdleBlur.blurred(it.bitmap, blurRadius) else it.bitmap
                    }
                }
                if (photo == null) {
                    if (++failures >= list.size) return
                    continue
                }
                failures = 0
                show(SlideshowFrame(photo, caption, picked))
                delay(CROSSFADE_RELEASE_MS)
                // Фото вже накрило відео: плеєр звільняється.
                video = null
                retirePrevious()
                delay((intervalMs - CROSSFADE_RELEASE_MS).coerceAtLeast(0L))
            }
        } finally {
            release()
        }
    }

    /**
     * «Ілюстрації» (LN-12.8): кожна сцена малюється один раз у `RGB_565`-бітмап екрана й
     * показується як фото; живих кадрів не більше двох. Сцени змінюються з [intervalMs], без повторів поспіль.
     * Не повертається, поки не скасована.
     */
    suspend fun runScenes(palette: ScenePalette, dark: Boolean, intervalMs: Long) {
        try {
            val random = kotlin.random.Random(System.nanoTime())
            var scene: Int? = null
            while (true) {
                val idx = IdleScenes.next(scene, random)
                scene = idx
                val spec = IdleScenes.all[idx]
                val bmp = withContext(Dispatchers.Default) {
                    IdleSceneRenderer.render(spec, palette, SCENE_WIDTH, SCENE_HEIGHT, dark)
                }
                if (bmp == null) {
                    delay(intervalMs)
                    continue
                }
                show(SlideshowFrame(bmp, "Ілюстрація · ${spec.name} · ${idx + 1} / ${IdleScenes.all.size}"))
                delay(CROSSFADE_RELEASE_MS)
                retirePrevious()
                delay((intervalMs - CROSSFADE_RELEASE_MS).coerceAtLeast(0L))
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

    /** Знімає обидва кадри зі сцени (під відео) і переробляє їх, коли Compose їх уже не малює. */
    private suspend fun releaseFrames() {
        val a = previous
        val b = current
        previous = null
        current = null
        if (a == null && b == null) return
        delay(RECYCLE_DELAY_MS)
        a?.bitmap?.recycle()
        b?.bitmap?.recycle()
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
        video = null
        a?.bitmap?.recycle()
        b?.bitmap?.recycle()
    }

    companion object {
        /** Скільки триває перехрестя (альфа 0 → 1); після цього старий кадр знімається. */
        const val CROSSFADE_MS = 600
        private const val CROSSFADE_RELEASE_MS = CROSSFADE_MS + 100L
        private const val RECYCLE_DELAY_MS = 300L
        private const val SCENE_WIDTH = 1920
        private const val SCENE_HEIGHT = 1080
    }
}
