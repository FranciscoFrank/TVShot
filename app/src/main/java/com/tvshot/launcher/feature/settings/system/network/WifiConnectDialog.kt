package com.tvshot.launcher.feature.settings.system.network

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.feature.settings.system.dotJoin
import com.tvshot.launcher.core.design.Chip
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.feature.input.typeTarget
import com.tvshot.launcher.feature.media.DialogPanel

/** Стан підключення в діалозі. */
sealed interface WifiConnectState {
    data object Idle : WifiConnectState
    data object Connecting : WifiConnectState
    data class Error(val message: UiText) : WifiConnectState
}

/**
 * Діалог «DlgWifi»: пароль (маска, чип «показати»), «Скасувати» / «Підключити». Збережена чи відкрита
 * мережа підключається без пароля, тож поле тоді не показується. Фокус стартує на полі пароля
 * (або на «Підключити», якщо пароль не потрібен); OK на полі відкриває клавіатуру.
 */
@Composable
internal fun WifiConnectDialog(
    network: WifiNetwork,
    state: WifiConnectState,
    onConnect: (password: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    val needsPassword = !network.saved && network.security != WifiSecurity.Open
    val busy = state is WifiConnectState.Connecting
    var value by remember { mutableStateOf(TextFieldValue("")) }
    var shown by remember { mutableStateOf(false) }
    val start = remember { FocusRequester() }
    val confirm = remember { FocusRequester() }
    RequestInitialFocus(if (needsPassword) start else confirm)
    BackHandler(enabled = !busy, onBack = onDismiss)
    val canSubmit = !busy && (!needsPassword || NetworkLogic.passwordValid(network.security, value.text))
    DialogPanel {
        TvText(network.ssid, style = t.title, maxLines = 1)
        TvText(
            dotJoin(listOf(network.securityText, NetworkLogic.signalWord(network.level))).asString(),
            style = t.meta,
            color = c.textMuted,
        )
        if (network.security == WifiSecurity.Enterprise) {
            TvText(stringResource(R.string.system_network_dialog_enterprise), style = t.bodyS, color = c.error)
        } else if (needsPassword) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m)) {
                PasswordField(
                    value = value,
                    onValueChange = { value = it },
                    masked = !shown,
                    onDone = { if (canSubmit) onConnect(value.text) },
                    requester = start,
                    down = confirm,
                    modifier = Modifier.weight(1f),
                )
                Chip(
                    text = stringResource(if (shown) R.string.system_network_dialog_hide else R.string.system_network_dialog_show),
                    selected = shown,
                    onClick = { shown = !shown },
                    contentDescription = stringResource(if (shown) R.string.system_network_dialog_hide_desc else R.string.system_network_dialog_show_desc),
                )
            }
            TvText(stringResource(R.string.system_network_dialog_keyboard_hint), style = t.meta, color = c.textMuted)
        }
        when (state) {
            WifiConnectState.Connecting -> TvText(stringResource(R.string.system_network_dialog_connecting), style = t.bodyS, color = c.textMuted)
            is WifiConnectState.Error -> TvText(state.message.asString(), style = t.bodyS, color = c.error)
            WifiConnectState.Idle -> Unit
        }
        Row(horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m)) {
            TvButton(text = stringResource(R.string.system_network_dialog_cancel), onClick = { if (!busy) onDismiss() })
            if (network.security != WifiSecurity.Enterprise) {
                TvButton(
                    text = stringResource(R.string.system_network_dialog_connect),
                    onClick = { if (canSubmit) onConnect(value.text) },
                    primary = true,
                    contentDescription = stringResource(R.string.system_network_dialog_connect_desc, network.ssid),
                    focusRequester = confirm,
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalComposeUiApi::class)
private fun PasswordField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    masked: Boolean,
    onDone: () -> Unit,
    requester: FocusRequester,
    down: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    var focused by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val passwordDesc = stringResource(R.string.system_network_dialog_password_desc)
    val shape = RoundedCornerShape(Radii.settingRow)
    Row(
        modifier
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
            visualTransformation = if (masked) PasswordVisualTransformation() else VisualTransformation.None,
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
                .semantics { contentDescription = passwordDesc },
        )
    }
}
