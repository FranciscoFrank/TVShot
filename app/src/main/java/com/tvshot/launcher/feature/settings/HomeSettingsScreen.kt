package com.tvshot.launcher.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.data.apps.AppEntry
import com.tvshot.launcher.core.data.autostart.AutostartConfig
import com.tvshot.launcher.core.data.autostart.AutostartDelay
import com.tvshot.launcher.core.data.pins.BuiltinId
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.tryFocus
import androidx.compose.ui.res.stringResource

@Immutable
data class HomeSettingsUiState(
    val header: SettingsHeaderState,
    val apps: List<AppEntry>,
    val autostart: AutostartConfig,
    /** Вбудовані плитки, відкріплені з «Головного»: їх можна повернути. */
    val missingBuiltins: List<BuiltinId> = emptyList(),
)

@Immutable
class HomeSettingsActions(
    val nav: SettingsNavActions,
    val onOpenHidden: () -> Unit,
    val onRestoreBuiltin: (BuiltinId) -> Unit = {},
    /** `null` = лише лаунчер (автозапуск вимкнено). */
    val onPickApp: (packageName: String?) -> Unit,
    val onDelay: (AutostartDelay) -> Unit,
    /** Підтверджене скидання (після нього хост показує майстер). */
    val onReset: () -> Unit,
)

internal fun builtinName(id: BuiltinId): String = when (id) {
    BuiltinId.Cast -> "Трансляція"
    BuiltinId.Media -> "Медіа"
    BuiltinId.Radio -> "Радіо"
}

private val delayLabels = AutostartDelay.values().map { it.label }

/**
 * «Головний екран» (лише «Розширений», LN-13.2 і LN-20.2): приховані застосунки, автозапуск
 * застосунку після ввімкнення (вибір зі списку лаунчера й затримка) та скидання налаштувань.
 */
@Composable
fun HomeSettingsScreen(state: HomeSettingsUiState, actions: HomeSettingsActions, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    var pickerOpen by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    val appRow = remember { FocusRequester() }
    val resetRow = remember { FocusRequester() }
    BackHandler(enabled = pickerOpen) { pickerOpen = false }
    BackHandler(enabled = confirmReset && !pickerOpen) { confirmReset = false }
    val chosen = state.autostart.packageName
    val chosenLabel = state.apps.firstOrNull { it.packageName == chosen }?.label ?: chosen
    // Після закриття списку чи підтвердження фокус повертається на рядок, що їх відкрив.
    var pickerWasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(pickerOpen) {
        if (pickerOpen) pickerWasOpen = true
        else if (pickerWasOpen) {
            withFrameNanos { }
            appRow.tryFocus()
        }
    }
    var confirmWasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(confirmReset) {
        if (confirmReset) confirmWasOpen = true
        else if (confirmWasOpen) {
            withFrameNanos { }
            resetRow.tryFocus()
        }
    }

    SettingsScaffold(
        header = state.header,
        selectedSectionId = SettingsSections.HOME,
        nav = actions.nav,
        modifier = modifier,
        aside = {
            HintCard(
                title = "Автозапуск",
                paragraphs = listOf(
                    "Після ввімкнення приставки лаунчер сам відкриє вибраний застосунок.",
                    "Затримка дає системі й мережі піднятися.",
                ),
            )
        },
    ) { first ->
        SectionList(Modifier.weight(1f)) {
            item(key = "hidden") {
                SelectableRow(
                    onClick = actions.onOpenHidden,
                    contentDescription = "Приховані застосунки",
                    focusRequester = first,
                ) {
                    TvText("Приховані застосунки", style = t.title)
                    TvText("відкрити", style = t.meta, color = c.textMuted, maxLines = 1)
                }
            }
            items(state.missingBuiltins, key = { "restore-" + it.id }) { id ->
                val name = builtinName(id)
                SelectableRow(
                    onClick = { actions.onRestoreBuiltin(id) },
                    contentDescription = "Повернути плитку $name на головний екран",
                ) {
                    TvText("Повернути плитку «$name»", style = t.title)
                    TvText("на «Головне»", style = t.meta, color = c.textMuted, maxLines = 1)
                }
            }
            item(key = "label-autostart") { SettingsSectionLabel("Автозапуск після ввімкнення") }
            item(key = "app") {
                SelectableRow(
                    onClick = { pickerOpen = !pickerOpen },
                    contentDescription = "Застосунок для автозапуску: ${chosenLabel ?: "лише лаунчер"}",
                    focusRequester = appRow,
                ) {
                    TvText("Застосунок", style = t.title)
                    TvText(chosenLabel ?: "Лише лаунчер", style = t.meta, color = c.textMuted, maxLines = 1)
                }
            }
            if (pickerOpen) {
                item(key = "pick-none") {
                    PickRow("Лише лаунчер", selected = chosen == null) {
                        actions.onPickApp(null)
                        pickerOpen = false
                    }
                }
                items(state.apps, key = { "pick-" + it.packageName }) { app ->
                    PickRow(app.label, selected = app.packageName == chosen) {
                        actions.onPickApp(app.packageName)
                        pickerOpen = false
                    }
                }
            }
            if (chosen != null && !pickerOpen) {
                item(key = "delay") {
                    SegmentedSettingRow(
                        title = "Затримка",
                        subtitle = "після завантаження системи",
                        options = delayLabels.map { stringResource(it) },
                        selectedIndex = state.autostart.delay.ordinal,
                        onSelect = { actions.onDelay(AutostartDelay.values()[it]) },
                    )
                }
            }
            item(key = "label-reset") { SettingsSectionLabel("Скидання") }
            item(key = "reset") {
                if (!confirmReset) {
                    SelectableRow(
                        onClick = { confirmReset = true },
                        contentDescription = "Скинути налаштування лаунчера",
                        focusRequester = resetRow,
                    ) {
                        TvText("Скинути налаштування лаунчера", style = t.title)
                    }
                } else {
                    ConfirmReset(onConfirm = actions.onReset, onCancel = { confirmReset = false })
                }
            }
        }
    }
}

@Composable
private fun PickRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = TvShotTheme.colors
    SelectableRow(
        onClick = onClick,
        contentDescription = label + if (selected) ", вибрано" else "",
        minHeight = 64,
        role = Role.RadioButton,
    ) {
        TvText(label, style = TvShotTheme.typography.body, maxLines = 1)
        if (selected) TvIcon(TvIcons.Check, c.text, size = 24.dp)
    }
}

@Composable
private fun ConfirmReset(onConfirm: () -> Unit, onCancel: () -> Unit) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        first.tryFocus()
    }
    val c = TvShotTheme.colors
    androidx.compose.foundation.layout.Column(
        verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
        modifier = Modifier.padding(start = 4.dp),
    ) {
        TvText(
            "Повернути типові тему, закріплені, приховані, місто й автозапуск? PIN збережеться.",
            style = TvShotTheme.typography.body,
            color = c.textMuted,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TvButton("Скасувати", onCancel, focusRequester = first)
            TvButton("Скинути", onConfirm, primary = true)
        }
    }
}
