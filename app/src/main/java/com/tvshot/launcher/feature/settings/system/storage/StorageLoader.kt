package com.tvshot.launcher.feature.settings.system.storage

import android.content.Context
import android.os.Environment
import com.tvshot.launcher.core.system.StorageReader
import com.tvshot.launcher.core.system.StorageStats
import com.tvshot.launcher.core.system.storage.LargeFileScanner
import com.tvshot.launcher.core.system.storage.ScanResult

/** Читання для сторінки «Сховище». Усе блокує потік: викликати лише з IO. */
internal object StorageLoader {

    /** Розділ `/data`: це і є «пам'ять приставки» (`/storage/emulated` лежить на ньому ж). */
    fun internalStats(): StorageStats? = StorageReader.read(Environment.getDataDirectory())

    /** Усі пакети з назвою й ознакою «APK лежить у `/data`» (код системних застосунків на `/system`). */
    fun packages(context: Context): List<StoragePackage> {
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        return pm.getInstalledApplications(0).map { ai ->
            StoragePackage(
                packageName = ai.packageName,
                label = runCatching { pm.getApplicationLabel(ai).toString() }.getOrDefault(ai.packageName),
                codeOnData = ai.sourceDir?.startsWith("/data/") == true,
            )
        }
    }

    /** Обхід користувацької пам'яті (без `Android/`) із жорсткими межами за часом і кількістю файлів. */
    fun scanMedia(): ScanResult = LargeFileScanner.scan(Environment.getExternalStorageDirectory())
}
