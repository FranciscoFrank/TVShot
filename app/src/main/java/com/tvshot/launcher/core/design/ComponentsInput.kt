package com.tvshot.launcher.core.design

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.tvshot.launcher.R

/** Візуал перемикача 64×36, радіус 18, ручка 28, відступ 4 (макет Settings). Не фокусується сам. */
@Composable
fun ToggleSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val mode = LocalAnimationMode.current
    val progress = remember { Animatable(if (checked) 1f else 0f) }
    LaunchedEffect(checked, mode) {
        val target = if (checked) 1f else 0f
        val spec = FocusPolicy.animationSpec(mode)
        if (spec == null) progress.snapTo(target) else progress.animateTo(target, spec)
    }
    val track = if (checked) c.mid else c.outline // колір вимкненого треку: припущення
    val knob = c.surface
    Box(
        modifier
            .size(64.dp, 36.dp)
            .drawBehind {
                drawRoundRect(track, cornerRadius = CornerRadius(18.dp.toPx()))
                val travel = 64.dp.toPx() - 28.dp.toPx() - 8.dp.toPx()
                drawRoundRect(
                    color = knob,
                    topLeft = Offset(4.dp.toPx() + travel * progress.value, 4.dp.toPx()),
                    size = Size(28.dp.toPx(), 28.dp.toPx()),
                    cornerRadius = CornerRadius(14.dp.toPx()),
                )
            },
    )
}

/** Окремий перемикач, фокусується сам: фокус дає кільце й scale, фон лишається кольором треку. */
@Composable
fun Toggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    val stateText = stringResource(if (checked) R.string.core_toggle_on else R.string.core_toggle_off)
    TvFocusSurface(
        onClick = { onCheckedChange(!checked) },
        contentDescription = contentDescription,
        modifier = modifier
            .size(64.dp, 36.dp)
            .semantics { stateDescription = stateText },
        radius = 18.dp,
        restColor = Color.Transparent,
        restBorder = null,
        focusedColor = Color.Transparent,
        shadowElevation = 0.dp,
        role = Role.Switch,
        focusRequester = focusRequester,
    ) { _ -> ToggleSwitch(checked) }
}

/**
 * Сегментований перемикач (макет Settings): підкладка surfaceMuted, відступ 5, радіус 18,
 * сегменти 42 dp, радіус 14, відступ 20, проміжок 4. ←/→ переходять між сегментами,
 * OK вибирає. Вибраний = strong; сфокусований невибраний = surface + кільце.
 */
@Composable
fun Segmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    val c = TvShotTheme.colors
    Row(
        modifier = modifier
            .background(c.surfaceMuted, RoundedCornerShape(18.dp))
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val selected = i == selectedIndex
            TvFocusSurface(
                onClick = { onSelect(i) },
                contentDescription = "$contentDescription: $label",
                modifier = Modifier.height(42.dp),
                radius = Radii.chip,
                scale = 1f,
                restColor = if (selected) c.strong else Color.Transparent,
                restBorder = null,
                focusedColor = if (selected) c.strong else c.surface,
                ringGap = 2.dp,
                shadowElevation = 0.dp,
                role = Role.RadioButton,
                focusRequester = if (i == selectedIndex) focusRequester else null,
                contentAlignment = Alignment.Center,
            ) { _ ->
                TvText(
                    label,
                    modifier = Modifier.padding(horizontal = 20.dp),
                    style = TvShotTheme.typography.body,
                    color = if (selected) c.onStrong else c.text,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Рядок налаштувань (макет Settings): мінімум 88 dp, радіус 22, відступ 28.
 * Увесь рядок є ціллю фокуса: surface із рамкою strong 2 dp і кільцем (без заливки й scale,
 * як у макеті). [trailing] отримує `focused`.
 */
@Composable
fun SettingRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    contentDescription: String = if (subtitle != null) "$title, $subtitle" else title,
    onLongClick: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    role: Role = Role.Button,
    trailing: (@Composable (focused: Boolean) -> Unit)? = null,
) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        contentDescription = contentDescription,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 88.dp),
        hint = if (role == Role.Button) HintKind.SettingsRow else null,
        radius = Radii.settingRow,
        scale = 1f,
        focusedColor = c.surface,
        focusedBorder = c.strong,
        shadowElevation = 0.dp,
        role = role,
        focusRequester = focusRequester,
        contentAlignment = Alignment.CenterStart,
    ) { focused ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = TvShotTheme.spacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TvText(title, style = TvShotTheme.typography.title, color = c.text)
                if (subtitle != null) {
                    TvText(subtitle, style = TvShotTheme.typography.meta, color = c.textMuted)
                }
            }
            if (trailing != null) {
                Box(Modifier.padding(start = TvShotTheme.spacing.xl)) { trailing(focused) }
            }
        }
    }
}

/** Рядок налаштувань із перемикачем: OK перемикає. */
@Composable
fun SettingToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    focusRequester: FocusRequester? = null,
) {
    val stateText = stringResource(if (checked) R.string.core_toggle_on else R.string.core_toggle_off)
    SettingRow(
        title = title,
        subtitle = subtitle,
        onClick = { onCheckedChange(!checked) },
        modifier = modifier.semantics { stateDescription = stateText },
        role = Role.Switch,
        focusRequester = focusRequester,
        trailing = { _ -> ToggleSwitch(checked) },
    )
}

/** Рядок налаштувань зі значенням і шевроном. */
@Composable
fun SettingValueRow(
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    focusRequester: FocusRequester? = null,
) {
    val c = TvShotTheme.colors
    SettingRow(
        title = title,
        subtitle = subtitle,
        contentDescription = "$title: $value",
        onClick = onClick,
        modifier = modifier,
        focusRequester = focusRequester,
        trailing = { _ ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.s),
            ) {
                TvText(value, style = TvShotTheme.typography.meta, color = c.textMuted)
                TvIcon(TvIcons.Chevron, c.textMuted, size = 24.dp)
            }
        },
    )
}
