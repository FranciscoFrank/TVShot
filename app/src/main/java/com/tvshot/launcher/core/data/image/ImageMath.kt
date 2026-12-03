package com.tvshot.launcher.core.data.image

import android.graphics.Bitmap
import android.graphics.PixelFormat

/** Чиста математика декодування (без Android-класів, крім констант) для юніт-тестів. */

/**
 * Розмір бітмапа: вписати зображення [srcW]×[srcH] у коробку [maxW]×[maxH] зі збереженням пропорцій.
 * Без [allowUpscale] ніколи не збільшує понад власний розмір (немає сенсу роздувати растр).
 * Для векторних джерел (`srcW/srcH <= 0` або [allowUpscale]) розмір береться з коробки.
 */
fun boundedSize(srcW: Int, srcH: Int, maxW: Int, maxH: Int, allowUpscale: Boolean = false): Pair<Int, Int> {
    require(maxW > 0 && maxH > 0) { "target must be positive" }
    if (srcW <= 0 || srcH <= 0) return maxW to maxH
    var scale = minOf(maxW.toFloat() / srcW, maxH.toFloat() / srcH)
    if (!allowUpscale) scale = minOf(scale, 1f)
    return maxOf(1, Math.round(srcW * scale)) to maxOf(1, Math.round(srcH * scale))
}

/** RGB_565 лише для непрозорих зображень, ARGB_8888 для решти (іконки з альфою). */
fun configForOpacity(opacity: Int): Bitmap.Config =
    if (opacity == PixelFormat.OPAQUE) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888

/**
 * Найбільший степінь двійки `inSampleSize`, за якого декодований розмір не менший за
 * потрібний ([reqW]×[reqH]) по обох осях.
 */
fun calculateInSampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
    if (srcW <= 0 || srcH <= 0 || reqW <= 0 || reqH <= 0) return 1
    var sample = 1
    while (srcW / (sample * 2) >= reqW && srcH / (sample * 2) >= reqH) sample *= 2
    return sample
}
