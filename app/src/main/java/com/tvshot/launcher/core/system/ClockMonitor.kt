package com.tvshot.launcher.core.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.tvshot.launcher.core.i18n.DateNames
import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Годинник: оновлюється за `ACTION_TIME_TICK` (раз на хвилину), лише між [start] і [stop].
 * Якщо в [setOptions] увімкнено секунди, між [start] і [stop] додатково тикає раз на секунду.
 */
class ClockMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var options = ClockOptions()
    private var names = DateNames.from(appContext.resources)
    private var namesLocale = locale()
    private val _text = MutableStateFlow(ClockFormat.format(LocalDateTime.now(), names, options))
    val text: StateFlow<ClockText> = _text.asStateFlow()
    private var receiver: BroadcastReceiver? = null
    private var secondsJob: Job? = null

    /** З головного потоку. */
    fun start() {
        if (receiver != null) return
        refresh()
        val r = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) = refresh()
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        // Системні broadcast-и доходять і до NOT_EXPORTED-приймача.
        ContextCompat.registerReceiver(appContext, r, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        receiver = r
        updateSecondsTicker()
    }

    fun stop() {
        receiver?.let { appContext.unregisterReceiver(it) }
        receiver = null
        updateSecondsTicker()
    }

    /** Змінює формат годинника й одразу перемальовує текст. З головного потоку. */
    fun setOptions(value: ClockOptions) {
        if (value == options) return
        options = value
        refresh()
        updateSecondsTicker()
    }

    private fun refresh() {
        _text.value = ClockFormat.format(LocalDateTime.now(), currentNames(), options)
    }

    /** Назви днів і місяців: перечитуються, лише коли змінилася мова системи. */
    private fun currentNames(): DateNames {
        val locale = locale()
        if (locale != namesLocale) {
            names = DateNames.from(appContext.resources)
            namesLocale = locale
        }
        return names
    }

    @Suppress("DEPRECATION") // Configuration.locales is API 24+.
    private fun locale() = appContext.resources.configuration.locale

    private fun updateSecondsTicker() {
        secondsJob?.cancel()
        secondsJob = null
        if (receiver == null || !options.seconds || options.content == ClockContent.DateOnly) return
        secondsJob = scope.launch {
            while (true) {
                delay(1000L - System.currentTimeMillis() % 1000L)
                refresh()
            }
        }
    }
}
