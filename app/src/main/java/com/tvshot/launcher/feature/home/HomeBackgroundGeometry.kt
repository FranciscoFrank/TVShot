package com.tvshot.launcher.feature.home

import kotlin.math.ceil
import kotlin.math.floor

/** Ширина макета, до якої масштабується фоновий візерунок (docs/design, SVG 1920×1080). */
internal const val BACKGROUND_DESIGN_WIDTH = 1920f

/** Висота макета фонового візерунка. */
internal const val BACKGROUND_DESIGN_HEIGHT = 1080f

/** Точка в координатах макета (px 1920×1080). */
internal data class DesignPoint(val x: Float, val y: Float)

/** Коефіцієнт масштабу макета до фактичної ширини канви. */
internal fun backgroundScale(canvasWidth: Float): Float = canvasWidth / BACKGROUND_DESIGN_WIDTH

/**
 * Центри точок сітки в межах прямокутника (координати макета).
 *
 * Сітка прив'язана до початку координат, як `<pattern patternUnits="userSpaceOnUse">` у SVG:
 * точки стоять у вузлах `i * cell + dotOffset`. Точки, чий центр лежить усередині прямокутника,
 * повертаються в порядку рядків зліва направо, згори вниз.
 */
internal fun dotGridPoints(
    rectX: Float,
    rectY: Float,
    rectWidth: Float,
    rectHeight: Float,
    cell: Float,
    dotOffset: Float,
): List<DesignPoint> {
    if (cell <= 0f || rectWidth <= 0f || rectHeight <= 0f) return emptyList()
    val firstCol = ceil((rectX - dotOffset) / cell).toInt()
    val lastCol = floor((rectX + rectWidth - dotOffset) / cell).toInt()
    val firstRow = ceil((rectY - dotOffset) / cell).toInt()
    val lastRow = floor((rectY + rectHeight - dotOffset) / cell).toInt()
    if (lastCol < firstCol || lastRow < firstRow) return emptyList()

    val points = ArrayList<DesignPoint>((lastCol - firstCol + 1) * (lastRow - firstRow + 1))
    for (row in firstRow..lastRow) {
        val y = row * cell + dotOffset
        for (col in firstCol..lastCol) {
            points += DesignPoint(col * cell + dotOffset, y)
        }
    }
    return points
}

/** Прямокутник у пікселях канви: лівий верхній кут і розмір. */
internal data class PixelRect(val x: Int, val y: Int, val width: Int, val height: Int)

/**
 * Межі шару фігури в пікселях канви: прямокутник макета ([left]..[right], [top]..[bottom])
 * у масштабі [scale], розширений до цілих пікселів і обрізаний краями канви.
 * `null`, якщо фігура повністю поза канвою.
 */
internal fun layerBounds(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    scale: Float,
    canvasWidth: Int,
    canvasHeight: Int,
): PixelRect? {
    val x0 = floor(left * scale).toInt().coerceAtLeast(0)
    val y0 = floor(top * scale).toInt().coerceAtLeast(0)
    val x1 = ceil(right * scale).toInt().coerceAtMost(canvasWidth)
    val y1 = ceil(bottom * scale).toInt().coerceAtMost(canvasHeight)
    if (x1 <= x0 || y1 <= y0) return null
    return PixelRect(x0, y0, x1 - x0, y1 - y0)
}
