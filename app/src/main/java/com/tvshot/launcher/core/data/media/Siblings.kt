package com.tvshot.launcher.core.data.media

/** Файли одного типу в папці файлу, що відкривається, у порядку [sort]; [index] — відкритий файл. */
data class SiblingList(val entries: List<MediaEntry>, val index: Int)

/**
 * Сусіди для плейлиста чи гортання фото: файли типу [type] без непідтримуваних форматів,
 * у тому ж порядку, що й сітка браузера ([sort]). Якщо [openedPath] у списку немає, [SiblingList.index] = 0.
 */
fun siblingsOfType(
    entries: List<MediaEntry>,
    type: MediaType,
    openedPath: String,
    sort: EntrySort = EntrySort.NameAsc,
): SiblingList {
    val sorted = sortEntries(entries.filter { !it.isDirectory && it.type == type && !it.unsupported }, sort)
    return SiblingList(sorted, sorted.indexOfFirst { it.path == openedPath }.coerceAtLeast(0))
}
