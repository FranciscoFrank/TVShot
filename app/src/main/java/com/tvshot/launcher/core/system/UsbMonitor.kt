package com.tvshot.launcher.core.system

import android.content.BroadcastReceiver
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import android.content.Context
import android.content.Intent
import android.content.IntentFilter

import androidx.core.content.ContextCompat
import com.tvshot.launcher.core.system.storage.StorageMonitor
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
fun formatVolumeSize(totalBytes: Long): UiText? = when {
    totalBytes <= 0 -> null
    totalBytes >= 1_000_000_000L -> UiText.res(R.string.core_size_gb, Math.round(totalBytes / 1e9))
    else -> UiText.res(R.string.core_size_mb, Math.round(totalBytes / 1e6))
}

/**
 * Чип USB: перший том зі [StorageMonitor] (`getExternalFilesDirs` + `/proc/mounts`) і
 * broadcast-и MEDIA_MOUNTED/UNMOUNTED/EJECT, лише між [start] і [stop].
 */
class UsbMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val storage = StorageMonitor(appContext)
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

    private fun findRemovable(): UsbVolume? =
        storage.snapshot().firstOrNull()?.let { UsbVolume(it.totalBytes) }
}
