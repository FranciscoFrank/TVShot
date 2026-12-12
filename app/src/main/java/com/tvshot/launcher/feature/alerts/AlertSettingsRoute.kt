package com.tvshot.launcher.feature.alerts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.settings.UiMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Екран вибору області тривог на справжніх даних (LN-25.2). */
@Composable
fun AlertSettingsRoute(graph: AppGraph, uiMode: UiMode, clockText: String, onBack: () -> Unit) {
    // Стартовий фокус залежить від збереженої області: спершу чекаємо перше значення.
    val ready by produceState(false) {
        graph.alertsStore.region.first()
        value = true
    }
    if (!ready) return
    val scope = rememberCoroutineScope()
    val region by graph.alertsStore.region.collectAsStateWithLifecycle(initialValue = null)
    val calmDot by graph.alertsStore.calmDot.collectAsStateWithLifecycle(initialValue = true)
    val link by graph.alertsRepository.link.collectAsStateWithLifecycle()
    AlertSettingsScreen(
        state = AlertSettingsState(region, calmDot, link, advanced = uiMode == UiMode.Advanced),
        clockText = clockText,
        onPick = { scope.launch { graph.alertsStore.setRegion(it) } },
        onCalmDot = { scope.launch { graph.alertsStore.setCalmDot(it) } },
        onBack = onBack,
    )
}
