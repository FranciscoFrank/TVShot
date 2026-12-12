package com.tvshot.launcher.feature.input

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Лічильник «щось вантажиться»: поки він більший за 0, курсор-цятка показує дугу очікування
 * ([CursorKind.Waiting], LN-19.5). Кілька екранів можуть тримати його одночасно.
 */
class CursorBusy {
    var count: Int by mutableIntStateOf(0)
        private set

    val isBusy: Boolean get() = count > 0

    internal fun acquire() {
        count += 1
    }

    internal fun release() {
        if (count > 0) count -= 1
    }
}

val LocalCursorBusy = staticCompositionLocalOf<CursorBusy?> { null }

/** Поки [active] і ця функція в композиції, курсор показує очікування. */
@Composable
fun CursorBusyEffect(active: Boolean) {
    val busy = LocalCursorBusy.current ?: return
    if (!active) return
    DisposableEffect(busy) {
        busy.acquire()
        onDispose { busy.release() }
    }
}
