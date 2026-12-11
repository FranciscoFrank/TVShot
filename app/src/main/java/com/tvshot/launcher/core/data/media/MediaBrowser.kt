package com.tvshot.launcher.core.data.media

import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Ліниве читання однієї папки за раз (без повного індексування) з LRU-кешем по папці.
 * Запис кешу чинний, поки збігається `lastModified` папки; при відмонтуванні томи скидаються
 * через [invalidateUnder]/[retainRoots].
 */
class MediaBrowser(
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    cacheFolders: Int = 16,
) {
    private class Cached(val mtime: Long, val entries: List<MediaEntry>)

    private val cache = object : LinkedHashMap<String, Cached>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Cached>?) = size > cacheFolders
    }
    private val skippedDirs = setOf("Android", "LOST.DIR", "System Volume Information", "\$RECYCLE.BIN")

    /** Вміст папки без сортування. Порожній список, якщо папка недоступна. */
    suspend fun list(dir: File): List<MediaEntry> = withContext(dispatcher) { listBlocking(dir) }

    internal fun listBlocking(dir: File): List<MediaEntry> {
        val key = dir.path
        val mtime = dir.lastModified()
        synchronized(cache) { cache[key] }?.let { if (it.mtime == mtime) return it.entries }
        val files = runCatching { dir.listFiles() }.getOrNull() ?: return emptyList()
        val entries = ArrayList<MediaEntry>(files.size)
        for (f in files) {
            val name = f.name
            if (name.startsWith(".")) continue
            val isDir = f.isDirectory
            if (isDir && name in skippedDirs) continue
            entries += MediaEntry(
                name = name,
                path = f.path,
                isDirectory = isDir,
                sizeBytes = if (isDir) 0L else f.length(),
                modifiedMs = f.lastModified(),
                type = if (isDir) MediaType.Other else MediaClassifier.classify(name),
                unsupported = !isDir && MediaClassifier.isUnsupported(name),
            )
        }
        synchronized(cache) { cache[key] = Cached(mtime, entries) }
        return entries
    }

    fun invalidate(dir: File) = synchronized(cache) { cache.remove(dir.path); Unit }

    /** Скидає кеш усіх папок усередині [root] (відмонтування тому). */
    fun invalidateUnder(root: File) = synchronized(cache) {
        val prefix = root.path
        cache.keys.toList()
            .filter { it == prefix || it.startsWith(prefix + File.separator) }
            .forEach { cache.remove(it) }
    }

    /** Лишає кеш лише для томів зі списку [roots]; решта відмонтована. */
    fun retainRoots(roots: Collection<File>) = synchronized(cache) {
        val paths = roots.map { it.path }
        cache.keys.toList()
            .filter { key -> paths.none { key == it || key.startsWith(it + File.separator) } }
            .forEach { cache.remove(it) }
    }
}
