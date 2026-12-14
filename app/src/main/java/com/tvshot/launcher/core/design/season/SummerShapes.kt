package com.tvshot.launcher.core.design.season

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import com.tvshot.launcher.core.design.SummerColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * Фігури літа (LN-29.5). Геометрія й розміщення чисті (без Path), тож тестуються на JVM; малюнок
 * збирається у списки [Op] у координатах макета 1920×1080 і малюється через [drawOps] зі
 * множником s. Шляхи однакового кольору, товщини й шару зливаються в один `Path`.
 */

// ---------------------------------------------------------------- дюна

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

private fun smooth(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}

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

// ---------------------------------------------------------------- замки (чиста геометрія)

internal const val TowerTaper = 0.86f
internal const val MerlonH = 8f
internal const val RimH = 9f
internal const val OutlineW = 3.5f
internal const val PoleH = 22f
internal const val FlagW = 16f
internal const val FlagH = 13f
internal const val MoundOver = 12f
internal const val MoundH = 22f
internal const val BaseInset = 4f

/**
 * Башта-«відерце»: [bottomW] — ширина знизу, угорі вужча на [TowerTaper]; [h] — висота від низу
 * до верху зубців; [flag] — тонкий держак із червоним прапорцем на середньому зубці.
 */
internal class TowerSpec(val cx: Float, val bottomW: Float, val h: Float, val flag: Boolean = false)

/** Замок: вежі зліва направо, основа [base], прапорець тягнеться в бік [flagDir] (±1). */
internal class CastleSpec(val base: Float, val towers: List<TowerSpec>, val flagDir: Float) {
    private fun half(t: TowerSpec): Float = max(t.bottomW / 2f, t.bottomW * TowerTaper / 2f + 3f)

    /** Межі всього малюнка (насип, контури й прапорець). */
    val bounds: Rect
        get() {
            val yb = base - BaseInset
            val l = towers.minOf { it.cx - half(it) } - OutlineW / 2f - MoundOver
            val r = towers.maxOf { it.cx + half(it) } + OutlineW / 2f + MoundOver
            val t = towers.minOf { if (it.flag) yb - it.h - PoleH - 2f else yb - it.h - OutlineW / 2f }
            return Rect(l, t, r, base)
        }
}

/** Лівий замок: п'ять веж, прапорець праворуч. Усе лівіше рядка стану (x < 287). */
internal val LeftCastle = CastleSpec(
    base = 1076f, flagDir = 1f,
    towers = listOf(
        TowerSpec(44f, 46f, 44f), TowerSpec(92f, 54f, 60f), TowerSpec(150f, 66f, 82f, flag = true),
        TowerSpec(206f, 54f, 58f), TowerSpec(246f, 42f, 44f),
    ),
)

/** Правий замок (x > 1633): ті самі вежі з іншими пропорціями, прапорець ліворуч. */
internal val RightCastle = CastleSpec(
    base = 1076f, flagDir = -1f,
    towers = listOf(
        TowerSpec(1674f, 42f, 46f), TowerSpec(1722f, 52f, 62f), TowerSpec(1780f, 64f, 84f, flag = true),
        TowerSpec(1836f, 54f, 60f), TowerSpec(1878f, 44f, 42f),
    ),
)

// ---------------------------------------------------------------- розміщення дрібниць

internal enum class SummerKind { Sun, Gull, Wave, Umbrella, Starfish, Crab, Ball, Shell }

/** Дрібничка: центр ([x], [y]) і радіус охоплення [r] (px макета). */
internal class SummerItem(val kind: SummerKind, val x: Float, val y: Float, val r: Float)

/**
 * Зони, де лежать плитки (із запасом на фокус: масштаб 1,06, кільце й тінь): ряд «Головне» й
 * сітка застосунків до другого ряду. Дрібничка не може торкатися цих прямокутників.
 */
internal val TileBlocks = listOf(
    Rect(60f, 216f, 1860f, 552f),
    Rect(60f, 586f, 1860f, 960f),
)

private fun item(kind: SummerKind, x: Float, y: Float, r: Float) = SummerItem(kind, x, y, r)

