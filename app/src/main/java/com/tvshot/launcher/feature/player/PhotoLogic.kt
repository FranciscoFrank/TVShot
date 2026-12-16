package com.tvshot.launcher.feature.player

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import java.util.Locale
import kotlin.math.min

/** Чиста логіка перегляду фото: розміри декодування, EXIF, поворот (без Android). */

/** Межа декодування: кадр 1080p, у пам'яті не більше двох таких (CLAUDE.md §6). */
internal const val PhotoMaxWidth = 1920
internal const val PhotoMaxHeight = 1080

/**
 * `inSampleSize` (степінь двійки): найбільший, за якого обидві сторони лишаються не меншими
 * за межу, тож точне зменшення до межі робиться вже з достатньої якості.
 */
internal fun sampleSizeFor(width: Int, height: Int, maxW: Int = PhotoMaxWidth, maxH: Int = PhotoMaxHeight): Int {
    if (width <= 0 || height <= 0) return 1
    var s = 1
    while (width / (s * 2) >= maxW && height / (s * 2) >= maxH) s *= 2
    return s
}

/** Розмір, вписаний у межу зі збереженням пропорцій; збільшення немає. */
internal fun fitWithin(width: Int, height: Int, maxW: Int = PhotoMaxWidth, maxH: Int = PhotoMaxHeight): Pair<Int, Int> {
    if (width <= 0 || height <= 0) return 0 to 0
    val f = min(1f, min(maxW.toFloat() / width, maxH.toFloat() / height))
    return maxOf(1, (width * f).toInt()) to maxOf(1, (height * f).toInt())
}

/** Градуси повороту за значенням EXIF Orientation (1, 3, 6, 8); дзеркальні варіанти не обробляються. */
internal fun exifRotationDegrees(orientation: Int): Int = when (orientation) {
    3 -> 180
    6 -> 90
    8 -> 270
    else -> 0
}

/** RGB_565 для форматів без прозорості (JPEG, BMP); PNG, GIF і WebP можуть мати альфу. */
internal fun prefersRgb565(extension: String): Boolean =
    extension.lowercase(Locale.ROOT) in setOf("jpg", "jpeg", "bmp")

/**
 * Додатковий масштаб для повороту на [quarterTurns]×90°: вписаний кадр після повороту на 90/270°
 * мав би вийти за екран, тож його зменшують до вписування повернутих розмірів у [viewW]×[viewH].
 */
internal fun rotatedFitScale(viewW: Float, viewH: Float, bmpW: Int, bmpH: Int, quarterTurns: Int): Float {
    if (quarterTurns % 2 == 0 || bmpW <= 0 || bmpH <= 0 || viewW <= 0f || viewH <= 0f) return 1f
    val upright = min(viewW / bmpW, viewH / bmpH)
    val turned = min(viewW / bmpH, viewH / bmpW)
    return turned / upright
}

/** Повідомлення, коли фото не відкрилося. */
internal fun photoErrorMessage(extension: String): UiText =
    when (extension.lowercase(Locale.ROOT)) {
        "heic", "heif" -> UiText.res(R.string.player_photo_error_heic)
        else -> UiText.res(R.string.player_photo_error_generic)
    }

/** Довідка для чипа інформації: рядок `4032×3024` лише коли розмір відомий. */
internal fun photoMeta(index: Int, total: Int, width: Int, height: Int): String =
    formatPhotoCounter(index, total) + if (width > 0 && height > 0) " · " + formatResolution(width, height) else ""
