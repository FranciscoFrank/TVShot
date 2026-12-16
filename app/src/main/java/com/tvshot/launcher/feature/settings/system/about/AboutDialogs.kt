package com.tvshot.launcher.feature.settings.system.about

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.core.data.lock.PinCheck
import com.tvshot.launcher.core.data.lock.PinStore
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.feature.lock.LockIcons
import com.tvshot.launcher.feature.lock.PinEntryLogic
import com.tvshot.launcher.feature.lock.PinEntryState
import com.tvshot.launcher.feature.lock.PinEvent
import com.tvshot.launcher.feature.lock.PinFlowLogic
import com.tvshot.launcher.feature.lock.PinKeys
import com.tvshot.launcher.feature.lock.PinPhase
import com.tvshot.launcher.feature.media.DialogPanel
import com.tvshot.launcher.feature.media.NameField
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Діалог підтвердження: фокус стартує на «Скасувати», щоб випадкове OK нічого не зробило.
 * [details] — рядки «буде видалено» чи пояснення над кнопками; [error] — помилка кольором `error`.
 */
@Composable
internal fun AboutConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    details: List<String> = emptyList(),
    error: String? = null,
) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    val cancel = remember { FocusRequester() }
    RequestInitialFocus(cancel)
    BackHandler(onBack = onDismiss)
    DialogPanel {
        TvText(title, style = t.headline)
        TvText(text, style = t.body, color = c.textMuted)
        if (details.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TvText(stringResource(R.string.system_about_dialog_will_erase), style = t.label, color = c.textMuted, uppercase = true)
                details.forEach { TvText("•  $it", style = t.bodyM) }
            }
        }
        if (error != null) TvText(error, style = t.meta, color = c.error)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            TvButton(stringResource(R.string.system_about_cancel), onClick = onDismiss, primary = true, focusRequester = cancel)
            TvButton(confirmLabel, onClick = onConfirm, contentDescription = stringResource(R.string.system_about_action_desc, title, confirmLabel))
        }
        TvText(stringResource(R.string.system_about_dialog_back), style = t.meta, color = c.textMuted)
    }
}

/** Введення назви приставки в мережі: ОК на полі відкриває клавіатуру (як «Нова папка» в Медіа). */
@Composable
internal fun DeviceNameDialog(initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    val field = remember { FocusRequester() }
    val confirm = remember { FocusRequester() }
    RequestInitialFocus(field)
    BackHandler(onBack = onDismiss)
    var value by remember { mutableStateOf(TextFieldValue(initial, TextRange(initial.length))) }
    val error = AboutLogic.nameError(value.text)
    DialogPanel {
        TvText(stringResource(R.string.system_about_name_title), style = t.headline)
        NameField(value, { value = it }, { AboutLogic.cleanName(value.text)?.let(onSave) }, field, stringResource(R.string.system_about_name_field_desc), confirm)
        if (error != null) TvText(error.asString(), style = t.bodyS, color = c.error)
        else TvText(stringResource(R.string.system_about_name_dialog_hint), style = t.meta, color = c.textMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            TvButton(
                stringResource(R.string.system_about_save),
                onClick = { AboutLogic.cleanName(value.text)?.let(onSave) },
                primary = true,
                focusRequester = confirm,
            )
            TvButton(stringResource(R.string.system_about_cancel), onClick = onDismiss)
        }
    }
}

/**
 * PIN перед незворотною дією: крапки й клавіатура 3×4 (цифри пульта теж працюють). Перевірка в
 * [PinStore] (затримки й блокування після 5 помилок). Стартовий фокус на «5».
 */
