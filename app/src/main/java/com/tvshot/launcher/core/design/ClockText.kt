package com.tvshot.launcher.core.design

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer

/**
 * Час, що не смикається (LN-12.13): кожна цифра стоїть у клітинці ширини найширшої цифри, тож
 * зміна секунд чи хвилин не змінює ширину рядка й не зсуває годинник. Табличні цифри шрифту
 * (`tnum`) не підходять: у Fixel вони з перекресленим нулем. Двокрапки й пробіли лишаються
 * своєї ширини. Для читачів екрана рядок цілий.
 *
 * Один вузол без дочірніх текстів (LN-17.5): кожен символ вимірюється один раз (кеш
 * [rememberTextMeasurer]), а тік годинника лише малює готові розкладки. Раніше кожна цифра була
 * окремим текстом, і щосекундний тік на CPU у спокої (100–250 МГц) коштував кадр ~30 мс.
 */
@Composable
fun ClockText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = TvShotTheme.colors.text,
) {
    // Цифри, двокрапка, пробіл і кілька літер AM/PM уміщаються в кеш без витіснення.
    val measurer = rememberTextMeasurer(cacheSize = 24)
    val density = LocalDensity.current
    val resolved = remember(style, color) { style.copy(color = color) }
    val cell = remember(resolved, density) {
        DIGITS.maxOf { measurer.measure(it.toString(), resolved, maxLines = 1).size.width }
    }
    val glyphs = remember(text, resolved, density) {
        text.map { measurer.measure(it.toString(), resolved, maxLines = 1) }
    }
    val widths = remember(glyphs, cell) {
        IntArray(text.length) { i -> if (text[i] in DIGITS) cell else glyphs[i].size.width }
    }
    val height = glyphs.maxOfOrNull { it.size.height } ?: 0
    val sizeDp = with(density) { Pair(widths.sum().toDp(), height.toDp()) }
    Spacer(
        modifier
            .clearAndSetSemantics { contentDescription = text }
            .size(sizeDp.first, sizeDp.second)
            .drawBehind {
                var x = 0f
                for (i in glyphs.indices) {
                    val g = glyphs[i]
                    drawText(g, topLeft = Offset(x + (widths[i] - g.size.width) / 2f, (height - g.size.height) / 2f))
                    x += widths[i]
                }
            },
    )
}

private const val DIGITS = "0123456789"
