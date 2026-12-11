package com.tvshot.launcher.feature.idle

import android.graphics.Bitmap

/**
 * Легке розмиття фото заставки (LN-12.11). `RenderEffect` з'явився лише в API 31, тож кадр
 * зменшується вдвічі й розмивається box-blur на CPU (два проходи ≈ гаусове), а на екрані
 * розтягується з білінійною фільтрацією. Блокує потік: викликати з IO.
 */
internal object IdleBlur {
    /** Сила = радіус у пікселях зменшеного кадру; на екрані 1080p це ≈ удвічі більше (LN-12.14). */
    val STRENGTH_RANGE = 1..5
    const val DEFAULT_STRENGTH = 2
    private const val PASSES = 2

    /**
     * Повертає новий розмитий бітмап удвічі меншого розміру й переробляє [src]. Якщо пам'яті
     * забракло, повертає [src] як є: краще фото без розмиття, ніж жодного.
     */
    fun blurred(src: Bitmap, radius: Int = DEFAULT_STRENGTH): Bitmap {
        val w = (src.width / 2).coerceAtLeast(1)
        val h = (src.height / 2).coerceAtLeast(1)
        var small: Bitmap? = null
        return try {
            small = Bitmap.createScaledBitmap(src, w, h, true).let {
                if (it.isMutable) it else it.copy(Bitmap.Config.ARGB_8888, true).also { _ -> if (it !== src) it.recycle() }
            }
            val pixels = IntArray(w * h)
            small.getPixels(pixels, 0, w, 0, 0, w, h)
            blur(pixels, w, h, radius)
            small.setPixels(pixels, 0, w, 0, 0, w, h)
            if (small !== src) src.recycle()
            small
        } catch (_: OutOfMemoryError) {
            small?.takeIf { it !== src }?.recycle()
            src
        }
    }

    /** Box-blur [pixels] (ARGB, рядками по [w]) на місці, [PASSES] разів по горизонталі й вертикалі. */
    fun blur(pixels: IntArray, w: Int, h: Int, radius: Int) {
        if (radius <= 0 || w <= 0 || h <= 0) return
        val tmp = IntArray(pixels.size)
        repeat(PASSES) {
            boxPass(pixels, tmp, w, h, radius, horizontal = true)
            boxPass(tmp, pixels, w, h, radius, horizontal = false)
        }
    }

    /** Один прохід ковзного середнього; краї повторюють крайній піксель, альфа лишається 255. */
    private fun boxPass(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int, horizontal: Boolean) {
        val lines = if (horizontal) h else w
        val len = if (horizontal) w else h
        val window = 2 * r + 1
        for (line in 0 until lines) {
            val base = if (horizontal) line * w else line
            val step = if (horizontal) 1 else w
            var sr = 0
            var sg = 0
            var sb = 0
            for (i in -r..r) {
                val p = src[base + i.coerceIn(0, len - 1) * step]
                sr += (p shr 16) and 0xFF
                sg += (p shr 8) and 0xFF
                sb += p and 0xFF
            }
            for (i in 0 until len) {
                dst[base + i * step] = (0xFF shl 24) or ((sr / window) shl 16) or ((sg / window) shl 8) or (sb / window)
                val out = src[base + (i - r).coerceAtLeast(0) * step]
                val inn = src[base + (i + r + 1).coerceAtMost(len - 1) * step]
                sr += ((inn shr 16) and 0xFF) - ((out shr 16) and 0xFF)
                sg += ((inn shr 8) and 0xFF) - ((out shr 8) and 0xFF)
                sb += (inn and 0xFF) - (out and 0xFF)
            }
        }
    }
}
