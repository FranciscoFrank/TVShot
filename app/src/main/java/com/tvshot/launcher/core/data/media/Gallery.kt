package com.tvshot.launcher.core.data.media

import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/** Фото галереї з датою зйомки (EXIF, інакше дата файлу) у мс епохи. */
data class GalleryPhoto(val entry: MediaEntry, val takenMs: Long)

/** Група «Грудень 2026»: фото від нових до старих. */
data class GallerySection(val label: String, val photos: List<MediaEntry>)

/** Чиста логіка галереї «Усі фото» (LN-28.2): що обходити, як читати дату, як групувати. */
object GalleryLogic {
    /** Глибина обходу від кореня тому: DCIM/Camera/2026/… ще влазить, а безкінечні дерева ні. */
    const val MAX_DEPTH = 6
    /** Більше фото в пам'яті не тримаємо: сітка й так ледача, але індекс живе на час екрана. */
    const val MAX_PHOTOS = 3000

    private val months = listOf(
        "Січень", "Лютий", "Березень", "Квітень", "Травень", "Червень",
        "Липень", "Серпень", "Вересень", "Жовтень", "Листопад", "Грудень",
    )
    private val exifFormat = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")

    /** Службові й приховані папки, де фото користувача не буває (кеші застосунків, корзини). */
    fun skipDir(name: String): Boolean =
        name.startsWith(".") || name.equals("Android", ignoreCase = true) || name.equals("LOST.DIR", ignoreCase = true)

    /** `2026:12:03 18:41:07` → момент у [zone]; порожній чи битий рядок (`0000:00:00 …`) дає `null`. */
    fun parseExifDate(raw: String?, zone: ZoneId): Long? {
        val text = raw?.trim()?.takeIf { it.length >= 19 } ?: return null
        return try {
            LocalDateTime.parse(text.substring(0, 19), exifFormat).atZone(zone).toInstant().toEpochMilli()
        } catch (_: DateTimeParseException) {
            null
        }
    }

    fun monthLabel(year: Int, month: Int): String = "${months[month - 1]} $year"

    /** Групи за місяцем зйомки, від найновіших; усередині групи теж від нових до старих. */
    fun sections(photos: List<GalleryPhoto>, zone: ZoneId): List<GallerySection> =
        photos.sortedByDescending { it.takenMs }
            .groupBy { p -> Instant.ofEpochMilli(p.takenMs).atZone(zone).let { it.year * 100 + it.monthValue } }
            .map { (ym, list) -> GallerySection(monthLabel(ym / 100, ym % 100), list.map { it.entry }) }
}

/**
 * Обхід томів для галереї. Блокуючий: викликати з IO. Лише фото, що їх Android 6 декодує (без HEIC),
 * не глибше [GalleryLogic.MAX_DEPTH] і не більше [GalleryLogic.MAX_PHOTOS].
 */
object GalleryScanner {
    fun scan(roots: List<File>, zone: ZoneId = ZoneId.systemDefault()): List<GalleryPhoto> {
        val out = ArrayList<GalleryPhoto>()
        val queue = ArrayDeque<Pair<File, Int>>()
        roots.forEach { queue.add(it to 0) }
        while (queue.isNotEmpty() && out.size < GalleryLogic.MAX_PHOTOS) {
            val (dir, depth) = queue.removeFirst()
            val children = dir.listFiles() ?: continue
            for (f in children) {
                if (out.size >= GalleryLogic.MAX_PHOTOS) break
                if (f.isDirectory) {
                    if (depth < GalleryLogic.MAX_DEPTH && !GalleryLogic.skipDir(f.name)) queue.add(f to depth + 1)
                    continue
                }
                val name = f.name
                if (MediaClassifier.classify(name) != MediaType.Photo || MediaClassifier.isUnsupported(name)) continue
                val modified = f.lastModified()
                val entry = MediaEntry(name, f.path, false, f.length(), modified, MediaType.Photo)
                out += GalleryPhoto(entry, exifDate(f.path, zone) ?: modified)
            }
        }
        return out
    }

    private fun exifDate(path: String, zone: ZoneId): Long? = runCatching {
        val exif = ExifInterface(path)
        GalleryLogic.parseExifDate(exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL), zone)
            ?: GalleryLogic.parseExifDate(exif.getAttribute(ExifInterface.TAG_DATETIME), zone)
    }.getOrNull()
}

/**
 * Порядок фото галереї для переглядача: ◀/▶ ідуть по всій галереї, а не по папці одного фото.
 * Живе, поки відкрита галерея (очищає екран Медіа).
 */
object GalleryPlaylist {
    @Volatile
    var paths: List<String> = emptyList()
}
