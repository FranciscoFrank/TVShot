package com.tvshot.launcher.feature.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/** Наступне значення повзунка на ◄/►; `null` = клавіша не для повзунка (фокус іде далі). */
internal fun sliderStep(value: Int, range: IntRange, right: Boolean): Int? = when {
    right -> (value + 1).coerceAtMost(range.last)
    value > range.first -> value - 1
    // На мінімумі ◄ не поглинається: фокус переходить у сайдбар, як з інших рядків.
    else -> null
}

/**
 * Рядок «назва + повзунок» для пульта (LN-12.14): ◄/► змінюють значення на крок, підпис праворуч
 * показує його. Трек і заповнення малюються в `Canvas` (без перерахунку layout), заповнення —
 * акцентом `mid`, як прогрес.
 */
@Composable
internal fun SliderSettingRow(
    title: String,
    value: Int,
    range: IntRange,
    valueLabel: String,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val c = TvShotTheme.colors
    FocusWithinRow(modifier) {
        RowTitle(title, subtitle, Modifier.weight(1f, fill = false).padding(end = TvShotTheme.spacing.l))
        TvFocusSurface(
            onClick = {},
            contentDescription = "$title: $valueLabel",
            modifier = Modifier.onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val right = when (e.key) {
                    Key.DirectionRight -> true
                    Key.DirectionLeft -> false
                    else -> return@onPreviewKeyEvent false
                }
                val next = sliderStep(value, range, right) ?: return@onPreviewKeyEvent false
                if (next != value) onChange(next)
                true
            },
            radius = Radii.chip,
            scale = 1f,
            restColor = c.surfaceMuted,
            restBorder = null,
            focusedColor = c.surfaceMuted,
            showRing = false,
            shadowElevation = 0.dp,
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val fraction = (value - range.first).toFloat() / (range.last - range.first).coerceAtLeast(1)
                Canvas(Modifier.width(260.dp).size(width = 260.dp, height = 24.dp)) {
                    val track = 8.dp.toPx()
                    val y = (size.height - track) / 2
                    val knob = size.height / 2
                    val usable = size.width - knob * 2
                    drawRoundRect(c.outline, Offset(0f, y), Size(size.width, track), CornerRadius(track / 2))
                    val x = knob + usable * fraction
                    drawRoundRect(c.mid, Offset(0f, y), Size(x, track), CornerRadius(track / 2))
                    drawCircle(c.strong, radius = knob, center = Offset(x, size.height / 2))
                    drawCircle(c.soft, radius = knob, center = Offset(x, size.height / 2), style = Stroke(2.dp.toPx()))
                }
                TvText(valueLabel, style = TvShotTheme.typography.metric, color = c.text)
            }
        }
    }
}
