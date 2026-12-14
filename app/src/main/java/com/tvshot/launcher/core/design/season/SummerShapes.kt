package com.tvshot.launcher.core.design.season

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Фігури літа (LN-29.5): координати макета 1920×1080, множник [s] переводить їх у пікселі канви. */

/** Верх дюни в точці [x]: хвиля 1057..1067, під підказкою кнопок (x 700..1220) опускається до 1079. */
internal fun duneTop(x: Float): Float {
    val wave = 1062f + 5f * sin(x * 2f * PI.toFloat() / 420f)
    val w = when {
        x < 600f || x > 1320f -> 0f
        x < 700f -> smooth((x - 600f) / 100f)
        x > 1220f -> smooth((1320f - x) / 100f)
        else -> 1f
    }
    return wave + (1079f - wave) * w
}

private fun smooth(t: Float): Float = t * t * (3f - 2f * t)

/** Смуга піску на всю ширину: заливка `sand` і верхній край `sandEdge`. */
internal fun DrawScope.drawDune(s: Float, sand: Color, edge: Color) {
    val top = Path()
    var x = 0f
    top.moveTo(0f, duneTop(0f) * s)
    while (x < 1920f) {
        x = minOf(x + 20f, 1920f)
        top.lineTo(x * s, duneTop(x) * s)
    }
    val fill = Path().apply {
        addPath(top)
        lineTo(1920f * s, 1080f * s)
        lineTo(0f, 1080f * s)
        close()
    }
    drawPath(fill, sand)
    drawPath(top, edge, style = Stroke(2f * s, cap = StrokeCap.Round))
}

/** Піщаний замок із основою [bottom] по центру [cx]: основа, три башти з зубцями, ворота й прапорець. */
internal fun DrawScope.drawSandCastle(
    cx: Float, bottom: Float, s: Float, sand: Color, edge: Color, flag: Color,
) {
    val body = Path()
    fun rect(l: Float, t: Float, r: Float, b: Float) =
        body.addRect(Rect(l * s, t * s, r * s, b * s))
    rect(cx - 40f, bottom - 32f, cx + 40f, bottom)
    // Бічні башти 18 px (зубці 6/6/6) і центральна 22 px (зубці 8/6/8).
    for (tx in floatArrayOf(cx - 40f, cx + 22f)) {
        rect(tx, bottom - 50f, tx + 18f, bottom)
        rect(tx, bottom - 56f, tx + 6f, bottom - 50f)
        rect(tx + 12f, bottom - 56f, tx + 18f, bottom - 50f)
    }
    rect(cx - 11f, bottom - 58f, cx + 11f, bottom)
    rect(cx - 11f, bottom - 64f, cx - 3f, bottom - 58f)
    rect(cx + 3f, bottom - 64f, cx + 11f, bottom - 58f)
    val outline = Path().apply { op(body, Path(), PathOperation.Union) }
    drawPath(outline, sand)
    drawPath(outline, edge, style = Stroke(2f * s))
    // Ворота-арка.
    val gate = Path().apply {
        moveTo((cx - 6f) * s, bottom * s)
        lineTo((cx - 6f) * s, (bottom - 10f) * s)
        arcTo(Rect((cx - 6f) * s, (bottom - 16f) * s, (cx + 6f) * s, (bottom - 4f) * s), 180f, 180f, false)
        lineTo((cx + 6f) * s, bottom * s)
    }
    drawPath(gate, edge, style = Stroke(2f * s, cap = StrokeCap.Round))
    // Прапорець на центральній башті.
    val poleTop = bottom - 78f
    drawLine(edge, Offset(cx * s, (bottom - 64f) * s), Offset(cx * s, poleTop * s), 2f * s, StrokeCap.Round)
    val pennant = Path().apply {
        moveTo(cx * s, poleTop * s)
        lineTo((cx + 12f) * s, (poleTop + 4f) * s)
        lineTo(cx * s, (poleTop + 8f) * s)
        close()
    }
    drawPath(pennant, flag)
}

/** Мушля-віяло радіуса [r] із шарніром у ([cx], [by]): сектор 120° угору, п'ять ребер. */
internal fun DrawScope.drawFanShell(cx: Float, by: Float, r: Float, s: Float, fill: Color, edge: Color) {
    fun pt(deg: Float, k: Float): Offset {
        val a = deg * PI.toFloat() / 180f
        return Offset((cx + cos(a) * r * k) * s, (by + sin(a) * r * k) * s)
    }
    val fan = Path().apply {
        moveTo(cx * s, by * s)
        lineTo(pt(210f, 1f).x, pt(210f, 1f).y)
        arcTo(Rect((cx - r) * s, (by - r) * s, (cx + r) * s, (by + r) * s), 210f, 120f, false)
        close()
    }
    drawPath(fan, fill)
    val ribs = Path()
    for (deg in floatArrayOf(225f, 247.5f, 270f, 292.5f, 315f)) {
        ribs.moveTo(cx * s, by * s)
        ribs.lineTo(pt(deg, 0.92f).x, pt(deg, 0.92f).y)
    }
    drawPath(ribs, edge, style = Stroke(1.5f * s, cap = StrokeCap.Round))
    drawPath(fan, edge, style = Stroke(2f * s))
}

/** Мушля-равлик: корпус радіуса [r] із двома витками спіралі. */
internal fun DrawScope.drawSnailShell(cx: Float, cy: Float, r: Float, s: Float, fill: Color, edge: Color) {
    drawCircle(fill, r * s, Offset(cx * s, cy * s))
    drawCircle(edge, r * s, Offset(cx * s, cy * s), style = Stroke(2f * s))
    val spiral = Path().apply {
        arcTo(Rect((cx - r * 0.62f) * s, (cy - r * 0.62f) * s, (cx + r * 0.62f) * s, (cy + r * 0.62f) * s), 200f, 290f, true)
        arcTo(Rect((cx - r * 0.3f) * s, (cy - r * 0.3f) * s, (cx + r * 0.3f) * s, (cy + r * 0.3f) * s), 20f, 270f, true)
    }
    drawPath(spiral, edge, style = Stroke(1.5f * s, cap = StrokeCap.Round))
}

/** Сонечко: диск радіуса [r] і вісім коротких променів. */
internal fun DrawScope.drawSun(cx: Float, cy: Float, r: Float, s: Float, sun: Color) {
    drawCircle(sun, r * s, Offset(cx * s, cy * s))
    for (i in 0 until 8) {
        val a = i * PI.toFloat() / 4f
        val c = cos(a)
        val n = sin(a)
        drawLine(
            sun,
            Offset((cx + c * (r + 5f)) * s, (cy + n * (r + 5f)) * s),
            Offset((cx + c * (r + 11f)) * s, (cy + n * (r + 11f)) * s),
            3f * s, StrokeCap.Round,
        )
    }
}
