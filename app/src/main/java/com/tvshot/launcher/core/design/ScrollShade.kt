package com.tvshot.launcher.core.design

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Висота тіні внизу прокручуваного списку (LN-25.15). */
val ScrollShadeHeight: Dp = 32.dp

/**
 * М'яка тінь унизу прокручуваного списку (LN-25.15): видно, що нижче є ще пункти. Малюється поверх
 * вмісту градієнтом до кольору тла [color], лише поки [canScrollForward] = `true`. Стан читається у
 * фазі малювання, тож прокрутка не перекомпоновує екран і не перераховує layout.
 */
fun Modifier.scrollShade(
    color: Color,
    height: Dp = ScrollShadeHeight,
    canScrollForward: () -> Boolean,
): Modifier = drawWithContent {
    drawContent()
    if (canScrollForward()) {
        val h = height.toPx().coerceAtMost(size.height)
        drawRect(
            brush = Brush.verticalGradient(
                0f to color.copy(alpha = 0f),
                1f to color,
                startY = size.height - h,
                endY = size.height,
            ),
            topLeft = Offset(0f, size.height - h),
            size = Size(size.width, h),
        )
    }
}
