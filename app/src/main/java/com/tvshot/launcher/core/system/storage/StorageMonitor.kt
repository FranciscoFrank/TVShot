package com.tvshot.launcher.core.system.storage

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Environment
import androidx.core.content.ContextCompat
import com.tvshot.launcher.core.system.StorageReader
import java.io.File
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Список знімних томів на API 23 (без `StorageManager.getStorageVolumes`):
 * `getExternalFilesDirs` + `/proc/mounts`. Усі читання блокуючі, викликати з IO.
 */
class StorageMonitor(context: Context) {
    private val appContext = context.applicationContext

    /** Поточний знімок. Блокує потік (читає `/proc/mounts`, `StatFs`). */
    fun snapshot(): List<StorageVolume> {
        val mounts = runCatching { MountsParser.parse(File("/proc/mounts").readText()) }.getOrDefault(emptyList())
        val dirs: Array<File?> = runCatching { appContext.getExternalFilesDirs(null) }.getOrNull() ?: emptyArray()
        val filesRoots = dirs.drop(1).filterNotNull().mapNotNull {
            val removable = runCatching {
                Environment.isExternalStorageRemovable(it) && Environment.getExternalStorageState(it) == Environment.MEDIA_MOUNTED
            }.getOrDefault(false)
            if (removable) MountsParser.rootOfFilesDir(it, appContext.packageName) else null
        }
        return mergeRoots(mounts, filesRoots).mapNotNull { (root, kind) ->
            val stats = StorageReader.read(root) ?: return@mapNotNull null
            if (stats.totalBytes <= 0L) return@mapNotNull null
            StorageVolume(root.name, root, kind, label = null, totalBytes = stats.totalBytes, freeBytes = stats.freeBytes)
        }
    }

    /**
     * Поточний список і оновлення після MOUNTED/UNMOUNTED/EJECT/REMOVED. Ресивер живе лише поки
     * потік зібраний: збирати в `repeatOnLifecycle(STARTED)`.
     */
    fun volumes(): Flow<List<StorageVolume>> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                trySend(Unit)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_MEDIA_MOUNTED)
            addAction(Intent.ACTION_MEDIA_UNMOUNTED)
            addAction(Intent.ACTION_MEDIA_EJECT)
            addAction(Intent.ACTION_MEDIA_REMOVED)
            addAction(Intent.ACTION_MEDIA_BAD_REMOVAL)
            addDataScheme("file")
        }
        ContextCompat.registerReceiver(appContext, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        trySend(Unit)
        awaitClose { appContext.unregisterReceiver(receiver) }
    }.conflate().map { withContext(Dispatchers.IO) { snapshot() } }.flowOn(Dispatchers.Default)
}
