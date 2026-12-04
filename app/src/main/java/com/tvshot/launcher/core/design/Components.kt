package com.tvshot.launcher.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Плитка (макет Main): велика 300 dp заввишки, радіус 28, відступ 28, слот значка 68/r20;
 * мала: 150 dp, радіус 22, відступ 20, значок 48/r14. Ширину задає виклик.
 * [icon] отримує колір, що відповідає фокусу.
 */
@Composable
fun FocusTile(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    large: Boolean = true,
    icon: ImageVector? = null,
    contentDescription: String = if (subtitle != null) "$title, $subtitle" else title,
    onLongClick: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val pad = if (large) 28.dp else 20.dp
    val iconBox = if (large) 68.dp else 48.dp
    val iconRadius = if (large) 20.dp else 14.dp
    TvFocusSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        contentDescription = contentDescription,
        modifier = modifier.height(if (large) 300.dp else 150.dp),
        radius = if (large) Radii.tileLarge else Radii.tileSmall,
        focusRequester = focusRequester,
    ) { focused ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(iconBox)
                    .background(
                        if (focused) c.mid else c.surfaceMuted,
                        RoundedCornerShape(iconRadius),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (icon != null) {
                    TvIcon(icon, if (focused) c.onStrong else c.text, size = if (large) 36.dp else 26.dp)
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(
                    if (large) TvShotTheme.spacing.stackGapLarge else TvShotTheme.spacing.stackGap,
                ),
            ) {
                TvText(
                    title,
                    style = if (large) t.titleL else t.title,
                    color = if (focused) c.onStrong else c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    TvText(
                        subtitle,
                        style = t.meta,
                        color = if (focused) c.onStrongMuted else c.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Кнопка-пілюля заввишки 56 dp (як чипи верхньої панелі макета). `primary` = strong,
 * інакше surface з рамкою. Розмір відступу 28 dp за боків: припущення.
 */
@Composable
fun TvButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    leadingIcon: ImageVector? = null,
    contentDescription: String = text,
    onLongClick: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        contentDescription = contentDescription,
        modifier = modifier.height(56.dp),
        radius = PillRadius,
        restColor = if (primary) c.strong else c.surface,
        restBorder = if (primary) null else c.outline,
        focusRequester = focusRequester,
        contentAlignment = Alignment.Center,
    ) { focused ->
        val onStrong = focused || primary
        Row(
            modifier = Modifier.padding(horizontal = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap),
        ) {
            val fg = if (onStrong) c.onStrong else c.text
            if (leadingIcon != null) TvIcon(leadingIcon, fg, size = 26.dp)
            TvText(text, style = TvShotTheme.typography.title, color = fg, maxLines = 1)
        }
    }
}

/** Кругла кнопка зі значком: 64 dp, радіус 32 (макет: «Назад», «Налаштування»). */
@Composable
fun IconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    onLongClick: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        radius = Radii.circleButton,
        focusRequester = focusRequester,
        contentAlignment = Alignment.Center,
    ) { focused ->
        TvIcon(icon, if (focused) c.onStrong else c.text, size = 32.dp)
    }
}

/**
 * Чип заввишки 46 dp, радіус 14 (макет Settings). Вибраний = strong.
 * Відступи 14 dp за боків і 10 dp між значком і текстом з макета.
 */
@Composable
fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    contentDescription: String = text,
    focusRequester: FocusRequester? = null,
) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = contentDescription,
        modifier = modifier.height(46.dp),
        radius = Radii.chip,
        restColor = if (selected) c.strong else c.surface,
        restBorder = if (selected) null else c.outline,
        role = Role.Tab,
        focusRequester = focusRequester,
        contentAlignment = Alignment.Center,
    ) { focused ->
        val fg = if (focused || selected) c.onStrong else c.text
        Row(
            modifier = Modifier.padding(horizontal = TvShotTheme.spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap),
        ) {
            if (leadingIcon != null) TvIcon(leadingIcon, fg, size = 22.dp)
            TvText(text, style = TvShotTheme.typography.body, color = fg, maxLines = 1)
        }
    }
}

/** Горизонтальний роздільник: 2 dp, `outline`. */
@Composable
fun HorizontalDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(TvShotTheme.spacing.divider)
            .background(TvShotTheme.colors.outline),
    )
}

/** Вертикальний роздільник: 2 dp, `outline` (між сайдбаром і контентом). */
@Composable
fun VerticalDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxHeight()
            .width(TvShotTheme.spacing.divider)
            .background(TvShotTheme.colors.outline),
    )
}

/** Мітка секції: Plex Mono, верхній регістр, за замовчуванням `textMuted` (макет: «ЗАСТОСУНКИ ПІД PIN»). Відступи задає викликач. */
@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = TvShotTheme.colors.textMuted,
) {
    TvText(
        text,
        modifier = modifier,
        style = TvShotTheme.typography.label,
        color = color,
        uppercase = true,
    )
}
