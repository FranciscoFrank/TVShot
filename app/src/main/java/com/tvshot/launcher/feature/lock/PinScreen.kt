package com.tvshot.launcher.feature.lock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.design.AnimationMode
import com.tvshot.launcher.core.design.IconButton
import com.tvshot.launcher.core.design.LocalAnimationMode
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.VerticalDivider

/**
 * «Режим лаунчера» з введенням PIN (Pin.dc.html, LN-3.3). Ліворуч картки режимів, праворуч
 * крапки й клавіатура 3×4. Цифри вводяться D-pad'ом по клавіатурі й цифровими кнопками пульта
 * (`KEYCODE_0..9`, обробляються на корені: клавіші лише передають OK). Стартовий фокус на «5».
 * Колір помилки в токенах відсутній: помилка = тряска крапок (graphicsLayer, не в «Вимкнених»
 * анімаціях), товстіший контур і текстове повідомлення.
 */
@Composable
fun PinScreen(state: PinUiState, actions: PinActions, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val sp = TvShotTheme.spacing
    val t = TvShotTheme.typography
    val headerStyle = remember(t) { t.titleL.copy(fontSize = 44.sp, lineHeight = 52.sp) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .onKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                val code = e.nativeKeyEvent.keyCode
                val digit = PinKeys.digitOf(code)
                when {
                    digit != null -> { actions.onDigit(digit); true }
                    PinKeys.isBackspace(code) -> { actions.onBackspace(); true }
                    else -> false
                }
            }
            .padding(horizontal = sp.safeHorizontal, vertical = sp.safeVertical),
        verticalArrangement = Arrangement.spacedBy(sp.xxl),
    ) {
        Row(
            Modifier.height(72.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            IconButton(TvIcons.Back, "Назад", actions.onBack)
            TvText("Режим лаунчера", style = headerStyle, maxLines = 1)
        }
        Row(
            Modifier.weight(1f).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(80.dp),
        ) {
            Column(Modifier.weight(1f).widthIn(max = 720.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                ModeCard(
                    icon = LockIcons.Home,
                    name = "Простий",
                    description = "Тільки застосунки, медіа й трансляція. Нічого не можна випадково зламати — для всієї родини.",
                    current = state.mode == LauncherModeUi.Simple,
                    showPinBadge = false,
                )
                ModeCard(
                    icon = LockIcons.Sliders,
                    name = "Розширений",
                    description = "Рядок стану, редагування «Головного», приховані застосунки, технічні налаштування. " +
                        "Повертається в «Простий» сам через 10 хв без дій.",
                    current = state.mode == LauncherModeUi.Advanced,
                    showPinBadge = true,
                )
            }
            VerticalDivider(Modifier.padding(vertical = 0.dp))
            PinPad(state, actions, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ModeCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    name: String,
    description: String,
    current: Boolean,
    showPinBadge: Boolean,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val nameStyle = remember(t) { t.titleL.copy(fontSize = 30.sp, lineHeight = 38.sp) }
    val descStyle = remember(t) { t.body.copy(fontSize = 19.sp, lineHeight = 29.sp) }
    val badgeStyle = remember(t) { t.meta.copy(fontSize = 14.sp, lineHeight = 18.sp) }
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.surface, shape)
            .border(2.dp, if (current) c.strong else c.outline, shape)
            .semantics(mergeDescendants = true) {
                contentDescription = if (current) "$name, увімкнено зараз" else name
            }
            .padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                TvIcon(icon, c.text, size = 28.dp)
                TvText(name, style = nameStyle, maxLines = 1)
            }
            if (current || showPinBadge) {
                val fg = if (current) c.onStrong else c.text
                Row(
                    modifier = Modifier
                        .background(if (current) c.strong else c.surfaceMuted, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TvIcon(if (current) LockIcons.Check else LockIcons.Lock, fg, size = 16.dp)
                    TvText(if (current) "зараз" else "PIN", style = badgeStyle, color = fg, maxLines = 1)
                }
            }
        }
        TvText(description, style = descStyle, color = c.textMuted)
    }
}

@Composable
private fun PinPad(state: PinUiState, actions: PinActions, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val titleStyle = remember(t) { t.titleL.copy(fontSize = 34.sp, lineHeight = 42.sp) }
    val subStyle = remember(t) { t.body.copy(fontSize = 19.sp) }
    val entry = state.entry
    val five = remember { FocusRequester() }
    LaunchedEffect(Unit) { five.requestInitialFocus() }

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(34.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            TvText(state.title, style = titleStyle, maxLines = 1)
            TvText(state.subtitle, style = subStyle, color = c.textMuted, maxLines = 1)
        }
        PinDots(
            length = entry.length,
            filled = entry.digits.length,
            wrong = entry.wrongPin,
            shakeKey = if (entry.wrongPin) entry.failedAttempts else 0,
        )
        PinMessage(entry)
        Column(
            modifier = Modifier.width(420.dp).focusGroup().focusRestorer(five),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            for (row in 0 until 4) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    for (col in 0 until 3) {
                        val index = row * 3 + col
                        val key = when {
                            index < 9 -> PadKey.Digit(index + 1)
                            index == 9 -> PadKey.Backspace
                            index == 10 -> PadKey.Digit(0)
                            else -> PadKey.Confirm
                        }
                        PinKey(
                            key = key,
                            actions = actions,
                            modifier = Modifier.weight(1f),
                            focusRequester = if (key == PadKey.Digit(5)) five else null,
                        )
                    }
                }
            }
        }
        TvText("можна набирати й цифрами пульта", style = t.meta.copy(fontSize = 15.sp), color = c.textMuted, maxLines = 1)
    }
}

