package com.tvshot.launcher.feature.idle

import com.tvshot.launcher.core.design.Accent
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * «Під акцент» для фото (LN-12.9): переводить домінантний колір фото в найближчий акцент
 * зелено-жовтої гами (Олива, Мох, Хакі). Результат завжди один із трьох акцентів, тож синього чи
 * теракотового в заставці не з'явиться, хоч яким було фото. Чиста логіка, тестується в JVM.
 */
object IdleAccentPick {
    /** Відтінок (градуси) опорного кольору кожного акценту: `mid` Оливи, Моху, Хакі. */
    private val hues = mapOf(
        Accent.Khaki to 49f,
        Accent.Olive to 83f,
        Accent.Moss to 114f,
    )

    /** Менша насиченість = майже сірий колір: відтінку нема, лишається [fallback]. */
    private const val MIN_SATURATION = 0.12f

    /** Дуже темний або майже білий колір теж не має помітного відтінку. */
    private const val MIN_VALUE = 0.12f

    /** [rgb] — колір 0xRRGGBB (альфа ігнорується). Для безбарвного фото повертає [fallback]. */
    fun nearest(rgb: Int, fallback: Accent): Accent {
        val r = ((rgb shr 16) and 0xFF) / 255f
        val g = ((rgb shr 8) and 0xFF) / 255f
        val b = (rgb and 0xFF) / 255f
        val hi = max(r, max(g, b))
        val lo = min(r, min(g, b))
        val delta = hi - lo
        if (hi < MIN_VALUE || delta / hi < MIN_SATURATION) return fallback
        return hues.minBy { (_, h) -> hueDistance(hue(r, g, b, hi, delta), h) }.key
    }

    private fun hue(r: Float, g: Float, b: Float, hi: Float, delta: Float): Float {
        val h = when (hi) {
            r -> 60f * (((g - b) / delta) % 6f)
            g -> 60f * ((b - r) / delta + 2f)
            else -> 60f * ((r - g) / delta + 4f)
        }
        return if (h < 0f) h + 360f else h
    }

    private fun hueDistance(a: Float, b: Float): Float {
        val d = abs(a - b) % 360f
        return if (d > 180f) 360f - d else d
    }
}
