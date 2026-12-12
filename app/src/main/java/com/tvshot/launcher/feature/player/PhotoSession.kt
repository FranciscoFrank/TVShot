package com.tvshot.launcher.feature.player

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tvshot.launcher.core.data.media.EntrySort
import com.tvshot.launcher.core.data.media.MediaBrowser
import com.tvshot.launcher.core.data.media.MediaEntry
import com.tvshot.launcher.core.data.media.MediaType
import com.tvshot.launcher.core.data.media.siblingsOfType
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Пауза перед декодуванням, щоб швидке гортання не декодувало кожен проміжний кадр. */
private const val DecodeDebounceMs = 120L
/** Скільки старий кадр лишається живим після заміни, щоб Compose встиг намалювати новий. */
private const val RecycleDelayMs = 300L

/**
 * Фото папки для переглядача: список сусідів, поточний кадр і один попередньо декодований
 * сусід у напрямку гортання. У пам'яті не більше двох бітмапів; виведені з обігу
 * переробляються одразу ([Bitmap.recycle]), поточний, що змінився, із запізненням.
 */
@Stable
internal class PhotoSession(
    private val browser: MediaBrowser,
    private val scope: CoroutineScope,
    private val openedPath: String,
    private val sort: EntrySort = EntrySort.NameAsc,
    /** Готовий порядок фото (галерея «Усі фото»); `null` — сусіди з папки. */
    private val playlist: List<String>? = null,
) {
    var entries by mutableStateOf<List<MediaEntry>>(emptyList())
        private set
    var index by mutableIntStateOf(0)
        private set
    /** Поточний кадр; `null` поки вантажиться або після помилки. */
    var image by mutableStateOf<DecodedPhoto?>(null)
        private set
    var failed by mutableStateOf(false)
        private set
    var quarterTurns by mutableIntStateOf(0)
        private set

    private var prefetched: Pair<Int, DecodedPhoto>? = null
    private var job: Job? = null

    suspend fun load() {
        val ordered = playlist?.takeIf { openedPath in it }
        if (ordered != null) {
            entries = ordered.map { MediaEntry(File(it).name, it, false, 0, 0, MediaType.Photo) }
            show(ordered.indexOf(openedPath), 1, immediate = true)
            return
        }
        val file = File(openedPath)
        val list = siblingsOfType(file.parentFile?.let { browser.list(it) }.orEmpty(), MediaType.Photo, openedPath, sort)
        entries = list.entries.ifEmpty { listOf(MediaEntry(file.name, openedPath, false, file.length(), 0, MediaType.Photo)) }
        show(list.index, 1, immediate = true)
    }

    /** Показує фото [target]; [direction] ±1 визначає, якого сусіда декодувати наперед. */
    fun show(target: Int, direction: Int = 1, immediate: Boolean = false) {
        val list = entries
        if (list.isEmpty()) return
        val i = wrapIndex(target, 0, list.size)
        if (i == index && (image != null || job?.isActive == true) && !immediate) return
        job?.cancel()
        index = i
        quarterTurns = 0
        failed = false
        job = scope.launch {
            val ready = prefetched?.takeIf { it.first == i }?.second
            if (ready == null) {
                prefetched?.second?.bitmap?.recycle()
                prefetched = null
                if (!immediate) delay(DecodeDebounceMs)
            } else {
                prefetched = null
            }
            val old = image
            val photo = ready ?: withContext(Dispatchers.IO) { PhotoDecoder.decode(list[i].path) }
            image = photo
            failed = photo == null
            if (old != null && old !== photo) {
                launch { delay(RecycleDelayMs); old.bitmap.recycle() }
            }
            val n = wrapIndex(i, direction, list.size)
            if (photo != null && n != i) {
                val next = withContext(Dispatchers.IO) { PhotoDecoder.decode(list[n].path) }
                if (next != null) prefetched = n to next
            }
        }
    }

    fun step(delta: Int) = show(index + delta, if (delta < 0) -1 else 1)

    fun rotate() {
        quarterTurns = (quarterTurns + 1) % 4
    }

    /** Звільняє бітмапи, коли екран закрито. */
    fun release() {
        job?.cancel()
        prefetched?.second?.bitmap?.recycle()
        prefetched = null
        image = null
    }
}
