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
    // Стартовий фокус залежить від збереженої області: спершу чекаємо перше значення. Воно ж
    // стає початковим для collectAsState, інакше перший кадр бачить null і фокус стає на
    // «Не показувати».
    val first by produceState<Loaded?>(null) { value = Loaded(graph.alertsStore.region.first()) }
    val loaded = first ?: return
    val scope = rememberCoroutineScope()
    val region by graph.alertsStore.region.collectAsStateWithLifecycle(initialValue = loaded.region)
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

/** Перше прочитане значення області (обгортка, бо сама область буває `null`). */
private class Loaded(val region: String?)