@Composable
internal fun PinConfirmDialog(pinStore: PinStore, title: String, onVerified: () -> Unit, onDismiss: () -> Unit) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    var entry by remember { mutableStateOf(PinEntryState()) }
    val scope = rememberCoroutineScope()
    val five = remember { FocusRequester() }
    RequestInitialFocus(five)
    BackHandler(onBack = onDismiss)

    fun reduce(event: PinEvent) {
        val tr = PinEntryLogic.reduce(entry, event, autoSubmit = true)
        entry = tr.state
        val digits = tr.submit ?: return
        scope.launch {
            val check = pinStore.verify(digits)
            entry = PinFlowLogic.applyCheck(entry, check)
            if (entry.phase == PinPhase.Accepted) onVerified()
        }
    }
    // Відлік блокування після забагатьох помилок: секунда за секундою, потім ввід знову доступний.
    LaunchedEffect(entry.phase) {
        if (entry.phase != PinPhase.LockedOut) return@LaunchedEffect
        var left = entry.lockoutSeconds
        while (left > 0) {
            entry = entry.copy(lockoutSeconds = left)
            delay(1_000)
            left--
        }
        entry = PinEntryLogic.reduce(entry, PinEvent.LockoutElapsed).state
    }

    val progressDesc = stringResource(R.string.system_about_pin_progress, entry.digits.length, entry.length)
    Box(
        Modifier.onKeyEvent { e ->
            if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
            val code = e.nativeKeyEvent.keyCode
            val digit = PinKeys.digitOf(code)
            when {
                digit != null -> { reduce(PinEvent.Digit(digit)); true }
                PinKeys.isBackspace(code) -> { reduce(PinEvent.Backspace); true }
                else -> false
            }
        },
    ) {
        DialogPanel {
            TvText(title, style = t.headline)
            TvText(stringResource(R.string.system_about_pin_prompt), style = t.body, color = c.textMuted)
            Row(
                Modifier.fillMaxWidth().semantics { contentDescription = progressDesc },
                horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
            ) {
                repeat(entry.length) { i ->
                    val filled = i < entry.digits.length
                    Box(
                        Modifier
                            .size(22.dp)
                            .background(
                                when {
                                    filled && entry.wrongPin -> c.error
                                    filled -> c.strong
                                    entry.wrongPin -> c.errorSoft
                                    else -> c.surfaceMuted
                                },
                                CircleShape,
                            ),
                    )
                }
            }
            val message = when {
                entry.phase == PinPhase.LockedOut -> stringResource(R.string.system_about_pin_locked, entry.lockoutSeconds)
                entry.wrongPin -> stringResource(R.string.system_about_pin_wrong, entry.remainingAttempts)
                else -> null
            }
            Box(Modifier.height(28.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (message != null) TvText(message, style = t.bodyStrong, color = c.error, maxLines = 1)
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                Modifier.width(420.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                for (row in 0 until 4) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (col in 0 until 3) {
                            val index = row * 3 + col
                            val digit = when {
                                index < 9 -> index + 1
                                index == 10 -> 0
                                else -> null
                            }
                            when {
                                digit != null -> PadKey(
                                    label = digit.toString(),
                                    description = digit.toString(),
                                    modifier = Modifier.weight(1f),
                                    requester = if (digit == 5) five else null,
                                ) { reduce(PinEvent.Digit(digit)) }
                                index == 9 -> PadKey(
                                    label = null,
                                    description = stringResource(R.string.system_about_pin_erase),
                                    modifier = Modifier.weight(1f),
                                    requester = null,
                                ) { reduce(PinEvent.Backspace) }
                                else -> Box(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            }
            TvText(stringResource(R.string.system_about_dialog_back), style = t.meta, color = c.textMuted)
        }
    }
}

@Composable
private fun PadKey(
    label: String?,
    description: String,
    modifier: Modifier,
    requester: FocusRequester?,
    onClick: () -> Unit,
) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = description,
        modifier = modifier.height(72.dp),
        radius = Radii.panel,
        ringGap = 4.dp,
        restColor = c.surface,
        focusRequester = requester,
        contentAlignment = Alignment.Center,
    ) { focused ->
        val fg = if (focused) c.onStrong else c.text
        if (label != null) TvText(label, style = TvShotTheme.typography.clockM, color = fg, maxLines = 1)
        else TvIcon(LockIcons.Backspace, fg, size = 30.dp)
    }
}
