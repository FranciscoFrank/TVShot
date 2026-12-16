package com.tvshot.launcher.feature.settings

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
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

@StringRes
internal fun builtinName(id: BuiltinId): Int = when (id) {
    BuiltinId.Cast -> R.string.settings_home_builtin_cast
    BuiltinId.Media -> R.string.settings_home_builtin_media
    BuiltinId.Radio -> R.string.settings_home_builtin_radio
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
                title = stringResource(R.string.settings_home_hint_title),
                paragraphs = listOf(
                    stringResource(R.string.settings_home_hint_after_boot),
                    stringResource(R.string.settings_home_hint_delay),
                ),
            )
        },
    ) { first ->
        SectionList(Modifier.weight(1f)) {
            item(key = "hidden") {
                SelectableRow(
                    onClick = actions.onOpenHidden,
                    contentDescription = stringResource(R.string.settings_home_hidden),
                    focusRequester = first,
                ) {
                    TvText(stringResource(R.string.settings_home_hidden), style = t.title)
                    TvText(stringResource(R.string.settings_home_hidden_hint), style = t.meta, color = c.textMuted, maxLines = 1)
                }
            }
            items(state.missingBuiltins, key = { "restore-" + it.id }) { id ->
                val name = stringResource(builtinName(id))
                SelectableRow(
                    onClick = { actions.onRestoreBuiltin(id) },
                    contentDescription = stringResource(R.string.settings_home_restore_description, name),
                ) {
                    TvText(stringResource(R.string.settings_home_restore, name), style = t.title)
                    TvText(stringResource(R.string.settings_home_restore_hint), style = t.meta, color = c.textMuted, maxLines = 1)
                }
            }
            item(key = "label-autostart") { SettingsSectionLabel(stringResource(R.string.settings_home_autostart_label)) }
            item(key = "app") {
                SelectableRow(
                    onClick = { pickerOpen = !pickerOpen },
                    contentDescription = if (chosenLabel != null) {
                        stringResource(R.string.settings_home_app_description, chosenLabel)
                    } else {
                        stringResource(R.string.settings_home_app_description_none)
                    },
                    focusRequester = appRow,
                ) {
                    TvText(stringResource(R.string.settings_home_app), style = t.title)
                    TvText(chosenLabel ?: stringResource(R.string.settings_home_launcher_only), style = t.meta, color = c.textMuted, maxLines = 1)
                }
            }
            if (pickerOpen) {
                item(key = "pick-none") {
                    PickRow(stringResource(R.string.settings_home_launcher_only), selected = chosen == null) {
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
                        title = stringResource(R.string.settings_home_delay),
                        subtitle = stringResource(R.string.settings_home_delay_hint),
                        options = delayLabels.map { stringResource(it) },
                        selectedIndex = state.autostart.delay.ordinal,
                        onSelect = { actions.onDelay(AutostartDelay.values()[it]) },
                    )
                }
            }
            item(key = "label-reset") { SettingsSectionLabel(stringResource(R.string.settings_home_reset_label)) }
            item(key = "reset") {
                if (!confirmReset) {
                    SelectableRow(
                        onClick = { confirmReset = true },
                        contentDescription = stringResource(R.string.settings_home_reset),
                        focusRequester = resetRow,
                    ) {
                        TvText(stringResource(R.string.settings_home_reset), style = t.title)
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
        contentDescription = if (selected) stringResource(R.string.settings_row_selected, label) else label,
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
            stringResource(R.string.settings_home_reset_confirm),
            style = TvShotTheme.typography.body,
            color = c.textMuted,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TvButton(stringResource(R.string.settings_home_reset_cancel), onCancel, focusRequester = first)
            TvButton(stringResource(R.string.settings_home_reset_do), onConfirm, primary = true)
        }
    }
}
