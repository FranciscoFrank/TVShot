package com.tvshot.launcher.feature.media

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.asString
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.Chip
import com.tvshot.launcher.core.design.ProgressTrack
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.feature.input.typeTarget

/** Усі діалоги файлових операцій: на екрані завжди не більше одного. */
@Composable
internal fun FileOpsDialogs(ops: FileOpsUi, actions: MediaActions) {
    val progress = ops.progress
    if (progress != null) {
        ProgressDialog(progress, actions.onCancelOperation)
        return
    }
    when (val d = ops.dialog) {
        null -> Unit
        is FileDialog.Menu -> FileMenuDialog(d, actions.onFileAction, actions.onDismissDialog)
        is FileDialog.ConfirmDelete -> ConfirmDeleteDialog(d, actions.onConfirmDelete, actions.onDismissDialog)
        is FileDialog.NameInput -> NameDialog(d, actions.onSubmitName, actions.onDismissDialog)
    }
}

/** Скрим, панель і фокус, що не виходить за панель (як у [EjectDialog]). */
@Composable
@OptIn(ExperimentalComposeUiApi::class)
internal fun DialogPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val c = TvShotTheme.colors
    Box(Modifier.fillMaxSize().background(c.scrim), contentAlignment = Alignment.Center) {
        Column(
            modifier
                .width(760.dp)
                .background(c.surface, RoundedCornerShape(Radii.panel))
                .border(2.dp, c.outline, RoundedCornerShape(Radii.panel))
                .padding(36.dp)
                .focusProperties { onExit = { cancelFocusChange() } }
                .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.xl),
        ) { content() }
    }
}

@Composable
private fun FileMenuDialog(menu: FileDialog.Menu, onAction: (FileAction) -> Unit, onDismiss: () -> Unit) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    val first = remember { FocusRequester() }
    RequestInitialFocus(first)
    BackHandler(onBack = onDismiss)
    DialogPanel {
        TvText(menu.name, style = t.title, maxLines = 2)
        Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m)) {
            menu.actions.forEachIndexed { i, action ->
                val label = stringResource(action.label)
                TvButton(
                    text = label,
                    onClick = { onAction(action) },
                    modifier = Modifier.fillMaxWidth(),
                    contentDescription = stringResource(R.string.media_action_description, label, menu.name),
                    focusRequester = if (i == 0) first else null,
                )
            }
        }
        TvText(stringResource(R.string.media_dialog_back_hint), style = t.meta, color = c.textMuted)
    }
}

/** Підтвердження: фокус стартує на «Скасувати», щоб випадкове OK нічого не видалило. */
@Composable
private fun ConfirmDeleteDialog(d: FileDialog.ConfirmDelete, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    val cancel = remember { FocusRequester() }
    RequestInitialFocus(cancel)
    BackHandler(onBack = onDismiss)
    DialogPanel {
        TvText(stringResource(R.string.media_delete_title, d.name), style = t.title, maxLines = 2)
        TvText(
            stringResource(if (d.folder) R.string.media_delete_body_folder else R.string.media_delete_body_file),
            style = t.body,
            color = c.textMuted,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m)) {
            TvButton(text = stringResource(R.string.media_cancel), onClick = onDismiss, primary = true, focusRequester = cancel)
            TvButton(
                text = stringResource(R.string.media_action_delete),
                onClick = onConfirm,
                contentDescription = stringResource(R.string.media_delete_description, d.name),
            )
        }
    }
}

