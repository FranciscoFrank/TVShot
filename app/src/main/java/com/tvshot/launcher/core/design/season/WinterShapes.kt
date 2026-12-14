package com.tvshot.launcher.core.design.season

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import java.util.Random
import kotlin.math.cos
import kotlin.math.sin

/*
 * Фігури зими (LN-29.3): власні векторні малюнки TV-Shot. Геометрія (розкладка цяток, дріт
 * гірлянди) — чисті функції в координатах макета 1920×1080, малювання лише множить їх на масштаб.
 */

/** Цятка чи сніжинка: центр і радіус у px макета. [flake] — сніжинка з шістьма променями. */
internal data class SnowSpot(val x: Float, val y: Float, val r: Float, val flake: Boolean)

/**
 * Детерміновано розкидає до [dots] цяток (радіус 2–6, дрібних більше) і [flakes] сніжинок
 * (радіус 5–9) у [area]. Усе лишається всередині [area], не потрапляє в [avoid], не накладається
 * на раніше розставлене (відступ [gap]) і не проходить [reject]. Якщо місця бракує, дає менше.
 */
internal fun scatterSnow(
    area: Rect,
    dots: Int,
    flakes: Int,
    seed: Long,
    avoid: List<Rect> = emptyList(),
    gap: Float = 22f,
    reject: (Float, Float, Float) -> Boolean = { _, _, _ -> false },
): List<SnowSpot> {
    val rnd = Random(seed)
    val out = ArrayList<SnowSpot>(dots + flakes)
    fun place(flake: Boolean) {
        repeat(40) {
            val u = rnd.nextFloat()
            val r = if (flake) 5f + 4f * rnd.nextFloat() else 2f + 4f * u * u
            val w = area.width - 2f * r
            val h = area.height - 2f * r
            if (w <= 0f || h <= 0f) return
            val x = area.left + r + rnd.nextFloat() * w
            val y = area.top + r + rnd.nextFloat() * h
            val m = r + 3f
            val blocked = avoid.any { x + m > it.left && x - m < it.right && y + m > it.top && y - m < it.bottom } ||
                reject(x, y, r) ||
                out.any { o ->
                    val dx = o.x - x
                    val dy = o.y - y
                    val d = o.r + r + gap
                    dx * dx + dy * dy < d * d
                }
            if (!blocked) {
                out += SnowSpot(x, y, r, flake)
                return
            }
        }
    }
    repeat(flakes) { place(true) }
    repeat(dots) { place(false) }
    return out
}

/** Дуг гірлянди через усю ширину: глибина провисання кожної (px макета), вздовж верху менша над годинником. */
internal val GarlandSags = floatArrayOf(30f, 28f, 30f, 20f, 20f, 30f, 28f, 30f)
internal const val GarlandBulbsPerArc = 5
internal const val GarlandTopY = 1f
internal const val BulbRadius = 8f
internal const val BulbDrop = 7f

/** Ширина однієї дуги гірлянди. */
internal fun garlandArcWidth(width: Float): Float = width / GarlandSags.size

/** Висота дроту (px макета) в точці [x] гірлянди завширшки [width]: парабола між точками підвісу. */
internal fun garlandWireY(x: Float, width: Float): Float {
    val aw = garlandArcWidth(width)
    val i = (x / aw).toInt().coerceIn(0, GarlandSags.lastIndex)
    val t = (x - i * aw) / aw
    return GarlandTopY + GarlandSags[i] * 4f * t * (1f - t)
}

/** Центр лампочки [k] (0 until [GarlandBulbsPerArc]) дуги [arc]. */
internal fun garlandBulb(arc: Int, k: Int, width: Float): Offset {
    val aw = garlandArcWidth(width)
    val x = arc * aw + aw * (k + 0.5f) / GarlandBulbsPerArc
    return Offset(x, garlandWireY(x, width) + BulbDrop)
}

