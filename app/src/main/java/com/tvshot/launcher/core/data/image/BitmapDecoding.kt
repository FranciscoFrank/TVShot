package com.tvshot.launcher.core.data.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory

/**
 * Декодування файлу під розмір плитки: `inJustDecodeBounds` + `inSampleSize` (степінь двійки).
 * Блокуюча: викликати з `Dispatchers.IO`. Повертає `null`, якщо файл не зображення.
 */
fun decodeSampled(
    path: String,
    reqW: Int,
    reqH: Int,
    config: Bitmap.Config = Bitmap.Config.RGB_565,
): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val opts = BitmapFactory.Options().apply {
        inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqW, reqH)
        inPreferredConfig = config
    }
    return BitmapFactory.decodeFile(path, opts)
}

/** Те саме, що [decodeSampled], але з байтів (наприклад, вбудована обкладинка mp3). */
fun decodeSampledBytes(
    bytes: ByteArray,
    reqW: Int,
    reqH: Int,
    config: Bitmap.Config = Bitmap.Config.RGB_565,
): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val opts = BitmapFactory.Options().apply {
        inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqW, reqH)
        inPreferredConfig = config
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
}
