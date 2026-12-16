package com.tvshot.launcher.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.tvshot.launcher.R

/** Висота згасання внизу прокручуваного списку (LN-25.15/25.18/25.19). */
val ScrollShadeHeight: Dp = 112.dp

/** Висота згасання зверху, коли вище є сховані пункти. */
val ScrollShadeTopHeight: Dp = 40.dp

/** Скільки місця знизу списку займає підказка [MoreBelowCue] разом зі згасанням. */
val MoreBelowReserve: Dp = ScrollShadeHeight + 8.dp

/** Поле зверху під згасання, щоб рядок у фокусі при гортанні вгору не тонув у ньому. */
val MoreAboveReserve: Dp = ScrollShadeTopHeight + 8.dp

/** Колір згасання — тло екрана: вміст розчиняється в ньому без видимих країв (LN-25.19). */
@Composable
fun scrollShadeColor(): Color = TvShotTheme.colors.bg

/**
 * Згасання країв прокручуваного списку (LN-25.15/25.19): унизу, поки [canScrollForward], і зверху,
 * поки [canScrollBackward], вміст плавно переходить у [color] (тло екрана). Без затемнення:
 * темна тінь давала прямокутник із жорсткими краями поверх тла. Стан читається у фазі малювання,
 * тож прокрутка не перекомпоновує екран і не перераховує layout.
 */
fun Modifier.scrollShade(
    color: Color,
    canScrollBackward: () -> Boolean,
    canScrollForward: () -> Boolean,
    bottom: Dp = ScrollShadeHeight,
    top: Dp = ScrollShadeTopHeight,
): Modifier = drawWithContent {
    drawContent()
    if (canScrollForward()) {
        val h = bottom.toPx().coerceAtMost(size.height)
        drawRect(
            brush = Brush.verticalGradient(
                0f to color.copy(alpha = 0f),
                0.55f to color.copy(alpha = 0.8f),
                1f to color,
                startY = size.height - h,
                endY = size.height,
            ),
            topLeft = Offset(0f, size.height - h),
            size = Size(size.width, h),
        )
    }
    if (canScrollBackward()) {
        val h = top.toPx().coerceAtMost(size.height)
        drawRect(
            brush = Brush.verticalGradient(0f to color, 1f to color.copy(alpha = 0f), startY = 0f, endY = h),
            size = Size(size.width, h),
        )
    }
}

/** Скільки елементів списку нижче останнього видимого; 0 = кінець. Чиста логіка. */
fun hiddenBelow(totalItems: Int, lastVisibleIndex: Int?): Int =
    if (lastVisibleIndex == null) 0 else (totalItems - 1 - lastVisibleIndex).coerceAtLeast(0)

/**
 * Акцентний чип «ще N нижче ▾» над тінню (LN-25.18): тінь сама по собі на приставці майже не видно.
 * Нефокусований, без озвучення (кількість пунктів і так озвучує список). Ставити в `Box` поверх списку.
 */
@Composable
fun BoxScope.MoreBelowCue(state: LazyListState, modifier: Modifier = Modifier) {
    val more by remember(state) {
        derivedStateOf {
            if (!state.canScrollForward) 0 else {
                val info = state.layoutInfo
                // Частково видимий останній рядок теж «нижче»: його ще треба догорнути.
                val last = info.visibleItemsInfo.lastOrNull { it.offset + it.size <= info.viewportEndOffset }?.index
                hiddenBelow(info.totalItemsCount, last).coerceAtLeast(1)
            }
        }
    }
    if (more == 0) return
    val c = TvShotTheme.colors
    val shape = RoundedCornerShape(PillRadius)
    Row(
        modifier = modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 6.dp)
            .shadow(8.dp, shape)
            .background(c.strong, shape)
            .padding(start = 16.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
            .clearAndSetSemantics { },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TvText(stringResource(R.string.core_scroll_more_below, more), style = TvShotTheme.typography.metaS, color = c.onStrong, maxLines = 1)
        TvIcon(TvIcons.ChevronDown, c.onStrong, size = 18.dp)
    }
}

