package com.tvshot.launcher.core.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Environment
import androidx.core.content.ContextCompat
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Змонтований знімний накопичувач; [totalBytes] = 0, якщо розмір невідомий. */
data class UsbVolume(val totalBytes: Long)

/** Розмір для чипа: «32 ГБ» (десяткові одиниці, як на накопичувачах); `null` якщо невідомо. */
fun formatVolumeSize(totalBytes: Long): String? = when {
    totalBytes <= 0 -> null
    totalBytes >= 1_000_000_000L -> "${Math.round(totalBytes / 1e9)} ГБ"
    else -> "${Math.round(totalBytes / 1e6)} МБ"
}

/**
 * Проста версія (повний StorageMonitor буде в LN-8): початкова перевірка через
 * `getExternalFilesDirs` + broadcast-и MEDIA_MOUNTED/UNMOUNTED/EJECT, лише між [start] і [stop].
 */
class UsbMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _volume = MutableStateFlow<UsbVolume?>(null)
    val volume: StateFlow<UsbVolume?> = _volume.asStateFlow()
    private var receiver: BroadcastReceiver? = null

    fun start() {
        if (receiver != null) return
        val r = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) = refresh()
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_MEDIA_MOUNTED)
            addAction(Intent.ACTION_MEDIA_UNMOUNTED)
            addAction(Intent.ACTION_MEDIA_EJECT)
            addAction(Intent.ACTION_MEDIA_REMOVED)
            addAction(Intent.ACTION_MEDIA_BAD_REMOVAL)
            addDataScheme("file")
        }
        ContextCompat.registerReceiver(appContext, r, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        receiver = r
        refresh()
    }

    fun stop() {
        receiver?.let { appContext.unregisterReceiver(it) }
        receiver = null
    }

    private fun refresh() {
        scope.launch { _volume.value = findRemovable() }
    }

    private fun findRemovable(): UsbVolume? {
        val dirs: Array<File?> = runCatching { appContext.getExternalFilesDirs(null) }.getOrNull() ?: return null
        for (dir in dirs) {
            if (dir == null) continue
            val removable = runCatching {
                Environment.isExternalStorageRemovable(dir) &&
                    Environment.getExternalStorageState(dir) == Environment.MEDIA_MOUNTED
            }.getOrDefault(false)
            if (removable) return UsbVolume(StorageReader.read(dir)?.totalBytes ?: 0L)
        }
        return null
    }
}
