package com.tvshot.launcher.core.data.media

import java.security.MessageDigest

/** Чиста логіка мініатюр медіа (LN-9.4): ключі, вибір кадру, прибирання дискового кешу. */
object ThumbnailLogic {
    /** Ширина мініатюри в px макета: картка сітки з 4 колонок ≈ 330 dp, висота превʼю 140 dp. */
    const val WIDTH = 320
    const val HEIGHT = 180

    /** Ключ кешу: шлях + розмір + час зміни, тож змінений файл отримує нову мініатюру. */
    fun key(path: String, sizeBytes: Long, modifiedMs: Long): String {
        val digest = MessageDigest.getInstance("MD5").digest("$path|$sizeBytes|$modifiedMs".toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    /**
     * Мить кадру для превʼю відео, мкс: 10 % тривалості (перші кадри часто чорні), але не далі
     * за хвилину, щоб не шукати глибоко у великих файлах. Невідома тривалість — 3 с.
     */
    fun frameTimeUs(durationMs: Long): Long {
        if (durationMs <= 0) return FALLBACK_FRAME_MS * 1000
        return (durationMs / 10).coerceAtMost(MAX_FRAME_MS) * 1000
    }

    /** Файл дискового кешу для прибирання. */
    data class CachedFile(val name: String, val sizeBytes: Long, val lastUsedMs: Long)

    /**
     * Які файли видалити, щоб кеш вмістився в [capBytes]: найдавніше використані першими.
     */
    fun toEvict(files: List<CachedFile>, capBytes: Long): List<String> {
        var total = files.sumOf { it.sizeBytes }
        if (total <= capBytes) return emptyList()
        val out = ArrayList<String>()
        for (f in files.sortedBy { it.lastUsedMs }) {
            if (total <= capBytes) break
            out += f.name
            total -= f.sizeBytes
        }
        return out
    }

    private const val FALLBACK_FRAME_MS = 3_000L
    private const val MAX_FRAME_MS = 60_000L
}
