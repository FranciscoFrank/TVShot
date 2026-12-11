package com.tvshot.launcher.core.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import java.time.LocalDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Годинник: оновлюється за `ACTION_TIME_TICK` (раз на хвилину), лише між [start] і [stop]. */
class ClockMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val _text = MutableStateFlow(ClockFormat.format(LocalDateTime.now()))
    val text: StateFlow<ClockText> = _text.asStateFlow()
    private var receiver: BroadcastReceiver? = null

    /** З головного потоку. */
    fun start() {
        if (receiver != null) return
        _text.value = ClockFormat.format(LocalDateTime.now())
        val r = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                _text.value = ClockFormat.format(LocalDateTime.now())
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        // Системні broadcast-и доходять і до NOT_EXPORTED-приймача.
        ContextCompat.registerReceiver(appContext, r, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        receiver = r
    }

    fun stop() {
        receiver?.let { appContext.unregisterReceiver(it) }
        receiver = null
    }
}
