package com.tvshot.launcher.core.data.media

/** Файли одного типу в папці файлу, що відкривається, у порядку назв; [index] — відкритий файл. */
data class SiblingList(val entries: List<MediaEntry>, val index: Int)

/**
 * Сусіди для плейлиста чи гортання фото: файли типу [type] без непідтримуваних форматів,
 * впорядковані за назвою (як у браузері). Якщо [openedPath] у списку немає, [SiblingList.index] = 0.
 */
fun siblingsOfType(entries: List<MediaEntry>, type: MediaType, openedPath: String): SiblingList {
    val sorted = sortEntries(
        entries.filter { !it.isDirectory && it.type == type && !it.unsupported },
        EntrySort.NameAsc,
    )
    return SiblingList(sorted, sorted.indexOfFirst { it.path == openedPath }.coerceAtLeast(0))
}
