package com.tvshot.launcher.feature.media

import com.tvshot.launcher.core.i18n.UiText

/** Чиста логіка браузера медіа: фільтри, хлібні крихти, підписи (без UI). */

enum class MediaFilter(val label: String) {
    All("Усе"),
    Video("Відео"),
    Music("Музика"),
    Photo("Фото"),

    /** Усі файли, не лише медіа (LN-28.3). */
    Files("Файли"),
}

/** [File] — будь-який інший файл; видно лише з фільтром [MediaFilter.Files]. */
enum class MediaKind { Folder, Video, Audio, Photo, File }

enum class SortOrder(val label: String) {
    DateDesc("за датою ↓"),
    DateAsc("за датою ↑"),
    NameAsc("за назвою"),
    NameDesc("за назвою ↓"),
    SizeDesc("за розміром ↓"),
    SizeAsc("за розміром ↑");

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
        addAll(folders.map { UiText.Raw(it) })
        if (filter != MediaFilter.All) add(UiText.Raw(filter.label))
    }

/** Українська множина: 1 елемент, 2–4 елементи, 5+ і 11–14 елементів. */
internal fun pluralUk(n: Int, one: String, few: String, many: String): String {
    val m100 = n % 100
    val m10 = n % 10
    return when {
        m100 in 11..14 -> many
        m10 == 1 -> one
        m10 in 2..4 -> few
        else -> many
    }
}

/** `8 елементів · за датою ↓`. */
internal fun itemsSummary(count: Int, sort: SortOrder): String =
    "$count ${pluralUk(count, "елемент", "елементи", "елементів")} · ${sort.label}"

private const val KIB = 1024L

/** `32 ГБ`, `18,7 ГБ`, `412 МБ`, `3 КБ`, `12 Б`: десяткова кома, ціле без `,0`, від 100 без дробу. */
internal fun formatSize(bytes: Long): String {
    if (bytes < 0) return "—"
    val units = listOf("Б", "КБ", "МБ", "ГБ", "ТБ")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= KIB && unit < units.lastIndex) {
        value /= KIB
        unit++
    }
    if (unit == 0) return "${bytes} ${units[0]}"
    val tenths = Math.round(value * 10)
    val text = if (value >= 100 || tenths % 10 == 0L) {
        Math.round(value).toString()
    } else {
        "${tenths / 10},${tenths % 10}"
    }
    return "$text ${units[unit]}"
}

/** `32 ГБ · 18,7 ГБ вільно`. */
internal fun storageMeta(totalBytes: Long, freeBytes: Long): String =
    "${formatSize(totalBytes)} · ${formatSize(freeBytes)} вільно"

/** Частка зайнятого місця 0..1 для смужки джерела. */
internal fun usedFraction(totalBytes: Long, freeBytes: Long): Float =
    if (totalBytes <= 0L) 0f else ((totalBytes - freeBytes).toDouble() / totalBytes).toFloat().coerceIn(0f, 1f)
