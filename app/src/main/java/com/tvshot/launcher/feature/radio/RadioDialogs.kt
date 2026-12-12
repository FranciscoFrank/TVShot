package com.tvshot.launcher.feature.radio

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.input.TextFieldValue
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.feature.media.DialogPanel
import com.tvshot.launcher.feature.media.NameField
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Який діалог відкрито на сторінці радіо. */
@Immutable
internal sealed interface RadioDialog {
    data object Add : RadioDialog
    data class Menu(val station: RadioStation) : RadioDialog
}

/** Повертає фокус на [target], коли діалог закрито і його поверхні вже немає. */
@Composable
internal fun RestoreFocus(dialogClosed: Boolean, target: FocusRequester?, onDone: () -> Unit) {
    LaunchedEffect(dialogClosed, target) {
        if (dialogClosed && target != null) {
            runCatching { target.requestFocus() }
            onDone()
        }
    }
}

/** Діалог з одним полем: ключ станції на tavr media; перевіряє формат і відповідь потоку. */
@Composable
internal fun AddStationDialog(existing: List<RadioStation>, onAdd: (String) -> Unit, onDismiss: () -> Unit) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    val field = remember { FocusRequester() }
    val confirm = remember { FocusRequester() }
    RequestInitialFocus(field)
    BackHandler(onBack = onDismiss)
    var value by remember { mutableStateOf(TextFieldValue("")) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun submit() {
        if (busy) return
        when (val r = CustomStations.validate(value.text, existing)) {
            is StationKeyResult.Invalid -> error = r.message
            is StationKeyResult.Valid -> {
                busy = true
                error = null
                scope.launch {
                    val failure = withContext(Dispatchers.IO) { probeStation(r.key) }
                    busy = false
                    if (failure == null) onAdd(r.key) else error = failure
                }
            }
        }
    }
    DialogPanel {
        TvText("Додати станцію", style = t.title)
        TvText(
            "Ключ станції на tavr media: частина після tavr.tvstitch.com/, наприклад HitFM.",
            style = t.body,
            color = c.textMuted,
        )
        NameField(
            value = value,
            onValueChange = {
                value = it
                error = null
            },
            onDone = ::submit,
            requester = field,
            description = "Ключ станції",
            down = confirm,
        )
        val message = error
        if (message != null) TvText(message, style = t.bodyS, color = c.error)
        else TvText(if (busy) "Перевіряємо станцію…" else "ОК на полі відкриває клавіатуру", style = t.meta, color = c.textMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m)) {
            TvButton(text = if (busy) "Перевірка…" else "Додати", onClick = ::submit, primary = true, focusRequester = confirm)
            TvButton(text = "Скасувати", onClick = onDismiss)
        }
    }
}

/** Меню дій станції (довге OK): обране для будь-якої, «Прибрати» для власної. */
@Composable
internal fun StationMenuDialog(
    station: RadioStation,
    favorite: Boolean,
    onToggleFavorite: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    val first = remember { FocusRequester() }
    RequestInitialFocus(first)
    BackHandler(onBack = onDismiss)
    DialogPanel {
        TvText(station.name, style = t.title, maxLines = 2)
        Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m)) {
            val favoriteLabel = if (favorite) "Прибрати з обраного" else "Додати в обране"
            TvButton(
                text = favoriteLabel,
                onClick = onToggleFavorite,
                leadingIcon = RadioIcons.Heart,
                contentDescription = "$favoriteLabel: ${station.name}",
                focusRequester = first,
            )
            if (station.custom) {
                TvButton(
                    text = "Прибрати зі списку",
                    onClick = onRemove,
                    leadingIcon = TvIcons.Trash,
                    contentDescription = "Прибрати станцію ${station.name} зі списку",
                )
            }
        }
        TvText("Назад: закрити", style = t.meta, color = c.textMuted)
    }
}
