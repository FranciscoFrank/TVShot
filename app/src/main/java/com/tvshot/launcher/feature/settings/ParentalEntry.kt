package com.tvshot.launcher.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.settings.UiMode

/**
 * «Батьківський контроль» на справжніх даних (LN-15). Змінювати налаштування можна лише в
 * «Розширеному» режимі; ворота запуску працюють в обох.
 */
@Composable
internal fun ParentalEntry(
    graph: AppGraph,
    nav: SettingsNavActions,
    clockText: String,
    mode: UiMode,
    onMode: () -> Unit,
    onChangePin: () -> Unit,
) {
    val vm: ParentalViewModel = viewModel(factory = ParentalViewModel.factory(graph))
    val c by vm.content.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.onShown() }
    val actions = remember(vm, nav, onMode, onChangePin) {
        ParentalActions(
            nav = nav,
            onEnabled = { vm.onEnabled(it, needPin = onChangePin) },
            onChangePin = onChangePin,
            onMode = onMode,
            onToggleApp = vm::onToggleApp,
            onScheduleEnabled = vm::onScheduleEnabled,
            onToggleDay = { d -> vm.editSchedule { it.toggleDay(d) } },
            onShiftStart = { n -> vm.editSchedule { it.shiftStart(n) } },
            onShiftEnd = { n -> vm.editSchedule { it.shiftEnd(n) } },
        )
    }
    ParentalSettingsScreen(
        state = ParentalUiState(
            header = SettingsHeaderState(clockText),
            enabled = c.enabled,
            apps = c.apps,
            schedule = c.schedule,
            scheduleEnabled = c.scheduleEnabled,
            mode = mode,
        ),
        actions = actions,
        loader = graph.imageLoader,
    )
}
