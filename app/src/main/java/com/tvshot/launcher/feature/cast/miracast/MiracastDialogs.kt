package com.tvshot.launcher.feature.cast.miracast

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.R
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.SettingRow
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.requestInitialFocus
import com.tvshot.launcher.feature.media.DialogPanel
import com.tvshot.launcher.feature.media.NameField

/** Діалог перейменування: поле назви, лічильник байтів (кирилиця = 2 байти) і перевірка [MiracastNames]. */
@Composable
internal fun RenameDialog(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    val field = remember { FocusRequester() }
    val save = remember { FocusRequester() }
    RequestInitialFocus(field)
    BackHandler(onBack = onDismiss)
    var value by remember { mutableStateOf(TextFieldValue(current, TextRange(current.length))) }
    var empty by remember { mutableStateOf(false) }
    val left = MiracastNames.bytesLeft(value.text)
    val submit = {
        when (val r = MiracastNames.validate(value.text)) {
            is MiracastNames.Result.Ok -> onSave(r.name)
            MiracastNames.Result.Empty -> empty = true
            MiracastNames.Result.TooLong -> Unit
        }
    }
    DialogPanel {
        TvText(stringResource(R.string.cast_rename_title), style = t.title)
        NameField(value, { value = it; empty = false }, submit, field, stringResource(R.string.cast_rename_title), save)
        when {
            empty -> TvText(stringResource(R.string.cast_rename_empty), style = t.bodyS, color = c.error)
            left < 0 -> TvText(pluralStringResource(R.plurals.cast_rename_too_long, -left, -left), style = t.meta, color = c.error)
            else -> TvText(pluralStringResource(R.plurals.cast_rename_left, left, left), style = t.meta, color = c.textMuted)
        }
        TvText(stringResource(R.string.cast_rename_bytes_note, MiracastNames.MAX_BYTES), style = t.bodyS, color = c.textMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m)) {
            TvButton(text = stringResource(R.string.cast_rename_save), onClick = submit, primary = true, focusRequester = save)
            TvButton(text = stringResource(R.string.cast_rename_cancel), onClick = onDismiss)
        }
    }
}

/** Список довірених пристроїв: OK на рядку забирає довіру. */
@Composable
internal fun TrustedDialog(
    devices: List<TrustedDevice>,
    onRemove: (TrustedDevice) -> Unit,
    onDismiss: () -> Unit,
) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    val first = remember { FocusRequester() }
    val done = remember { FocusRequester() }
    BackHandler(onBack = onDismiss)
    // Рядок, що був у фокусі, зникає після видалення: повертаємо фокус на «Готово».
    var lastSize by remember { mutableIntStateOf(devices.size) }
    LaunchedEffect(devices.size) {
        if (devices.size < lastSize) done.requestInitialFocus()
        lastSize = devices.size
    }
    LaunchedEffect(Unit) { (if (devices.isEmpty()) done else first).requestInitialFocus() }
    DialogPanel {
        TvText(stringResource(R.string.cast_trusted_title), style = t.title)
        if (devices.isEmpty()) {
            TvText(stringResource(R.string.cast_trusted_empty), style = t.body, color = c.textMuted)
        } else {
            LazyColumn(
                Modifier.fillMaxWidth().heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
            ) {
                items(devices, key = { it.address }) { d ->
                    SettingRow(
                        title = d.name,
                        subtitle = d.address,
                        contentDescription = stringResource(R.string.cast_trusted_item_a11y, d.name, d.address),
                        onClick = { onRemove(d) },
                        focusRequester = if (d == devices.first()) first else null,
                        trailing = { focused ->
                            if (focused) TvText(stringResource(R.string.cast_trusted_remove_hint), style = t.meta, color = c.textMuted)
                        },
                    )
                }
            }
        }
        TvButton(text = stringResource(R.string.cast_trusted_done), onClick = onDismiss, primary = true, focusRequester = done)
    }
}
