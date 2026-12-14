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
import androidx.compose.ui.unit.dp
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
        TvText("Назва для телефонів", style = t.title)
        NameField(value, { value = it; empty = false }, submit, field, "Назва для телефонів", save)
        when {
            empty -> TvText("Назва не може бути порожньою", style = t.bodyS, color = c.error)
            left < 0 -> TvText("задовга: приберіть ${-left} ${bytes(-left)}", style = t.meta, color = c.error)
            else -> TvText("ще $left ${bytes(left)}", style = t.meta, color = c.textMuted)
        }
        TvText("Кирилиця займає 2 байти на літеру, разом до ${MiracastNames.MAX_BYTES} байтів.", style = t.bodyS, color = c.textMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m)) {
            TvButton(text = "Зберегти", onClick = submit, primary = true, focusRequester = save)
            TvButton(text = "Скасувати", onClick = onDismiss)
        }
    }
}

/** Українське відмінювання «байт»: 1 байт, 2–4 байти, інше байтів. */
private fun bytes(n: Int): String = when {
    n % 100 in 11..14 -> "байтів"
    n % 10 == 1 -> "байт"
    n % 10 in 2..4 -> "байти"
    else -> "байтів"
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
        TvText("Довірені пристрої", style = t.title)
        if (devices.isEmpty()) {
            TvText("Поки нікого. Довірити пристрій можна в запиті на підключення.", style = t.body, color = c.textMuted)
        } else {
            LazyColumn(
                Modifier.fillMaxWidth().heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
            ) {
                items(devices, key = { it.address }) { d ->
                    SettingRow(
                        title = d.name,
                        subtitle = d.address,
                        contentDescription = "${d.name}, ${d.address}. OK — забрати довіру",
                        onClick = { onRemove(d) },
                        focusRequester = if (d == devices.first()) first else null,
                        trailing = { focused ->
                            if (focused) TvText("OK — забрати довіру", style = t.meta, color = c.textMuted)
                        },
                    )
                }
            }
        }
        TvButton(text = "Готово", onClick = onDismiss, primary = true, focusRequester = done)
    }
}
