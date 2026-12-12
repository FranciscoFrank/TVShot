package com.tvshot.launcher.feature.idle

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path

/**
 * Малює [SceneSpec] у новий `RGB_565` бітмап (LN-12.8): один раз на кадр заставки, далі він
 * показується як фото. Жодних растрів в APK. Блокує потік (шляхи й заливка): викликати з фону.
 * Повертає `null`, якщо не вистачило пам'яті.
 */
internal object IdleSceneRenderer {
    private const val STEP_PX = 8

    fun render(spec: SceneSpec, palette: ScenePalette, width: Int, height: Int, dark: Boolean): Bitmap? {
        val bmp = try {
            Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
        } catch (_: OutOfMemoryError) {
            return null
        }
        val canvas = Canvas(bmp)
        val w = width.toFloat()
        val h = height.toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawColor(palette.sky)

        spec.celestial?.let { c ->
            val r = c.r * h
            val cx = c.cx * w
            val cy = c.cy * h
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (h * 0.004f).coerceAtLeast(2f)
            paint.color = palette.ring
            for (i in 1..c.rings) canvas.drawCircle(cx, cy, r * (1f + 0.55f * i), paint)
            paint.style = Paint.Style.FILL
            paint.color = palette.celestial
            canvas.drawCircle(cx, cy, r, paint)
            if (dark) {
                // Серп: частину диска закриває коло кольору неба.
                paint.color = palette.sky
                canvas.drawCircle(cx + r * 0.45f, cy - r * 0.2f, r * 0.85f, paint)
            }
        }

        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        for (wave in spec.waves) {
            paint.color = palette.of(wave.role)
            paint.strokeWidth = wave.width * h
            canvas.drawPath(wavePath(wave, w, h), paint)
        }

        paint.style = Paint.Style.FILL
        for (layer in spec.hills) {
            paint.color = palette.of(layer.role)
            canvas.drawPath(hillPath(layer, w, h), paint)
        }
        return bmp
    }

    private fun hillPath(layer: HillLayer, w: Float, h: Float): Path {
        val p = Path()
        p.moveTo(0f, h)
        var x = 0f
        while (x < w) {
            p.lineTo(x, layer.y(x / w) * h)
            x += STEP_PX
        }
        p.lineTo(w, layer.y(1f) * h)
        p.lineTo(w, h)
        p.close()
        return p
    }

    private fun wavePath(wave: WaveLine, w: Float, h: Float): Path {
        val p = Path()
        var x = 0f
        var first = true
        while (x <= w) {
            val y = (wave.y + wave.amp * kotlin.math.sin(2 * Math.PI * (wave.freq * x / w + wave.phase)).toFloat()) * h
            if (first) { p.moveTo(x, y); first = false } else p.lineTo(x, y)
            x += STEP_PX
        }
        return p
    }
}
