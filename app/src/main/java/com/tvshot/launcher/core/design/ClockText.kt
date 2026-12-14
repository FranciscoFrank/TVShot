package com.tvshot.launcher.core.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer

/**
 * Час, що не смикається (LN-12.13): кожна цифра стоїть у клітинці ширини найширшої цифри, тож
 * зміна секунд чи хвилин не змінює ширину рядка й не зсуває годинник. Табличні цифри шрифту
 * (`tnum`) не підходять: у Fixel вони з перекресленим нулем. Двокрапки й пробіли лишаються
 * своєї ширини. Для читачів екрана рядок цілий.
 */
@Composable
fun ClockText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = TvShotTheme.colors.text,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val cell = remember(style, density) {
        val px = DIGITS.maxOf { measurer.measure(it.toString(), style, maxLines = 1).size.width }
        with(density) { px.toDp() }
    }
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = text },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (ch in text) {
            if (ch in DIGITS) {
                Box(Modifier.width(cell), contentAlignment = Alignment.Center) {
                    TvText(ch.toString(), style = style, color = color, maxLines = 1)
                }
            } else {
                TvText(ch.toString(), style = style, color = color, maxLines = 1)
            }
        }
    }
}

private const val DIGITS = "0123456789"
