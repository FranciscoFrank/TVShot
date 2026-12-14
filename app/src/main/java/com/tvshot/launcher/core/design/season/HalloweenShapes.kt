package com.tvshot.launcher.core.design.season

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.tvshot.launcher.core.design.HalloweenColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Фігури Гелловіну (LN-29.4). Усе в px макета 1920×1080; `s` — коефіцієнт макет → пікселі канви.
 * Кожна функція малює в абсолютних координатах канви всередині шару з відповідними межами.
 */

/**
 * Чверть павутини з кутом у ([ox], [oy]); [dx]/[dy] (±1) задають напрям у екран. 6 променів,
 * 4 кільця-дуги (хорди провисають до центра). Один `Path`.
 */
internal fun DrawScope.cobweb(c: HalloweenColors, s: Float, ox: Float, oy: Float, dx: Float, dy: Float, r: Float) {
    val threads = 6
    val radii = floatArrayOf(0.3f * r, 0.55f * r, 0.78f * r, r)
    fun pt(k: Int, rad: Float): Offset {
        val a = (PI / 2) * k / (threads - 1)
        return Offset((ox + dx * rad * cos(a).toFloat()) * s, (oy + dy * rad * sin(a).toFloat()) * s)
    }
    val path = Path()
    val origin = Offset(ox * s, oy * s)
    for (k in 0 until threads) {
        path.moveTo(origin.x, origin.y)
        val p = pt(k, r)
        path.lineTo(p.x, p.y)
    }
    for (rad in radii) {
        var prev = pt(0, rad)
        path.moveTo(prev.x, prev.y)
        for (k in 1 until threads) {
            val next = pt(k, rad)
            // Провисання: контрольна точка на 22% ближче до кута.
            val mx = (prev.x + next.x) / 2
            val my = (prev.y + next.y) / 2
            path.quadraticBezierTo(mx + (origin.x - mx) * 0.22f, my + (origin.y - my) * 0.22f, next.x, next.y)
            prev = next
        }
    }
    drawPath(path, c.web, style = Stroke(2f * s, cap = StrokeCap.Round))
}

/** Павучок на нитці: нитка від [x],[y0] до тіла в [y1], тіло ≈ 14 px, 8 лапок. */
internal fun DrawScope.hangingSpider(c: HalloweenColors, s: Float, x: Float, y0: Float, y1: Float) {
    val thread = Path().apply {
        moveTo(x * s, y0 * s)
        lineTo(x * s, (y1 - 4f) * s)
    }
    drawPath(thread, c.web, style = Stroke(1.6f * s))
    val legs = Path()
    for (side in intArrayOf(-1, 1)) {
        for (i in 0 until 4) {
            val dy = y1 + (-5f + i * 3.4f)
            legs.moveTo((x + side * 4f) * s, dy * s)
            legs.lineTo((x + side * 11f) * s, (dy - 6f + i) * s)
            legs.lineTo((x + side * 15f) * s, (dy + 4f) * s)
        }
    }
    drawPath(legs, c.ink, style = Stroke(1.5f * s, cap = StrokeCap.Round))
    drawCircle(c.ink, 7f * s, Offset(x * s, (y1 + 3f) * s))
    drawCircle(c.ink, 4.5f * s, Offset(x * s, (y1 - 4f) * s))
}

/** Гарбузик із центром ([cx],[cy]) і шириною [w]; обличчя лише від 48 px. */
internal fun DrawScope.pumpkin(c: HalloweenColors, s: Float, cx: Float, cy: Float, w: Float) {
    val h = w * 0.82f
    fun oval(ow: Float, ocx: Float) = drawOval(
        c.pumpkin, Offset((ocx - ow / 2) * s, (cy - h / 2) * s), Size(ow * s, h * s),
    )
    oval(w * 0.62f, cx - w * 0.19f)
    oval(w * 0.62f, cx + w * 0.19f)
    oval(w * 0.58f, cx)
    // Ребра: контур середньої частки.
    drawOval(
        c.pumpkinFace.copy(alpha = 0.3f),
        Offset((cx - w * 0.29f) * s, (cy - h / 2) * s), Size(w * 0.58f * s, h * s),
        style = Stroke(1.5f * s),
    )
    val top = cy - h / 2
    val stem = Path().apply {
        moveTo((cx - 3f) * s, (top + 3f) * s)
        lineTo((cx - 2f) * s, (top - 6f) * s)
        lineTo((cx + 3f) * s, (top - 7f) * s)
        lineTo((cx + 3f) * s, (top + 3f) * s)
        close()
    }
    drawPath(stem, c.pumpkinStem)
    val leaf = Path().apply {
        moveTo((cx + 3f) * s, (top + 1f) * s)
        quadraticBezierTo((cx + 9f) * s, (top - 9f) * s, (cx + 15f) * s, (top - 4f) * s)
        quadraticBezierTo((cx + 9f) * s, (top + 1f) * s, (cx + 3f) * s, (top + 1f) * s)
        close()
    }
    drawPath(leaf, c.pumpkinStem)
    if (w >= 48f) {
        val ey = cy - h * 0.1f
        val e = w * 0.09f
        for (side in intArrayOf(-1, 1)) {
            val ex = cx + side * w * 0.17f
            val eye = Path().apply {
                moveTo(ex * s, (ey - e) * s)
                lineTo((ex - e) * s, (ey + e * 0.8f) * s)
                lineTo((ex + e) * s, (ey + e * 0.8f) * s)
                close()
            }
            drawPath(eye, c.pumpkinFace)
        }
        drawArc(
            c.pumpkinFace, startAngle = 25f, sweepAngle = 130f, useCenter = false,
            topLeft = Offset((cx - w * 0.19f) * s, (cy + h * 0.0f) * s),
            size = Size(w * 0.38f * s, h * 0.3f * s),
            style = Stroke(2f * s, cap = StrokeCap.Round),
        )
    }
}

/** Кажанчик із центром ([cx],[cy]), розмах ≈ 44 px, суцільний силует. */
internal fun DrawScope.bat(c: HalloweenColors, s: Float, cx: Float, cy: Float) {
    val p = Path()
    fun x(v: Float, side: Int) = (cx + side * v) * s
    fun y(v: Float) = (cy + v) * s
    p.moveTo(x(0f, 1), y(-4f))
    for (side in intArrayOf(1, -1)) {
        p.lineTo(x(2.5f, side), y(-9f))
        p.lineTo(x(4f, side), y(-4f))
        p.quadraticBezierTo(x(14f, side), y(-12f), x(22f, side), y(-5f))
        p.quadraticBezierTo(x(19f, side), y(0f), x(15f, side), y(0f))
        p.quadraticBezierTo(x(13f, side), y(5f), x(9f, side), y(3f))
        p.quadraticBezierTo(x(7f, side), y(8f), x(3f, side), y(5f))
        p.lineTo(x(0f, side), y(9f))
        if (side == 1) {
            // Назад до лівої сторони: тулуб знизу вгору.
            p.lineTo(x(0f, -1), y(9f))
            p.lineTo(x(3f, -1), y(5f))
            p.quadraticBezierTo(x(7f, -1), y(8f), x(9f, -1), y(3f))
            p.quadraticBezierTo(x(13f, -1), y(5f), x(15f, -1), y(0f))
            p.quadraticBezierTo(x(19f, -1), y(0f), x(22f, -1), y(-5f))
            p.quadraticBezierTo(x(14f, -1), y(-12f), x(4f, -1), y(-4f))
            p.lineTo(x(2.5f, -1), y(-9f))
            break
        }
    }
    p.close()
    drawPath(p, c.ink)
}
