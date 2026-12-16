package com.tvshot.launcher.feature.media

import androidx.annotation.StringRes
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText

/** Чиста логіка браузера медіа: фільтри, хлібні крихти, підписи (без UI). */

enum class MediaFilter(@StringRes val label: Int) {
    All(R.string.media_filter_all),
    Video(R.string.media_filter_video),
    Music(R.string.media_filter_music),
    Photo(R.string.media_filter_photo),

    /** Усі файли, не лише медіа (LN-28.3). */
    Files(R.string.media_filter_files),
}

/** [File] — будь-який інший файл; видно лише з фільтром [MediaFilter.Files]. */
enum class MediaKind { Folder, Video, Audio, Photo, File }

enum class SortOrder(@StringRes val label: Int) {
    DateDesc(R.string.media_sort_date_desc),
    DateAsc(R.string.media_sort_date_asc),
    NameAsc(R.string.media_sort_name_asc),
    NameDesc(R.string.media_sort_name_desc),
    SizeDesc(R.string.media_sort_size_desc),
    SizeAsc(R.string.media_sort_size_asc);

    /** Наступний порядок по колу (чип сортування). */
    fun next(): SortOrder = entries[(ordinal + 1) % entries.size]
}

/** Чи показувати елемент для фільтра. Папки видно завжди, щоб можна було заходити глибше. */
internal fun MediaFilter.accepts(kind: MediaKind): Boolean = when (this) {
    MediaFilter.All -> kind != MediaKind.File
    MediaFilter.Files -> true
    MediaFilter.Video -> kind == MediaKind.Folder || kind == MediaKind.Video
    MediaFilter.Music -> kind == MediaKind.Folder || kind == MediaKind.Audio
    MediaFilter.Photo -> kind == MediaKind.Folder || kind == MediaKind.Photo
}

internal fun filterItems(items: List<MediaItem>, filter: MediaFilter): List<MediaItem> =
    if (filter == MediaFilter.Files) items else items.filter { filter.accepts(it.kind) }

/** `USB › Фільми › Відео`: корінь, вкладені папки, а для фільтра не «Усе» ще й його назва. */
internal fun buildBreadcrumbs(root: UiText, folders: List<String>, filter: MediaFilter): List<UiText> =
    buildList {
        add(root)
        folders.mapTo(this) { UiText.Raw(it) }
        if (filter != MediaFilter.All) add(UiText.res(filter.label))
    }

/** `8 елементів · за датою ↓`. */
internal fun itemsSummary(count: Int, sort: SortOrder): UiText =
    UiText.res(R.string.media_summary, UiText.plural(R.plurals.media_item_count, count), UiText.res(sort.label))

private const val KIB = 1024L

/** Число й одиниця виміру: ціла частина, десята (або -1) та індекс одиниці. */
private class SizeParts(val whole: Int, val tenth: Int, val unit: Int)

private fun sizeParts(bytes: Long): SizeParts {
    var value = bytes.toDouble()
    var unit = 0
    while (value >= KIB && unit < SizeUnitRes.lastIndex) {
        value /= KIB
        unit++
    }
    if (unit == 0) return SizeParts(bytes.toInt(), -1, 0)
    val tenths = Math.round(value * 10)
    return if (value >= 100 || tenths % 10 == 0L) {
        SizeParts(Math.round(value).toInt(), -1, unit)
    } else {
        SizeParts((tenths / 10).toInt(), (tenths % 10).toInt(), unit)
    }
}

private val SizeUnitRes = intArrayOf(
    R.string.media_unit_b,
    R.string.media_unit_kb,
    R.string.media_unit_mb,
    R.string.media_unit_gb,
    R.string.media_unit_tb,
)

/** `32 ГБ`, `18,7 ГБ`, `412 МБ`, `3 КБ`, `12 Б`: десяткова кома, ціле без `,0`, від 100 без дробу. */
internal fun sizeText(bytes: Long): UiText {
    if (bytes < 0) return UiText.Raw("—")
    val p = sizeParts(bytes)
    val unit = UiText.res(SizeUnitRes[p.unit])
    return if (p.tenth < 0) UiText.res(R.string.media_size_whole, p.whole, unit)
    else UiText.res(R.string.media_size_tenths, p.whole, p.tenth, unit)
}

/** Лише число розміру без одиниці («18,7»), для «2,3 з 4,6 ГБ вільно». */
internal fun sizeNumberText(bytes: Long): UiText {
    if (bytes < 0) return UiText.Raw("—")
    val p = sizeParts(bytes)
    return if (p.tenth < 0) UiText.Raw(p.whole.toString())
    else UiText.res(R.string.media_size_number_tenths, p.whole, p.tenth)
}

/** Індекс одиниці (Б, КБ, МБ…), у якій [sizeText] покаже [bytes]. */
internal fun sizeUnitIndex(bytes: Long): Int = sizeParts(bytes.coerceAtLeast(0)).unit

/** `32 ГБ · 18,7 ГБ вільно`. */
internal fun storageMeta(totalBytes: Long, freeBytes: Long): UiText =
    UiText.res(R.string.media_storage_meta, sizeText(totalBytes), sizeText(freeBytes))

/** Частка зайнятого місця 0..1 для смужки джерела. */
internal fun usedFraction(totalBytes: Long, freeBytes: Long): Float =
    if (totalBytes <= 0L) 0f else ((totalBytes - freeBytes).toDouble() / totalBytes).toFloat().coerceIn(0f, 1f)
