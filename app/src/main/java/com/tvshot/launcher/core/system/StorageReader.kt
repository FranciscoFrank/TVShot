package com.tvshot.launcher.core.system

import android.os.StatFs
import java.io.File

/** Вільне й загальне місце розділу в байтах. */
data class StorageStats(val freeBytes: Long, val totalBytes: Long)

/** Обгортка над `StatFs`. Повертає `null`, якщо шлях недоступний. */
object StorageReader {

    fun read(path: File): StorageStats? = try {
        val stat = StatFs(path.path)
        StorageStats(freeBytes = stat.availableBytes, totalBytes = stat.totalBytes)
    } catch (e: IllegalArgumentException) {
        null
    }
}