@Composable
private fun NameDialog(d: FileDialog.NameInput, onSubmit: (String) -> Unit, onDismiss: () -> Unit) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    val field = remember { FocusRequester() }
    RequestInitialFocus(field)
    BackHandler(onBack = onDismiss)
    val rename = d.path != null
    val initial = d.initial.asString()
    var value by remember {
        // Курсор перед розширенням: переважно змінюють саме назву.
        val dot = initial.lastIndexOf('.')
        val end = if (rename && !d.folder && dot > 0) dot else initial.length
        mutableStateOf(TextFieldValue(initial, TextRange(end)))
    }
    DialogPanel {
        TvText(stringResource(if (rename) R.string.media_action_rename else R.string.media_new_folder_title), style = t.title)
        val confirm = remember { FocusRequester() }
        NameField(
            value, { value = it }, { onSubmit(value.text) }, field,
            stringResource(if (rename) R.string.media_name_field_rename else R.string.media_name_field_folder), confirm,
        )
        if (d.error != null) TvText(d.error.asString(), style = t.bodyS, color = c.error)
        else TvText(stringResource(R.string.media_name_hint), style = t.meta, color = c.textMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m)) {
            TvButton(
                text = stringResource(if (rename) R.string.media_save else R.string.media_create),
                onClick = { onSubmit(value.text) }, primary = true, focusRequester = confirm,
            )
            TvButton(text = stringResource(R.string.media_cancel), onClick = onDismiss)
        }
    }
}

/**
 * Поле назви: у фокусі рамка `strong`; ОК показує системну клавіатуру (пульт сам її не викликає).
 * [down] — куди веде ↓ (основна кнопка): інакше пошук фокуса бере найближчу до центру поля кнопку.
 */
@Composable
internal fun NameField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onDone: () -> Unit,
    requester: FocusRequester,
    description: String,
    down: FocusRequester = FocusRequester.Default,
) {
    val c = TvShotTheme.colors
    var focused by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val shape = RoundedCornerShape(Radii.settingRow)
    Row(
        Modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(c.bg, shape)
            .border(if (focused) 3.dp else 2.dp, if (focused) c.strong else c.outline, shape)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TvShotTheme.typography.title.copy(color = c.text),
            cursorBrush = SolidColor(c.text),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                keyboard?.hide()
                onDone()
            }),
            modifier = Modifier
                .weight(1f)
                .onPreviewKeyEvent {
                    val ok = it.key == Key.DirectionCenter || it.key == Key.Enter || it.key == Key.NumPadEnter
                    if (ok && it.type == KeyEventType.KeyUp) keyboard?.show()
                    ok
                }
                .focusProperties { this.down = down }
                .typeTarget(requester)
                .focusRequester(requester)
                .onFocusChanged { focused = it.isFocused }
                .semantics { contentDescription = description },
        )
    }
}

@Composable
private fun ProgressDialog(p: FileProgress, onCancel: () -> Unit) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    val cancel = remember { FocusRequester() }
    RequestInitialFocus(cancel)
    BackHandler(onBack = onCancel)
    DialogPanel {
        TvText(p.title.asString(), style = t.title)
        TvText(p.currentName, style = t.body, color = c.textMuted, maxLines = 1)
        if (p.totalBytes > 0) {
            ProgressTrack(fraction = p.doneBytes.toFloat() / p.totalBytes, height = 10.dp)
            TvText(
                stringResource(R.string.media_progress_line, FileOpsLogic.percent(p), sizeText(p.doneBytes).asString(), sizeText(p.totalBytes).asString()),
                style = t.meta,
                color = c.textMuted,
            )
        }
        TvButton(text = stringResource(R.string.media_cancel), onClick = onCancel, primary = true, focusRequester = cancel)
    }
}

/** Смуга «Вставити сюди · Скасувати» над сіткою, поки в буфері є файл. */
@Composable
internal fun ClipboardBar(
    clip: FileClip,
    canPaste: Boolean,
    onPaste: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val title = FileOpsLogic.clipTitle(clip).asString()
    Row(
        modifier
            .fillMaxWidth()
            .background(c.panel, RoundedCornerShape(Radii.chip))
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
    ) {
        TvText(
            if (canPaste) title else stringResource(R.string.media_clip_open_target, title),
            Modifier.weight(1f),
            style = t.body,
            maxLines = 1,
        )
        if (canPaste) {
            Chip(
                text = stringResource(R.string.media_paste_here),
                selected = true,
                onClick = onPaste,
                contentDescription = stringResource(R.string.media_paste_description, clip.name),
            )
        }
        Chip(
            text = stringResource(R.string.media_cancel),
            selected = false,
            onClick = onCancel,
            contentDescription = stringResource(if (clip.move) R.string.media_clip_cancel_move else R.string.media_clip_cancel_copy),
        )
    }
}
