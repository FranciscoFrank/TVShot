package com.tvshot.launcher.feature.player

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.File

/** Готовий кадр фото: [bitmap] ≤ 1920×1080, [width]×[height] — розмір оригіналу після повороту EXIF. */
internal class DecodedPhoto(val bitmap: Bitmap, val width: Int, val height: Int)

/** Декодування фото під екран 1080p. Блокує потік: викликати з IO. */
internal object PhotoDecoder {
    @Suppress("DEPRECATION")
    fun decode(path: String): DecodedPhoto? {
        val file = File(path)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val degrees = runCatching {
            exifRotationDegrees(ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1))
        }.getOrDefault(0)
        val turned = degrees == 90 || degrees == 270
        val origW = if (turned) bounds.outHeight else bounds.outWidth
        val origH = if (turned) bounds.outWidth else bounds.outHeight
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSizeFor(origW, origH)
            inPreferredConfig = if (prefersRgb565(file.extension)) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
        }
        return try {
            val src = BitmapFactory.decodeFile(path, opts) ?: return null
            val rotatedW = if (turned) src.height else src.width
            val rotatedH = if (turned) src.width else src.height
            val (fitW, _) = fitWithin(rotatedW, rotatedH)
            val scale = fitW.toFloat() / rotatedW
            val out = if (degrees == 0 && scale >= 1f) {
                src
            } else {
                val m = Matrix().apply {
                    postRotate(degrees.toFloat())
                    if (scale < 1f) postScale(scale, scale)
                }
                Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true).also { if (it !== src) src.recycle() }
            }
            DecodedPhoto(out, origW, origH)
        } catch (_: OutOfMemoryError) {
            null
        }
    }
}