/** Усі кандидати: небо угорі, смуги з боків, проміжок між рядами, пісок унизу. */
private val Candidates: List<SummerItem> = listOf(
    // Сонце в правому верхньому куті (поза чипом налаштувань y ≥ 68).
    item(SummerKind.Sun, 1886f, 30f, 27f),
    // Небо: смуга над плитками й верхня панель між чипами.
    item(SummerKind.Gull, 300f, 34f, 14f), item(SummerKind.Gull, 470f, 22f, 9f),
    item(SummerKind.Gull, 640f, 40f, 17f), item(SummerKind.Gull, 1330f, 26f, 12f),
    item(SummerKind.Gull, 1500f, 40f, 20f), item(SummerKind.Gull, 1650f, 24f, 9f),
    item(SummerKind.Gull, 330f, 102f, 16f), item(SummerKind.Gull, 560f, 88f, 11f),
    item(SummerKind.Gull, 700f, 120f, 13f), item(SummerKind.Gull, 1300f, 104f, 14f),
    item(SummerKind.Gull, 400f, 176f, 12f), item(SummerKind.Gull, 1120f, 182f, 15f),
    item(SummerKind.Gull, 1700f, 176f, 11f),
    // Проміжок між «Головне» й «Усі застосунки» (y 552..586).
    item(SummerKind.Gull, 900f, 569f, 10f), item(SummerKind.Gull, 1380f, 568f, 8f),
    // Хвилі.
    item(SummerKind.Wave, 560f, 176f, 24f), item(SummerKind.Wave, 960f, 192f, 20f),
    item(SummerKind.Wave, 1460f, 184f, 24f), item(SummerKind.Wave, 260f, 190f, 18f),
    // Ліва смуга (x < 60).
    item(SummerKind.Umbrella, 30f, 350f, 24f), item(SummerKind.Starfish, 30f, 470f, 17f),
    item(SummerKind.Crab, 32f, 690f, 18f), item(SummerKind.Ball, 30f, 810f, 16f),
    // Права смуга (x > 1860).
    item(SummerKind.Umbrella, 1890f, 250f, 24f), item(SummerKind.Starfish, 1890f, 380f, 17f),
    item(SummerKind.Ball, 1890f, 730f, 16f), item(SummerKind.Shell, 1892f, 850f, 14f),
    item(SummerKind.Crab, 1890f, 930f, 18f),
    // Пісок унизу між замками й підказкою кнопок.
    item(SummerKind.Shell, 350f, 1056f, 12f), item(SummerKind.Starfish, 440f, 1057f, 12f),
    item(SummerKind.Crab, 560f, 1055f, 13f), item(SummerKind.Shell, 640f, 1058f, 11f),
    item(SummerKind.Shell, 1260f, 1056f, 12f), item(SummerKind.Crab, 1360f, 1055f, 13f),
    item(SummerKind.Starfish, 1470f, 1057f, 12f), item(SummerKind.Ball, 1560f, 1054f, 13f),
)

/** Скільки кандидатів (для тесту: усі мають пройти фільтр). */
internal val SummerCandidateCount: Int get() = Candidates.size

private fun touchesTiles(i: SummerItem): Boolean = TileBlocks.any {
    i.x + i.r > it.left && i.x - i.r < it.right && i.y + i.r > it.top && i.y - i.r < it.bottom
}

/** Дрібнички, що проходять [DecorZones.isFree] і не торкаються плиток. Детерміновано, без випадковості. */
internal fun summerItems(zones: DecorZones = DecorZones()): List<SummerItem> =
    Candidates.filter { zones.isFree(Offset(it.x, it.y), it.r) && !touchesTiles(it) }

// ---------------------------------------------------------------- малювання: пакетний збирач

/** Один шлях зі збирача: [width] = 0 — заливка, інакше обведення. */
internal class Op(val path: Path, val color: Color, val width: Float)

/** Збирає шляхи за ключем (шар, колір, товщина); виводить їх за зростанням шару. */
internal class SpriteBatch {
    private data class Key(val z: Int, val color: Color, val width: Float)

    private val map = LinkedHashMap<Key, Path>()

    fun path(z: Int, color: Color, width: Float = 0f): Path = map.getOrPut(Key(z, color, width)) { Path() }

    fun ops(): List<Op> = map.entries.sortedBy { it.key.z }.map { Op(it.value, it.key.color, it.key.width) }
}

