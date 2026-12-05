package com.tvshot.launcher.feature.idle

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.LocalDateTime
import kotlinx.coroutines.delay

/**
 * Поточний час заставки. Оновлюється за `ACTION_TIME_TICK` (раз на хвилину), а також при зміні
 * часу чи пояса, лише поки життєвий цикл не нижче STARTED. Ніякого опитування. Єдиний виняток:
 * із [seconds] = `true` (користувач сам увімкнув секунди) раз на секунду, теж лише на STARTED.
 */
@Composable
fun rememberIdleNow(seconds: Boolean): State<LocalDateTime> {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val now = remember { mutableStateOf(LocalDateTime.now()) }
    LifecycleStartEffect(context) {
        now.value = LocalDateTime.now()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                now.value = LocalDateTime.now()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        // Системні broadcast-и доходять і до NOT_EXPORTED-приймача.
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onStopOrDispose { context.unregisterReceiver(receiver) }
    }
    LaunchedEffect(seconds, lifecycle) {
        if (!seconds) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val t = LocalDateTime.now()
                now.value = t
                delay(1_000L - t.nano / 1_000_000L)
            }
        }
    }
    return now
}
