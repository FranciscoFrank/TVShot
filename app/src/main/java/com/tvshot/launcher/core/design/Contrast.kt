package com.tvshot.launcher.core.design

import androidx.compose.ui.graphics.Color
import kotlin.math.pow

/** Відносна яскравість за WCAG 2.x (sRGB). */
internal fun relativeLuminance(color: Color): Double {
    fun channel(c: Float): Double {
        val v = c.toDouble()
        return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
}

/** Коефіцієнт контрасту WCAG від 1 до 21 (колір ігнорує альфу). */
fun contrastRatio(fg: Color, bg: Color): Double {
    val a = relativeLuminance(fg)
    val b = relativeLuminance(bg)
    return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
}