/** Малює [ops] (координати макета) на канві з коефіцієнтом [s]. */
internal fun DrawScope.drawOps(ops: List<Op>, s: Float) {
    scale(s, Offset.Zero) {
        for (op in ops) {
            if (op.width == 0f) {
                drawPath(op.path, op.color)
            } else {
                drawPath(op.path, op.color, style = Stroke(op.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

private fun Path.arch(cx: Float, top: Float, w: Float, bottom: Float) {
    val r = w / 2f
    moveTo(cx - r, bottom)
    lineTo(cx - r, top + r)
    arcTo(Rect(cx - r, top, cx + r, top + w), 180f, 180f, false)
    lineTo(cx + r, bottom)
    close()
}

private fun Path.dot(x: Float, y: Float, r: Float) = addOval(Rect(x - r, y - r, x + r, y + r))

// ---------------------------------------------------------------- замок: збирання

/** Шляхи піщаного замку: насип, вежі-«відерця» із зубцями, вікна, двері, прапорець, цятки піску. */
internal fun castleOps(spec: CastleSpec, c: SummerColors): List<Op> {
    val b = SpriteBatch()
    val yb = spec.base - BaseInset
    val b0 = spec.bounds

    // Насип: заокруглений горбок під усіма вежами.
    val mL = b0.left + OutlineW / 2f
    val mR = b0.right - OutlineW / 2f
    val crest = Path()
    var x = mL
    crest.moveTo(mL, spec.base)
    while (x < mR) {
        x = min(x + 6f, mR)
        val u = (x - mL) / (mR - mL)
        val e = smooth(min(u, 1f - u) / 0.2f)
        crest.lineTo(x, spec.base - (MoundH * e + 1.5f * e * sin(x * 0.45f)))
    }
    b.path(-20, c.sand).apply {
        addPath(crest)
        lineTo(mR, spec.base)
        lineTo(mL, spec.base)
        close()
    }
    b.path(-19, c.outline, OutlineW).addPath(crest)
    var dx = mL + 22f
    var k = 0
    while (dx < mR - 14f) {
        b.path(-18, c.sandDot).dot(dx, spec.base - 6f - (k % 3) * 3.5f, 1.6f)
        dx += 17f + (k % 2) * 7f
        k++
    }

    spec.towers.forEachIndexed { i, t ->
        val z = i * 10
        val yt = yb - t.h
        val tw = t.bottomW * TowerTaper
        val rimW = tw + 6f
        val bodyTop = yt + MerlonH + RimH
        val rimL = t.cx - rimW / 2f
        val n = if (t.bottomW >= 50f) 3 else 2
        val mw = rimW / (2 * n - 1)

        val body = Path().apply {
            moveTo(t.cx - t.bottomW / 2f, yb)
            lineTo(t.cx + t.bottomW / 2f, yb)
            lineTo(t.cx + tw / 2f, bodyTop)
            lineTo(t.cx - tw / 2f, bodyTop)
            close()
        }
        val rim = Rect(rimL, yt + MerlonH, rimL + rimW, bodyTop)
        val fill = b.path(z + 1, c.sandLight)
        fill.addPath(body)
        fill.addRect(rim)
        val edge = b.path(z + 3, c.outline, OutlineW)
        edge.addPath(body)
        edge.addRect(rim)
        for (m in 0 until n) {
            val ml = rimL + 2 * m * mw
            val r = Rect(ml, yt, ml + mw, yt + MerlonH + 1f)
            fill.addRect(r)
            edge.addRect(r)
        }
        // Тінь із правого боку: паралелограм уздовж правої грані.
        val sb = t.bottomW * 0.3f
        val st = tw * 0.3f
        b.path(z + 2, c.sandShade).apply {
            moveTo(t.cx + t.bottomW / 2f, yb)
            lineTo(t.cx + t.bottomW / 2f - sb, yb)
            lineTo(t.cx + tw / 2f - st, bodyTop)
            lineTo(t.cx + tw / 2f, bodyTop)
            close()
        }
        // Цятки фактури: детермінована розкладка в тілі башти.
        val dots = b.path(z + 2, c.sandDot)
        for (j in 0 until 6) {
            val fx = ((j * 37 + i * 11) % 61) / 60f - 0.5f
            val fy = 0.2f + ((j * 53 + i * 17) % 59) / 59f * 0.7f
            val dy = bodyTop + (yb - bodyTop) * fy
            dots.dot(t.cx + fx * tw * 0.7f, dy, 1.4f)
        }
        // Вікно й двері: темні арки.
        val dark = b.path(z + 4, c.outline)
        if (t.h >= 56f) dark.arch(t.cx - if (t.flag) 14f else 0f, bodyTop + 9f, 7f, bodyTop + 21f)
        if (t.flag) {
            dark.arch(t.cx + 14f, bodyTop + 9f, 7f, bodyTop + 21f)
            dark.arch(t.cx, yb - 24f, 16f, yb)
        }
        // Прапорець.
        if (t.flag) {
            val poleTop = yt - PoleH
            b.path(z + 5, c.outline, 3f).apply {
                moveTo(t.cx, yt + 2f)
                lineTo(t.cx, poleTop)
            }
            val d = spec.flagDir
            val tri = Path().apply {
                moveTo(t.cx, poleTop)
                lineTo(t.cx + d * FlagW, poleTop + FlagH / 2f)
                lineTo(t.cx, poleTop + FlagH)
                close()
            }
            b.path(z + 6, c.flag).addPath(tri)
            b.path(z + 7, c.outline, 2.5f).addPath(tri)
        }
    }
    return b.ops()
}

// ---------------------------------------------------------------- дрібнички: збирання

/** Усі дрібнички [items] в один список шарів (малюється векторним шаром без бітмапів). */
internal fun itemOps(items: List<SummerItem>, c: SummerColors): List<Op> {
    val b = SpriteBatch()
    for (i in items) {
        when (i.kind) {
            SummerKind.Sun -> sun(b, c, i.x, i.y, i.r)
            SummerKind.Gull -> gull(b, c, i.x, i.y, i.r)
            SummerKind.Wave -> waves(b, c, i.x, i.y, i.r)
            SummerKind.Umbrella -> umbrella(b, c, i.x, i.y, i.r)
            SummerKind.Starfish -> starfish(b, c, i.x, i.y, i.r)
            SummerKind.Crab -> crab(b, c, i.x, i.y, i.r)
            SummerKind.Ball -> ball(b, c, i.x, i.y, i.r)
            SummerKind.Shell -> fanShell(b, c, i.x, i.y, i.r)
        }
    }
    return b.ops()
}

private fun sun(b: SpriteBatch, c: SummerColors, x: Float, y: Float, r: Float) {
    val disk = r * 0.52f
    b.path(1, c.sun).dot(x, y, disk)
    b.path(2, c.outline, 2.2f).dot(x, y, disk)
    val rays = b.path(0, c.sun, 3.6f)
    for (i in 0 until 10) {
        val a = i * 2f * PI.toFloat() / 10f
        rays.moveTo(x + cos(a) * r * 0.7f, y + sin(a) * r * 0.7f)
        rays.lineTo(x + cos(a) * r * 0.98f, y + sin(a) * r * 0.98f)
    }
}

private fun gull(b: SpriteBatch, c: SummerColors, x: Float, y: Float, w: Float) {
    val width = if (w < 12f) 2.2f else if (w < 17f) 2.8f else 3.4f
    b.path(1, c.gull, width).apply {
        moveTo(x - w, y + 0.2f * w)
        quadraticTo(x - 0.55f * w, y - 1.0f * w, x, y + 0.12f * w)
        quadraticTo(x + 0.55f * w, y - 1.0f * w, x + w, y + 0.2f * w)
    }
}

private fun waves(b: SpriteBatch, c: SummerColors, x: Float, y: Float, r: Float) {
    val amp = r * 0.16f
    val p = b.path(1, c.wave, 2.6f)
    fun line(cy: Float, half: Float, n: Int) {
        val len = 2f * half / n
        val x0 = x - half
        p.moveTo(x0, cy)
        for (i in 0 until n) {
            p.quadraticTo(x0 + i * len + len * 0.25f, cy - 2f * amp, x0 + i * len + len * 0.5f, cy)
            p.quadraticTo(x0 + i * len + len * 0.75f, cy + 2f * amp, x0 + (i + 1) * len, cy)
        }
    }
    line(y - amp * 1.6f, r, 3)
    line(y + amp * 1.6f, r * 0.7f, 2)
}

private fun umbrella(b: SpriteBatch, c: SummerColors, x: Float, y: Float, r: Float) {
    val cy = y - 0.1f * r
    val canopy = Path().apply {
        moveTo(x - r, cy)
        arcTo(Rect(x - r, cy - 0.85f * r, x + r, cy + 0.85f * r), 180f, 180f, false)
        // Фестончики по нижньому краю.
        val sc = r * 2f / 4f
        for (i in 0 until 4) {
            quadraticTo(x + r - i * sc - sc * 0.5f, cy + 0.28f * r, x + r - (i + 1) * sc, cy)
        }
        close()
    }
    b.path(1, c.flag).addPath(canopy)
    b.path(2, c.shell).apply {
        moveTo(x, cy - 0.85f * r)
        lineTo(x - 0.36f * r, cy)
        lineTo(x + 0.36f * r, cy)
        close()
    }
    b.path(3, c.outline, 2.4f).apply {
        addPath(canopy)
        moveTo(x, cy - 0.85f * r)
        lineTo(x, cy - 0.85f * r - 4f)
        moveTo(x, cy)
        lineTo(x + 0.15f * r, y + r)
    }
}

private fun starfish(b: SpriteBatch, c: SummerColors, x: Float, y: Float, r: Float) {
    val star = Path()
    for (i in 0 until 10) {
        val a = (-90f + 36f * i) * PI.toFloat() / 180f
        val rr = if (i % 2 == 0) r else r * 0.46f
        val px = x + cos(a) * rr
        val py = y + sin(a) * rr
        if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
    }
    star.close()
    b.path(1, c.starfish).addPath(star)
    b.path(3, c.outline, 2.2f).addPath(star)
    val dots = b.path(2, c.sandLight)
    for (i in 0 until 5) {
        val a = (-90f + 72f * i) * PI.toFloat() / 180f
        dots.dot(x + cos(a) * r * 0.55f, y + sin(a) * r * 0.55f, max(1f, r * 0.07f))
    }
}

private fun crab(b: SpriteBatch, c: SummerColors, x: Float, y: Float, r: Float) {
    val shell = Path().apply { addOval(Rect(x - 0.55f * r, y - 0.2f * r, x + 0.55f * r, y + 0.5f * r)) }
    val clawL = Path().apply { dot(x - 0.72f * r, y - 0.42f * r, 0.27f * r) }
    val clawR = Path().apply { dot(x + 0.72f * r, y - 0.42f * r, 0.27f * r) }
    val fill = b.path(2, c.flag)
    fill.addPath(shell)
    fill.addPath(clawL)
    fill.addPath(clawR)
    val edge = b.path(3, c.outline, 2f)
    edge.addPath(shell)
    edge.addPath(clawL)
    edge.addPath(clawR)
    val legs = b.path(1, c.outline, 2f)
    for (s in floatArrayOf(-1f, 1f)) {
        for (i in 0 until 3) {
            val oy = y + (0.05f + 0.17f * i) * r
            legs.moveTo(x + s * 0.5f * r, oy)
            legs.lineTo(x + s * 0.92f * r, oy + 0.38f * r)
        }
        legs.moveTo(x + s * 0.2f * r, y - 0.18f * r)
        legs.lineTo(x + s * 0.22f * r, y - 0.55f * r)
    }
    b.path(4, c.outline).apply {
        dot(x - 0.22f * r, y - 0.58f * r, max(1.2f, 0.1f * r))
        dot(x + 0.22f * r, y - 0.58f * r, max(1.2f, 0.1f * r))
    }
}

private fun ball(b: SpriteBatch, c: SummerColors, x: Float, y: Float, r: Float) {
    val colors = arrayOf(c.flag, c.shell, c.sun, c.flag, c.shell, c.sun)
    val oval = Rect(x - r, y - r, x + r, y + r)
    for (i in 0 until 6) {
        b.path(1, colors[i]).apply {
            moveTo(x, y)
            arcTo(oval, -75f + 60f * i, 60f, false)
            close()
        }
    }
    b.path(2, c.outline, 2.2f).dot(x, y, r)
    b.path(3, c.shell).dot(x, y, max(1.6f, r * 0.14f))
}

private fun fanShell(b: SpriteBatch, c: SummerColors, cx: Float, by: Float, r: Float) {
    val oval = Rect(cx - r, by - r, cx + r, by + r)
    fun pt(deg: Float, k: Float): Offset {
        val a = deg * PI.toFloat() / 180f
        return Offset(cx + cos(a) * r * k, by + sin(a) * r * k)
    }
    val fan = Path().apply {
        moveTo(cx, by)
        lineTo(pt(210f, 1f).x, pt(210f, 1f).y)
        arcTo(oval, 210f, 120f, false)
        close()
    }
    b.path(1, c.shell).addPath(fan)
    val ribs = b.path(2, c.shellEdge, 1.5f)
    for (deg in floatArrayOf(225f, 247.5f, 270f, 292.5f, 315f)) {
        ribs.moveTo(cx, by)
        ribs.lineTo(pt(deg, 0.92f).x, pt(deg, 0.92f).y)
    }
    b.path(3, c.shellEdge, 2f).addPath(fan)
}

/** Кандидати, яких фільтр відкинув (для тесту й налагодження розкладки). */
internal fun droppedCandidates(zones: DecorZones = DecorZones()): List<SummerItem> =
    Candidates.filterNot { zones.isFree(Offset(it.x, it.y), it.r) && !touchesTiles(it) }
