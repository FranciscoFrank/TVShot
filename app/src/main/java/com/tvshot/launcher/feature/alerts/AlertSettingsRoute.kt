package com.tvshot.launcher.feature.alerts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.alerts.AlertRegionTree
import com.tvshot.launcher.core.data.alerts.AlertSelection
import com.tvshot.launcher.core.data.settings.UiMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Екран вибору області й району тривог на справжніх даних (LN-25.2, LN-25.10). */
@Composable
fun AlertSettingsRoute(graph: AppGraph, uiMode: UiMode, clockText: String, onBack: () -> Unit) {
    // Стартовий фокус залежить від збереженого вибору: спершу чекаємо перше значення (і дерево
    // регіонів з asset, на IO, без громад). Воно ж стає початковим для collectAsState, інакше
    // перший кадр бачить null і фокус стає на «Не показувати».
    val first by produceState<Loaded?>(null) {
        value = withContext(Dispatchers.IO) {
            Loaded(
                selection = graph.alertsStore.selection.first(),
                tree = AlertRegionTree.parse(graph.readAlertRegions(), withCommunities = false),
            )
        }
    }
    val loaded = first ?: return
    val scope = rememberCoroutineScope()
    val selection by graph.alertsStore.selection.collectAsStateWithLifecycle(initialValue = loaded.selection)
    val calmDot by graph.alertsStore.calmDot.collectAsStateWithLifecycle(initialValue = true)
    val link by graph.alertsRepository.link.collectAsStateWithLifecycle()
    AlertSettingsScreen(
        state = AlertSettingsState(
            states = loaded.tree.states,
            selection = selection,
            calmDot = calmDot,
            link = link,
            advanced = uiMode == UiMode.Advanced,
        ),
        clockText = clockText,
        onPick = { scope.launch { graph.alertsStore.setSelection(it) } },
        onCalmDot = { scope.launch { graph.alertsStore.setCalmDot(it) } },
        onBack = onBack,
    )
}

/** Перше прочитане значення (обгортка, бо сам вибір буває `null`) і дерево регіонів. */
private class Loaded(val selection: AlertSelection?, val tree: AlertRegionTree)
