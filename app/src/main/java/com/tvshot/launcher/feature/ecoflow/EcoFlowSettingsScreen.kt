package com.tvshot.launcher.feature.ecoflow

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.Chip
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.ScreenHeader
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.feature.input.typeTarget
import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.asString

/** Що показати на екрані станції. */
data class EcoFlowSettingsState(
    /** Збережений акаунт: e-mail і серійний номер; `null` — станцію не під'єднано. */
    val email: String?,
    val serialNumber: String?,
    /** Рядок стану («87 % · очікування», «не відповідає», «невірний пароль»). */
    val status: UiText?,
    val busy: Boolean,
    val error: UiText?,
)

/**
 * «Зарядна станція EcoFlow» (LN-25.3.1): вхід акаунтом застосунку EcoFlow і серійний номер станції.
 * Пароль показується лише масками; OK на полі відкриває клавіатуру, як у діалозі Wi-Fi.
 */
@Composable
fun EcoFlowSettingsScreen(
    state: EcoFlowSettingsState,
    clockText: String,
    onSignIn: (email: String, password: String, serial: String) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val sp = TvShotTheme.spacing
    BackHandler(onBack = onBack)
    var email by remember(state.email) { mutableStateOf(TextFieldValue(state.email.orEmpty())) }
    var password by remember { mutableStateOf(TextFieldValue("")) }
    var serial by remember(state.serialNumber) { mutableStateOf(TextFieldValue(state.serialNumber.orEmpty())) }
    var shown by remember { mutableStateOf(false) }
    val first = remember { FocusRequester() }
    RequestInitialFocus(first)
    val canSubmit = !state.busy && EcoFlowForm.valid(email.text, password.text, serial.text)
    val submit = { if (canSubmit) onSignIn(email.text, password.text, serial.text) }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .padding(horizontal = sp.safeHorizontal, vertical = sp.safeVertical),
        verticalArrangement = Arrangement.spacedBy(sp.xxl),
    ) {
        ScreenHeader(title = stringResource(R.string.ecoflow_title), onBack = onBack) {
            TvText(clockText, style = t.clockM)
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(sp.xxl)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(sp.l)) {
                Field(stringResource(R.string.ecoflow_field_email), email, { email = it }, KeyboardType.Email, requester = first)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sp.m)) {
                    Field(
                        stringResource(R.string.ecoflow_field_password),
                        password, { password = it }, KeyboardType.Password,
                        masked = !shown, modifier = Modifier.weight(1f),
                    )
                    Chip(
                        text = stringResource(if (shown) R.string.ecoflow_hide else R.string.ecoflow_show),
                        selected = shown,
                        onClick = { shown = !shown },
                        contentDescription = stringResource(if (shown) R.string.ecoflow_hide_description else R.string.ecoflow_show_description),
                    )
                }
                Field(stringResource(R.string.ecoflow_field_serial), serial, { serial = it }, KeyboardType.Ascii, onDone = submit)
                when {
                    state.busy -> TvText(stringResource(R.string.ecoflow_signing_in), style = t.bodyS, color = c.textMuted)
                    state.error != null -> TvText(state.error.asString(), style = t.bodyS, color = c.error)
                    state.status != null -> TvText(state.status.asString(), style = t.body)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(sp.m)) {
                    TvButton(
                        text = stringResource(if (state.email != null) R.string.ecoflow_sign_in_again else R.string.ecoflow_sign_in),
                        onClick = submit,
                        primary = true,
                        contentDescription = stringResource(R.string.ecoflow_sign_in_description),
                    )
                    if (state.email != null) {
                        TvButton(text = stringResource(R.string.ecoflow_sign_out), onClick = { if (!state.busy) onSignOut() })
                    }
                }
            }
            Column(Modifier.width(400.dp)) {
                HintCard(
                    title = stringResource(R.string.ecoflow_hint_title),
                    paragraphs = listOf(
                        stringResource(R.string.ecoflow_hint_account),
                        stringResource(R.string.ecoflow_hint_island),
                        stringResource(R.string.ecoflow_hint_password),
                    ),
                )
            }
        }
    }
}

/** Перевірка форми; чиста логіка. Пароль обов'язковий: без нього не увійти. */
object EcoFlowForm {
    fun valid(email: String, password: String, serial: String): Boolean =
        email.trim().let { it.length >= 5 && '@' in it && '.' in it.substringAfter('@') } &&
            password.isNotEmpty() &&
            serial.trim().length >= 8
}

@Composable
@OptIn(ExperimentalComposeUiApi::class)
private fun Field(
    label: String,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    type: KeyboardType,
    modifier: Modifier = Modifier,
    masked: Boolean = false,
    requester: FocusRequester = remember { FocusRequester() },
    onDone: () -> Unit = {},
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    var focused by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val shape = RoundedCornerShape(Radii.settingRow)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TvText(label, style = t.meta, color = c.textMuted)
        Row(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .background(c.surface, shape)
                .border(if (focused) 3.dp else 2.dp, if (focused) c.strong else c.outline, shape)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                visualTransformation = if (masked) PasswordVisualTransformation() else VisualTransformation.None,
                textStyle = t.title.copy(color = c.text),
                cursorBrush = SolidColor(c.text),
                keyboardOptions = KeyboardOptions(keyboardType = type, imeAction = ImeAction.Done),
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
                    .typeTarget(requester)
                    .focusRequester(requester)
                    .onFocusChanged { focused = it.isFocused }
                    .semantics { contentDescription = label },
            )
        }
    }
}