private sealed interface PadKey {
    data class Digit(val value: Int) : PadKey
    data object Backspace : PadKey
    data object Confirm : PadKey
}

@Composable
private fun PinKey(key: PadKey, actions: PinActions, modifier: Modifier, focusRequester: FocusRequester?) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val keyStyle = remember(t) { t.clock.copy(fontSize = 40.sp, lineHeight = 48.sp, letterSpacing = 0.sp) }
    val (description, onClick) = when (key) {
        is PadKey.Digit -> key.value.toString() to { actions.onDigit(key.value) }
        PadKey.Backspace -> "Стерти" to actions.onBackspace
        PadKey.Confirm -> "Підтвердити" to actions.onConfirm
    }
    TvFocusSurface(
        onClick = onClick,
        contentDescription = description,
        modifier = modifier.height(96.dp),
        radius = 24.dp,
        ringGap = 4.dp,
        restColor = if (key == PadKey.Confirm) c.surfaceMuted else c.surface,
        focusRequester = focusRequester,
        contentAlignment = Alignment.Center,
    ) { focused ->
        val fg = if (focused) c.onStrong else c.text
        when (key) {
            is PadKey.Digit -> TvText(key.value.toString(), style = keyStyle, color = fg, maxLines = 1)
            PadKey.Backspace -> TvIcon(LockIcons.Backspace, fg, size = 30.dp)
            PadKey.Confirm -> TvIcon(LockIcons.Check, fg, size = 30.dp)
        }
    }
}

/** Крапки введеного PIN. Тряска при помилці: лише `graphicsLayer`, не в режимі «Вимкнені». */
@Composable
private fun PinDots(length: Int, filled: Int, wrong: Boolean, shakeKey: Int) {
    val c = TvShotTheme.colors
    val mode = LocalAnimationMode.current
    val shake = remember { Animatable(0f) }
    LaunchedEffect(shakeKey) {
        if (shakeKey > 0 && mode != AnimationMode.Off) {
            shake.snapTo(0f)
            shake.animateTo(0f, keyframes {
                durationMillis = 320
                -14f at 60
                14f at 120
                -10f at 180
                8f at 240
            })
        }
    }
    val width = (length * 22 + (length - 1) * 22).dp
    Spacer(
        Modifier
            .size(width, 22.dp)
            .semantics { contentDescription = "Введено $filled з $length цифр" }
            .graphicsLayer { translationX = shake.value.dp.toPx() }
            .drawBehind {
                val d = 22.dp.toPx()
                val outlineWidth = (if (wrong) 3.dp else 2.dp).toPx()
                for (i in 0 until length) {
                    val center = Offset(d / 2 + i * 2 * d, d / 2)
                    if (i < filled) {
                        drawCircle(if (wrong) c.error else c.strong, d / 2, center)
                    } else {
                        drawCircle(
                            color = if (wrong) c.error else c.textMuted,
                            radius = d / 2 - outlineWidth / 2,
                            center = center,
                            style = Stroke(outlineWidth),
                        )
                    }
                }
            },
    )
}

/** Рядок повідомлення зарезервовано завжди, щоб клавіатура не стрибала при помилці. */
@Composable
private fun PinMessage(entry: PinEntryState) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val text = when {
        entry.phase == PinPhase.LockedOut -> "Забагато спроб. Спробуйте через ${entry.lockoutSeconds} с"
        entry.wrongPin -> "Невірний PIN. Залишилось спроб: ${entry.remainingAttempts}"
        else -> null
    }
    Box(Modifier.heightIn(min = 28.dp), contentAlignment = Alignment.Center) {
        if (text != null) {
            Row(
                modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = text },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TvIcon(LockIcons.Alert, c.error, size = 24.dp)
                TvText(text, style = t.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = c.error, maxLines = 1)
            }
        }
    }
}

internal suspend fun FocusRequester.requestInitialFocus() {
    repeat(5) {
        if (runCatching { requestFocus() }.getOrDefault(false)) return
        kotlinx.coroutines.delay(50)
    }
}

@Preview(name = "Pin light", widthDp = 1920, heightDp = 1080)
@Composable
private fun PinLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) { PinScreen(fakePinState(), PinActions.Noop) }
}

@Preview(name = "Pin dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun PinDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) { PinScreen(fakePinState(), PinActions.Noop) }
}

@Preview(name = "Pin error", widthDp = 1920, heightDp = 1080)
@Composable
private fun PinErrorPreview() {
    TvShotTheme(mode = ThemeMode.Light) { PinScreen(fakePinErrorState(), PinActions.Noop) }
}

@Preview(name = "Pin locked dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun PinLockedPreview() {
    TvShotTheme(mode = ThemeMode.Dark) { PinScreen(fakePinLockedState(), PinActions.Noop) }
}
