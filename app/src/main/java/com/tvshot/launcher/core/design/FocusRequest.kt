package com.tvshot.launcher.core.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import kotlinx.coroutines.delay

/** `requestFocus()` без винятку, якщо вузол ще не приєднаний. Повертає, чи фокус отримано. */
fun FocusRequester.tryFocus(): Boolean = runCatching { requestFocus() }.getOrDefault(false)

/**
 * Стартовий фокус екрана: кілька спроб із паузою, бо вузол може приєднатися лише на одному з
 * наступних кадрів (CLAUDE.md §5: кожен екран має явний стартовий фокус).
 */
suspend fun FocusRequester.requestInitialFocus() {
    repeat(5) {
        if (tryFocus()) return
        delay(50)
    }
}

/** Те саме, що [requestInitialFocus], для виклику прямо в композиції. */
@Composable
fun RequestInitialFocus(requester: FocusRequester) {
    LaunchedEffect(requester) { requester.requestInitialFocus() }
}
