package com.tvshot.launcher.feature.island

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.alerts.AlertsRepository
import kotlinx.coroutines.delay

/**
 * Стан острівця на головному (LN-25.1/25.2/25.10). Тривоги опитуються, лише поки життєвий цикл
 * не нижче STARTED, раз на [AlertsRepository.POLL_MILLIS]; місцевість не вибрана = нічого не
 * робиться. Станція EcoFlow (LN-25.3) додає свій елемент тут же; світло (LN-25.4) — так само.
 */
@Composable
fun rememberIslandState(graph: AppGraph): State<IslandUiState> {
    val repo = graph.alertsRepository
    val selection by graph.alertsStore.selection.collectAsStateWithLifecycle(initialValue = null)
    val calmDot by graph.alertsStore.calmDot.collectAsStateWithLifecycle(initialValue = true)
    val items = remember { mutableStateOf(emptyList<IslandItem>()) }
    val calm = remember { mutableStateOf<IslandItem?>(null) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(selection, lifecycle) {
        items.value = emptyList()
        calm.value = null
        val selected = selection
        if (selected == null) {
            repo.forget()
            return@LaunchedEffect
        }
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var nextPoll = 0L
            while (true) {
                val now = SystemClock.elapsedRealtime()
                if (now >= nextPoll) {
                    repo.poll(selected)
                    nextPoll = SystemClock.elapsedRealtime() + AlertsRepository.POLL_MILLIS
                }
                val area = repo.area()
                calm.value = area?.let { AlertIsland.calm(it.shortLabel, it.fullLabel) }
                items.value = if (area == null) {
                    emptyList()
                } else {
                    listOfNotNull(AlertIsland.item(repo.current(), area.shortLabel, area.fullLabel))
                }
                val untilPoll = nextPoll - SystemClock.elapsedRealtime()
                delay(minOf(untilPoll, repo.msUntilExpiry() ?: Long.MAX_VALUE).coerceAtLeast(MIN_WAIT_MS))
            }
        }
    }
    // LN-25.3: станція EcoFlow — одне MQTT-з'єднання, лише поки екран STARTED.
    val account by graph.ecoflowStore.account.collectAsStateWithLifecycle(initialValue = null)
    LaunchedEffect(account, lifecycle) {
        val acc = account ?: return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { graph.ecoflowRepository.watch(acc) }
    }
    val station by graph.ecoflowRepository.state.collectAsStateWithLifecycle()
    return remember {
        derivedStateOf {
            val stationItem = if (account != null) EcoFlowIsland.item(station) else null
            IslandUiState(items.value + listOfNotNull(stationItem), showDot = selection != null && calmDot, calm = calm.value)
        }
    }
}

private const val MIN_WAIT_MS = 500L
