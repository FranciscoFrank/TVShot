package com.tvshot.launcher.feature.settings

import androidx.compose.foundation.background
import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.ScreenHeader
import com.tvshot.launcher.core.design.SettingRow
import com.tvshot.launcher.core.design.SettingValueRow
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/** Рядок списку вибору папки: том накопичувача або підпапка. [value] — підпис праворуч. */
@Immutable
data class FolderRow(val title: String, val value: String, val path: String)

/**
 * Вибір папки з фото для заставки. [currentPath] = `null` на рівні «Накопичувачі»; тоді [rows] — томи,
 * інакше підпапки [currentPath], а перший рядок «Обрати цю папку».
 */
@Immutable
data class FolderPickerState(
    val currentPath: String? = null,
    /** [currentPath] для людини: «USB-накопичувач / Фото» замість `/storage/<UUID>/Фото`. */
    val currentLabel: String? = null,
    val rows: List<FolderRow> = emptyList(),
    val loading: Boolean = false,
    /** Читання USB/SD ще не дозволено (Android 6: рантайм-дозвіл). */
    val needsPermission: Boolean = false,
    /** Рядок, на який стає фокус (папка, з якої повернулися кнопкою Back); інакше перший. */
    val focusPath: String? = null,
)

@Immutable
class FolderPickerActions(
    val onBack: () -> Unit,
    val onOpen: (path: String) -> Unit,
    val onChoose: () -> Unit,
    val onGrantPermission: () -> Unit,
)

@Composable
fun IdleFolderPickerScreen(
    state: FolderPickerState,
    clockText: String,
    actions: FolderPickerActions,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val sp = TvShotTheme.spacing
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .padding(horizontal = sp.safeHorizontal, vertical = sp.safeVertical),
        verticalArrangement = Arrangement.spacedBy(sp.m),
    ) {
        ScreenHeader(title = stringResource(R.string.settings_folder_picker_title), onBack = actions.onBack, backIcon = SettingsIcons.ChevronLeft) {
            TvText(clockText, style = TvShotTheme.typography.clockM, maxLines = 1)
        }
        TvText(
            state.currentLabel ?: state.currentPath ?: stringResource(R.string.settings_folder_picker_choose_volume),
            style = TvShotTheme.typography.meta,
            color = c.textMuted,
            maxLines = 1,
        )
        // Новий каталог — новий стартовий фокус.
        key(state.currentPath, state.needsPermission, state.loading) {
            val first = remember { FocusRequester() }
            RequestInitialFocus(first)
            when {
                state.needsPermission -> Message(
                    stringResource(R.string.settings_folder_picker_permission_message),
                    stringResource(R.string.settings_folder_picker_permission_button), actions.onGrantPermission, first,
                )
                state.loading -> TvText(stringResource(R.string.settings_folder_picker_loading), style = TvShotTheme.typography.body, color = c.textMuted)
                else -> FolderList(state, actions, first)
            }
        }
    }
}

@Composable
private fun Message(text: String, button: String, onClick: () -> Unit, focus: FocusRequester) {
    Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.l)) {
        TvText(text, style = TvShotTheme.typography.body, color = TvShotTheme.colors.textMuted)
        TvButton(button, onClick, primary = true, focusRequester = focus)
    }
}

@Composable
private fun FolderList(state: FolderPickerState, actions: FolderPickerActions, first: FocusRequester) {
    val atVolumes = state.currentPath == null
    if (state.rows.isEmpty() && atVolumes) {
        // Фокус: єдина дія — повернутись; кнопка «Назад» у шапці вже доступна.
        TvText(
            stringResource(R.string.settings_folder_picker_no_volumes),
            style = TvShotTheme.typography.body,
            color = TvShotTheme.colors.textMuted,
        )
        return
    }
    val focusRow = state.rows.firstOrNull { it.path == state.focusPath }
    // Відступ 8 dp, як у SectionList: інакше край списку обрізає кільце фокуса.
    LazyColumn(
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!atVolumes) {
            item(key = "choose") {
                SettingRow(
                    title = stringResource(R.string.settings_folder_picker_choose_this),
                    onClick = actions.onChoose,
                    focusRequester = if (focusRow == null) first else null,
                    trailing = { _ -> TvIcon(TvIcons.Check, TvShotTheme.colors.text, size = 28.dp) },
                )
            }
        }
        items(state.rows, key = { it.path }) { row ->
            val isFirst = if (focusRow != null) row == focusRow else atVolumes && row == state.rows.first()
            SettingValueRow(
                title = row.title,
                value = row.value,
                onClick = { actions.onOpen(row.path) },
                focusRequester = if (isFirst) first else null,
            )
        }
        if (!atVolumes && state.rows.isEmpty()) {
            item(key = "empty") {
                TvText(stringResource(R.string.settings_folder_picker_empty), style = TvShotTheme.typography.body, color = TvShotTheme.colors.textMuted)
            }
        }
    }
}

@Preview(name = "IdleFolderPicker", widthDp = 1920, heightDp = 1080)
@Composable
private fun IdleFolderPickerPreview() {
    TvShotTheme(mode = ThemeMode.Light) {
        IdleFolderPickerScreen(
            FolderPickerState(
                currentPath = "/storage/AB12-CD34/Photos",
                rows = listOf(FolderRow("Карпати", "", "/a"), FolderRow("Київ", "", "/b")),
            ),
            "09:52",
            FolderPickerActions({}, {}, {}, {}),
        )
    }
}