/** Дріт гірлянди суцільним контуром у пікселях канви ([s] — масштаб). */
internal fun garlandWirePath(width: Float, s: Float): Path = Path().apply {
    val aw = garlandArcWidth(width)
    for (i in GarlandSags.indices) {
        val x0 = i * aw
        // Парабола з провисанням d = квадратична крива з керувальною точкою на 2d нижче.
        if (i == 0) moveTo(x0 * s, GarlandTopY * s)
        quadraticTo((x0 + aw / 2f) * s, (GarlandTopY + 2f * GarlandSags[i]) * s, (x0 + aw) * s, GarlandTopY * s)
    }
}

/** Цятки й сніжинки [spots] у пікселях канви: біла заливка з тонким контуром [edge]. */
internal fun DrawScope.drawSnow(spots: List<SnowSpot>, s: Float, snow: Color, edge: Color) {
    val edgeSoft = edge.copy(alpha = 0.85f)
    for (p in spots) {
        val c = Offset(p.x * s, p.y * s)
        if (p.flake) drawFlake(c, p.r * s, s, snow, edgeSoft) else {
            drawCircle(edgeSoft, p.r * s + 1.2f * s, c)
            drawCircle(snow, p.r * s, c)
        }
    }
}

private val ArmCos = FloatArray(6) { cos(Math.toRadians(it * 60.0 - 90.0)).toFloat() }
private val ArmSin = FloatArray(6) { sin(Math.toRadians(it * 60.0 - 90.0)).toFloat() }

/** Сніжинка: шість променів, на кожному дві короткі гілочки; спершу товстіший контур, зверху білий. */
private fun DrawScope.drawFlake(c: Offset, r: Float, s: Float, snow: Color, edge: Color) {
    val path = Path()
    for (i in 0 until 6) {
        val ax = ArmCos[i]
        val ay = ArmSin[i]
        path.moveTo(c.x, c.y)
        path.lineTo(c.x + ax * r, c.y + ay * r)
        // Гілочки на 60 % променя під ±50° до нього.
        val bx = c.x + ax * r * 0.6f
        val by = c.y + ay * r * 0.6f
        val bl = r * 0.35f
        for (sign in floatArrayOf(-1f, 1f)) {
            val a = Math.atan2(ay.toDouble(), ax.toDouble()) + sign * Math.toRadians(50.0)
            path.moveTo(bx, by)
            path.lineTo(bx + cos(a).toFloat() * bl, by + sin(a).toFloat() * bl)
        }
    }
    drawPath(path, edge, style = Stroke(3.6f * s, cap = StrokeCap.Round))
    drawPath(path, snow, style = Stroke(1.8f * s, cap = StrokeCap.Round))
}

/** Висота «шапки» снігу: основа й найглибші краплі (px плитки). */
private const val CapBase = 10f

/** Точки нижнього краю «шапки» (частка ширини, глибина): три краплі між хвилями. */
private val CapEdge = arrayOf(
    0f to 8f, 0.12f to 10f, 0.22f to 20f, 0.31f to 10f, 0.43f to 9f, 0.55f to 20f,
    0.65f to 10f, 0.73f to 9f, 0.81f to 18f, 0.89f to 10f, 1f to 8f,
)

/**
 * «Шапка» снігу на верхньому краї плитки завширшки [width]: пряма ділянка між кутами [corner],
 * нижній край хвилястий із трьома краплями, плавний (квадратичні криві через середини). Малюється
 * в пікселях плитки, висота до ≈ 15.
 */
internal fun snowCapPath(width: Float, corner: Float): Path = Path().apply {
    val x0 = corner
    val w = width - 2f * corner
    fun px(i: Int) = x0 + CapEdge[i].first * w
    fun py(i: Int) = CapEdge[i].second
    moveTo(x0, 0f)
    lineTo(x0 + w, 0f)
    lineTo(px(CapEdge.lastIndex), py(CapEdge.lastIndex))
    // Назад справа наліво: криві через середини сусідніх точок.
    for (i in CapEdge.lastIndex downTo 1) {
        val mx = (px(i) + px(i - 1)) / 2f
        val my = (py(i) + py(i - 1)) / 2f
        quadraticTo(px(i), py(i), mx, my)
    }
    lineTo(px(0), py(0))
    close()
}

internal const val SnowCapMaxHeight = CapBase + 6f
