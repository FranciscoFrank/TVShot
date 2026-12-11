package com.tvshot.launcher.feature.idle

/**
 * «Тонувати» (LN-12.6): матриця 4×5 для `ColorMatrix`, що підмішує до фото відтінок акценту.
 * Кожен канал виходу = (1 − s)·вхід + s·яскравість·відтінок, де відтінок — колір акценту,
 * нормований за найбільшим каналом, тож яскравість фото зберігається. Чиста функція без Android.
 */
object IdleTint {
    /** Типова сила: фото лишається впізнаваним, але «тоне» у кольори теми. */
    const val STRENGTH = 0.35f

    private const val LUMA_R = 0.299f
    private const val LUMA_G = 0.587f
    private const val LUMA_B = 0.114f

    /** [r], [g], [b] — акцент у 0..1. Результат: 20 значень, порядок рядків R, G, B, A. */
    fun matrix(r: Float, g: Float, b: Float, strength: Float = STRENGTH): FloatArray {
        val s = strength.coerceIn(0f, 1f)
        val peak = maxOf(r, g, b)
        val tr = if (peak > 0f) r / peak else 1f
        val tg = if (peak > 0f) g / peak else 1f
        val tb = if (peak > 0f) b / peak else 1f
        val keep = 1f - s
        fun row(t: Float, own: Int): FloatArray = floatArrayOf(
            s * t * LUMA_R + if (own == 0) keep else 0f,
            s * t * LUMA_G + if (own == 1) keep else 0f,
            s * t * LUMA_B + if (own == 2) keep else 0f,
            0f,
            0f,
        )
        return row(tr, 0) + row(tg, 1) + row(tb, 2) + floatArrayOf(0f, 0f, 0f, 1f, 0f)
    }
}
