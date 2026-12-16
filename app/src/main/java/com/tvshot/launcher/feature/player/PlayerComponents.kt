package com.tvshot.launcher.feature.player

import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.PillRadius
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/** Масштаб фокуса круглих кнопок плеєра (макет Video / Music: 1.08). */
private const val ControlFocusScale = 1.08f

/**
 * Кругла кнопка плеєра: 60 dp (головна 76 dp), підкладка `surfaceMuted`, головна й сфокусована = `strong`.
 * [selected] додає рамку `strong` і `stateDescription` (перемішування, повтор).
 */
@Composable
internal fun RoundControl(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    selected: Boolean = false,
    size: Dp = 60.dp,
    iconSize: Dp = 26.dp,
    focusRequester: FocusRequester? = null,
) {
    val c = TvShotTheme.colors
    val onText = stringResource(R.string.player_state_on)
    TvFocusSurface(
        onClick = onClick,
        hint = com.tvshot.launcher.core.design.HintKind.Player,
        contentDescription = contentDescription,
        modifier = modifier
            .size(size)
            .semantics { if (selected) stateDescription = onText },
        radius = size / 2,
        scale = ControlFocusScale,
        restColor = if (primary) c.strong else c.surfaceMuted,
        restBorder = if (selected && !primary) c.strong else null,
        shadowElevation = 12.dp,
        focusRequester = focusRequester,
        contentAlignment = Alignment.Center,
    ) { focused ->
        TvIcon(icon, if (focused || primary) c.onStrong else c.text, size = iconSize)
    }
}

/** Чип керування «значок + назва + значення» заввишки 56 dp (Звук, Субтитри, Швидкість). */
@Composable
internal fun PillControl(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    TvFocusSurface(
        onClick = onClick,
        contentDescription = stringResource(R.string.player_pill_description, label, value),
        hint = com.tvshot.launcher.core.design.HintKind.Player,
        modifier = modifier.height(56.dp),
        radius = PillRadius,
        restColor = c.surfaceMuted,
        restBorder = null,
        shadowElevation = 12.dp,
        focusRequester = focusRequester,
        contentAlignment = Alignment.Center,
    ) { focused ->
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TvIcon(icon, if (focused) c.onStrong else c.text, size = 22.dp)
            TvText(label, style = t.body, color = if (focused) c.onStrong else c.text, maxLines = 1)
            TvText(value, style = t.meta, color = if (focused) c.onStrongMuted else c.textMuted, maxLines = 1)
        }
    }
}

/**
 * Фокусована смужка перемотування. ◀/▶ зсувають позицію ([seekStepMs]: [baseStepMs] → 30 → 60 с
 * за утримання), ↑/↓ виходять із компонента. Ручка видна, коли [knobAlways] або смужка у фокусі;
 * кільце фокуса навколо ручки малюється, а не вкладається в layout.
 */
@Composable
internal fun SeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    knobAlways: Boolean = true,
    focusRequester: FocusRequester? = null,
    baseStepMs: Long = 10_000L,
) {
    val c = TvShotTheme.colors
    var focused by remember { mutableStateOf(false) }
    val base by rememberUpdatedState(baseStepMs)
    val position by rememberUpdatedState(positionMs)
    val duration by rememberUpdatedState(durationMs)
    val seek by rememberUpdatedState(onSeekTo)
    val fraction = fractionOf(positionMs, durationMs)
    val state = stringResource(R.string.player_seek_state, formatClock(positionMs), formatClock(durationMs))

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .onKeyEvent { e ->
                val dir = when (e.nativeKeyEvent.keyCode) {
                    android.view.KeyEvent.KEYCODE_DPAD_LEFT -> -1
                    android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> 1
                    else -> 0
                }
                if (dir == 0) return@onKeyEvent false
                if (e.type == KeyEventType.KeyDown) {
                    val step = seekStepMs(e.nativeKeyEvent.repeatCount, base)
                    seek(seekBy(position, dir * step, duration))
                }
                true
            }
            .semantics {
                this.contentDescription = contentDescription
                stateDescription = state
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                setProgress { f ->
                    seek((f.coerceIn(0f, 1f) * duration).toLong())
                    true
                }
            }
            .drawBehind {
                val th = 8.dp.toPx()
                val top = (size.height - th) / 2f
                val r = CornerRadius(th / 2f)
                drawRoundRect(c.outline, Offset(0f, top), Size(size.width, th), r)
                val x = size.width * fraction
                if (x > 0f) drawRoundRect(c.mid, Offset(0f, top), Size(x, th), r)
                if (knobAlways || focused) {
                    val kr = (if (focused) 14.dp else 11.dp).toPx()
                    val cy = size.height / 2f
                    drawCircle(c.surface, kr, Offset(x, cy))
                    drawCircle(c.strong, kr - 3.dp.toPx(), Offset(x, cy))
                    if (focused) {
                        val rw = 3.dp.toPx()
                        drawCircle(c.soft, kr + 4.dp.toPx() + rw / 2f, Offset(x, cy), style = Stroke(rw))
                    }
                }
            },
    )
}

/**
 * Панель помилки відтворення на `errorSoft` з рамкою й текстом `error`. Кнопка «Назад» (якщо
 * [onBack] не `null`) має стартовий фокус; без неї панель лише інформує.
 */
@Composable
internal fun PlayerErrorPanel(
    title: String,
    message: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val back = remember { FocusRequester() }
    if (onBack != null) RequestInitialFocus(back)
    val shape = RoundedCornerShape(Radii.cardLarge)
    Column(
        modifier = modifier
            .widthIn(max = 880.dp)
            .background(c.errorSoft, shape)
            .border(2.dp, c.error, shape)
            .padding(horizontal = 48.dp, vertical = 40.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$title. $message" },
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        TvText(title, style = t.titleL, color = c.error)
        TvText(message, style = t.bodyL, color = c.error)
        if (onBack != null) TvFocusSurface(
            onClick = onBack,
            contentDescription = stringResource(R.string.player_back),
            modifier = Modifier.height(56.dp),
            radius = PillRadius,
            restColor = c.surface,
            restBorder = c.error,
            shadowElevation = 12.dp,
            focusRequester = back,
            contentAlignment = Alignment.Center,
        ) { focused ->
            Row(
                Modifier.padding(horizontal = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TvIcon(TvIcons.Back, if (focused) c.onStrong else c.text, size = 22.dp)
                TvText(stringResource(R.string.player_back), style = t.bodyStrong, color = if (focused) c.onStrong else c.text, maxLines = 1)
            }
        }
    }
}
