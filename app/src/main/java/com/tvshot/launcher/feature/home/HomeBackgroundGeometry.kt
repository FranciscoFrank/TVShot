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
