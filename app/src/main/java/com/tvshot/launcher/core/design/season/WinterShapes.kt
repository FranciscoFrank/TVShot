package com.tvshot.launcher.core.design.season

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.tvshot.launcher.core.design.WinterColors
import java.util.Random
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Фігури зими (LN-29.2): власні векторні малюнки TV-Shot. Геометрія (розкладка снігу, дріт
 * гірлянди, кучугури, папороть інію, бурульки) — чисті функції в координатах макета 1920×1080
 * (або плитки), малювання лише множить їх на масштаб.
 */

/** Цятка чи сніжинка: центр і радіус у px макета. [flake] — сніжинка з шістьма променями. */
internal data class SnowSpot(val x: Float, val y: Float, val r: Float, val flake: Boolean)

/**
 * Детерміновано розкидає до [dots] цяток (радіус 2–6, дрібних більше) і [flakes] сніжинок
 * (радіус 6–12) у [area]. Усе лишається всередині [area], не потрапляє в [avoid], не накладається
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
        repeat(60) {
            val u = rnd.nextFloat()
            val r = if (flake) 6f + 6f * rnd.nextFloat() else 2f + 4f * u * u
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

// ---------------------------------------------------------------- розкладка сцени

/** Рядки плиток із запасом на масштаб фокуса: снігу над плитками немає. */
internal fun tileRowsBlocked(zones: DecorZones): List<Rect> = listOf(zones.bigTileRow, zones.smallTileRow)
    .map { Rect(it.left - 14f, it.top - 14f, it.right + 14f, it.bottom + 14f) }

/** Візерунки фону (кільця, сітка, хвиляста лінія, хрестики) й підказка кнопок: сніг їх оминає. */
internal val WinterPatternSpots = listOf(
    Rect(24f, 296f, 92f, 364f), // дуга
    Rect(1570f, 780f, 1850f, 935f), // точкова сітка
    Rect(320f, 830f, 610f, 895f), // хвиляста лінія
    Rect(750f, 865f, 895f, 925f), // «пілюля»
    Rect(990f, 805f, 1015f, 835f), // хрестик
    Rect(1318f, 893f, 1340f, 917f), // хрестик
    Rect(1165f, 825f, 1195f, 855f), // крапка
    Rect(700f, 1015f, 1220f, 1080f), // підказка кнопок
)

/** Сніговик внизу ліворуч, ялинка внизу праворуч і кучугури вздовж низу: снігу під ними немає. */
internal val WinterSceneSpots = listOf(
    Rect(88f, 875f, 212f, 1080f),
    Rect(1770f, 940f, 1895f, 1080f),
    Rect(0f, 1030f, 700f, 1080f),
    Rect(1220f, 1030f, 1920f, 1080f),
)

/** Сніг на весь екран: цятки й сніжинки лише в порожніх зонах, не під плитками й гірляндою. */
internal fun winterSnowSpots(zones: DecorZones): List<SnowSpot> {
    val avoid = tileRowsBlocked(zones) + WinterPatternSpots + WinterSceneSpots
    return scatterSnow(
        area = Rect(0f, 0f, zones.width, zones.height),
        dots = 120, flakes = 18, seed = 2901L, avoid = avoid, gap = 26f,
        reject = { x, y, r ->
            !zones.isFree(Offset(x, y), r + 4f) ||
                y - r < garlandWireY(x, zones.width) + BulbDrop + BulbRadius + 6f
        },
    )
}

// ---------------------------------------------------------------- гірлянда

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

/** Побудована заздалегідь гірлянда в пікселях канви: дріт, патрони (початок, кінець) і центри лампочок. */
internal class GarlandGeom(val wire: Path, val sockets: List<Pair<Offset, Offset>>, val bulbs: List<Offset>)

internal fun garlandGeom(width: Float, s: Float): GarlandGeom {
    val sockets = ArrayList<Pair<Offset, Offset>>()
    val bulbs = ArrayList<Offset>()
    for (arc in GarlandSags.indices) for (k in 0 until GarlandBulbsPerArc) {
        val c = garlandBulb(arc, k, width)
        sockets += Offset(c.x * s, garlandWireY(c.x, width) * s) to Offset(c.x * s, (c.y - BulbRadius * 0.4f) * s)
        bulbs += Offset(c.x * s, c.y * s)
    }
    return GarlandGeom(garlandWirePath(width, s), sockets, bulbs)
}

/** Малює гірлянду з [g]: дріт, патрони, лампочки, що чергують кольори. */
internal fun DrawScope.drawGarland(g: GarlandGeom, s: Float, w: WinterColors, palette: Array<Color>) {
    drawPath(g.wire, w.wire, style = Stroke(2.5f * s, cap = StrokeCap.Round))
    for (i in g.bulbs.indices) {
        drawLine(w.wire, g.sockets[i].first, g.sockets[i].second, 2.5f * s)
        drawCircle(palette[i % palette.size], BulbRadius * s, g.bulbs[i])
    }
}

// ---------------------------------------------------------------- сніжинки

private val ArmCos = FloatArray(6) { cos(Math.toRadians(it * 60.0 - 90.0)).toFloat() }
private val ArmSin = FloatArray(6) { sin(Math.toRadians(it * 60.0 - 90.0)).toFloat() }

/** Сніжинка (шість променів, на кожному дві гілочки) у пікселях канви; будується заздалегідь. */
internal fun flakePath(spot: SnowSpot, s: Float): Path {
    val path = Path()
    val cx = spot.x * s
    val cy = spot.y * s
    val r = spot.r * s
    for (i in 0 until 6) {
        val ax = ArmCos[i]
        val ay = ArmSin[i]
        path.moveTo(cx, cy)
        path.lineTo(cx + ax * r, cy + ay * r)
        // Гілочки на 60 % променя під ±50° до нього.
        val bx = cx + ax * r * 0.6f
        val by = cy + ay * r * 0.6f
        val bl = r * 0.35f
        for (sign in floatArrayOf(-1f, 1f)) {
            val a = Math.atan2(ay.toDouble(), ax.toDouble()) + sign * Math.toRadians(50.0)
            path.moveTo(bx, by)
            path.lineTo(bx + cos(a).toFloat() * bl, by + sin(a).toFloat() * bl)
        }
    }
    return path
}

/** Сніг у пікселях канви: цятки (центри, радіуси макета) і готові контури сніжинок. */
internal class SnowGeom(val dots: List<SnowSpot>, val flakes: List<Path>)

internal fun snowGeom(spots: List<SnowSpot>, s: Float): SnowGeom =
    SnowGeom(spots.filter { !it.flake }, spots.filter { it.flake }.map { flakePath(it, s) })

/** Цятки й сніжинки: біла заливка з тонким контуром [edge]. */
internal fun DrawScope.drawSnow(g: SnowGeom, s: Float, snow: Color, edge: Color) {
    val edgeSoft = edge.copy(alpha = 0.85f)
    for (p in g.dots) {
        val c = Offset(p.x * s, p.y * s)
        drawCircle(edgeSoft, p.r * s + 1.2f * s, c)
        drawCircle(snow, p.r * s, c)
    }
    val outline = Stroke(3.6f * s, cap = StrokeCap.Round)
    val body = Stroke(1.8f * s, cap = StrokeCap.Round)
    for (f in g.flakes) {
        drawPath(f, edgeSoft, style = outline)
        drawPath(f, snow, style = body)
    }
}

// ---------------------------------------------------------------- кучугури

/** Горб кучугури: центр, висота й ширина (px макета). */
internal data class Bump(val cx: Float, val h: Float, val wd: Float)

internal val DriftLeft = listOf(
    Bump(30f, 26f, 70f), Bump(150f, 46f, 90f), Bump(290f, 22f, 80f),
    Bump(430f, 14f, 90f), Bump(560f, 18f, 70f), Bump(630f, 8f, 40f),
)
internal val DriftRight = listOf(
    Bump(1330f, 10f, 60f), Bump(1450f, 18f, 90f), Bump(1600f, 12f, 80f),
    Bump(1760f, 32f, 90f), Bump(1890f, 24f, 60f),
)

/** Висота кучугури (px макета) в точці [x]: сума гладких горбів, на краях спадає до нуля. */
internal fun driftHeight(x: Float, bumps: List<Bump>): Float {
    var h = 0f
    for (b in bumps) {
        val d = (x - b.cx) / b.wd
        h += b.h * exp(-d * d)
    }
    return h
}

/** Кучугура між [x0] і [x1] до низу екрана [bottom]: замкнена заливка й відкрита лінія верхнього краю. */
internal fun driftPaths(x0: Float, x1: Float, bottom: Float, bumps: List<Bump>, s: Float): Pair<Path, Path> {
    val fill = Path()
    val line = Path()
    fill.moveTo(x0 * s, bottom * s)
    var x = x0
    var first = true
    while (true) {
        val y = (bottom - driftHeight(x, bumps)) * s
        fill.lineTo(x * s, y)
        if (first) line.moveTo(x * s, y) else line.lineTo(x * s, y)
        first = false
        if (x >= x1) break
        x = minOf(x + 10f, x1)
    }
    fill.lineTo(x1 * s, bottom * s)
    fill.close()
    return fill to line
}

// ---------------------------------------------------------------- сніговик

/** Куля сніговика: центр і радіус (px макета). */
internal data class Ball(val cx: Float, val cy: Float, val r: Float)

/** Три кулі сніговика з центром [cx], що стоїть на лінії [baseY] (знизу вгору: тулуб, груди, голова). */
internal fun snowmanBalls(cx: Float, baseY: Float): List<Ball> = listOf(
    Ball(cx, baseY - 34f, 36f),
    Ball(cx, baseY - 34f - 36f - 18f, 26f),
    Ball(cx, baseY - 34f - 36f - 18f - 26f - 14f, 19f),
)

/** Сніговик: кулі з контуром, капелюх, ніс-морквина, очі, ґудзики, шарф і руки-гілки. */
internal fun DrawScope.drawSnowman(cx: Float, baseY: Float, s: Float, w: WinterColors) {
    val balls = snowmanBalls(cx, baseY)
    val head = balls[2]
    val chest = balls[1]
    // Руки позаду куль.
    val arm = 3.5f * s
    drawLine(w.wire, Offset((cx - 22f) * s, (chest.cy - 2f) * s), Offset((cx - 58f) * s, (chest.cy - 28f) * s), arm, StrokeCap.Round)
    drawLine(w.wire, Offset((cx + 22f) * s, (chest.cy - 2f) * s), Offset((cx + 58f) * s, (chest.cy - 20f) * s), arm, StrokeCap.Round)
    for (b in balls) {
        val c = Offset(b.cx * s, b.cy * s)
        drawCircle(w.snowEdge, (b.r + 1.6f) * s, c)
        drawCircle(w.snow, b.r * s, c)
    }
    // Шарф: смуга на шиї й хвіст униз.
    val neckY = (head.cy + head.r - 2f) * s
    drawLine(w.bulbBrick, Offset((cx - 20f) * s, neckY), Offset((cx + 20f) * s, neckY), 9f * s, StrokeCap.Round)
    drawLine(w.bulbBrick, Offset((cx + 12f) * s, neckY), Offset((cx + 16f) * s, neckY + 24f * s), 8f * s, StrokeCap.Round)
    // Капелюх: криси й циліндр зі смужкою.
    val hatY = head.cy - head.r + 3f
    drawRoundRect(w.coal, Offset((cx - 26f) * s, (hatY - 4f) * s), Size(52f * s, 8f * s), CornerRadius(4f * s))
    drawRoundRect(w.coal, Offset((cx - 15f) * s, (hatY - 30f) * s), Size(30f * s, 30f * s), CornerRadius(3f * s))
    drawRect(w.bulbBrick, Offset((cx - 15f) * s, (hatY - 11f) * s), Size(30f * s, 5f * s))
    // Обличчя: очі й ніс-морквина.
    drawCircle(w.coal, 2.6f * s, Offset((cx - 7f) * s, (head.cy - 5f) * s))
    drawCircle(w.coal, 2.6f * s, Offset((cx + 7f) * s, (head.cy - 5f) * s))
    drawLine(w.bulbAmber, Offset(cx * s, (head.cy + 1f) * s), Offset((cx + 17f) * s, (head.cy + 5f) * s), 6f * s, StrokeCap.Round)
    // Ґудзики.
    for (dy in floatArrayOf(-10f, 4f, 18f)) drawCircle(w.coal, 2.8f * s, Offset(cx * s, (chest.cy + dy) * s))
    drawCircle(w.coal, 3f * s, Offset(cx * s, (balls[0].cy - 8f) * s))
    drawCircle(w.coal, 3f * s, Offset(cx * s, (balls[0].cy + 10f) * s))
}

// ---------------------------------------------------------------- ялинка

/** Ярус ялинки: верхівка, основа й півширина відносно верхівки всієї ялинки (px макета). */
internal data class Tier(val apexY: Float, val baseY: Float, val halfW: Float)

internal val FirTiers = listOf(Tier(0f, 45f, 28f), Tier(20f, 67f, 38f), Tier(40f, 89f, 48f))

/** Контури ялинки в пікселях канви: яруси, «шапки» снігу на них (зубчасті) і центри ліхтариків. */
internal class FirGeom(val tiers: Path, val snow: Path, val lights: List<Offset>)

internal fun firGeom(cx: Float, topY: Float, s: Float): FirGeom {
    val tiers = Path()
    val snow = Path()
    val lights = ArrayList<Offset>()
    for (t in FirTiers) {
        val ay = topY + t.apexY
        val by = topY + t.baseY
        tiers.moveTo(cx * s, ay * s)
        tiers.lineTo((cx + t.halfW) * s, by * s)
        tiers.lineTo((cx - t.halfW) * s, by * s)
        tiers.close()
        val sy = ay + (by - ay) * 0.38f
        val sw = t.halfW * 0.38f
        snow.moveTo(cx * s, ay * s)
        snow.lineTo((cx + sw) * s, sy * s)
        snow.lineTo((cx + sw * 0.4f) * s, (sy - 4f) * s)
        snow.lineTo(cx * s, (sy + 2f) * s)
        snow.lineTo((cx - sw * 0.4f) * s, (sy - 4f) * s)
        snow.lineTo((cx - sw) * s, sy * s)
        snow.close()
        lights += Offset((cx + t.halfW * 0.55f) * s, (by - 7f) * s)
        lights += Offset((cx - t.halfW * 0.5f) * s, (by - 12f) * s)
    }
    return FirGeom(tiers, snow, lights)
}

internal fun DrawScope.drawFir(g: FirGeom, cx: Float, topY: Float, s: Float, w: WinterColors, palette: Array<Color>) {
    drawRect(w.wire, Offset((cx - 5f) * s, (topY + 88f) * s), Size(10f * s, 14f * s))
    drawPath(g.tiers, w.fir)
    drawPath(g.tiers, w.snowEdge.copy(alpha = 0.6f), style = Stroke(1.5f * s))
    drawPath(g.snow, w.snow)
    for (i in g.lights.indices) drawCircle(palette[i % palette.size], 3.4f * s, g.lights[i])
}

// ---------------------------------------------------------------- плитки: шапка, бурульки, іній

/** Глибина «шапки» (px плитки) у частках ширини: на боках тягнеться вниз по краю, між краплями мілка. */
private val CapEdge = arrayOf(
    0f to 30f, 0.08f to 24f, 0.18f to 14f, 0.27f to 22f, 0.36f to 12f, 0.47f to 11f,
    0.58f to 21f, 0.68f to 12f, 0.78f to 13f, 0.88f to 22f, 0.95f to 26f, 1f to 30f,
)

/** Поля за краями плитки, щоб після обрізання по заокругленнях не лишалося щілин. */
private const val CapBleed = 2f

/** Глибина нижнього краю «шапки» (px плитки) у частці ширини [f] (лінійно між вузлами). */
internal fun capDepthAt(f: Float): Float {
    val t = f.coerceIn(0f, 1f)
    for (i in 1 until CapEdge.size) {
        if (t <= CapEdge[i].first) {
            val (f0, d0) = CapEdge[i - 1]
            val (f1, d1) = CapEdge[i]
            return d0 + (d1 - d0) * (t - f0) / (f1 - f0)
        }
    }
    return CapEdge.last().second
}

/**
 * «Шапка» снігу на верхньому краї плитки завширшки [width]: покриває весь верх і спускається боками
 * (обрізати треба формою плитки з її заокругленнями, тоді вона огинає кути), нижній край м'яко
 * хвилястий із краплями. Малюється в пікселях плитки.
 */
internal fun snowCapPath(width: Float): Path = Path().apply {
    val span = width + 2f * CapBleed
    fun px(i: Int) = -CapBleed + CapEdge[i].first * span
    fun py(i: Int) = CapEdge[i].second
    moveTo(-CapBleed, -CapBleed)
    lineTo(width + CapBleed, -CapBleed)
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

/** Бурулька: центр верху, довжина й півширина (px плитки). */
internal data class Icicle(val x: Float, val len: Float, val halfW: Float)

/** Частки ширини й довжини бурульок: лише правіше за пластину іконки (від 30 % ширини). */
private val IcicleSpec = arrayOf(0.36f to 14f, 0.47f to 9f, 0.58f to 24f, 0.68f to 11f, 0.88f to 18f)

internal fun capIcicles(width: Float): List<Icicle> =
    IcicleSpec.map { (f, len) -> Icicle(f * width, len, if (len > 15f) 4.5f else 3.5f) }

/** Бурульки під «шапкою» одним контуром (вершини гострі); верх ховається під шапкою. */
internal fun icicleShapesPath(width: Float): Path = Path().apply {
    for (ic in capIcicles(width)) {
        val top = capDepthAt(ic.x / width) - 4f
        moveTo(ic.x - ic.halfW, top)
        lineTo(ic.x + ic.halfW, top)
        lineTo(ic.x + ic.halfW * 0.15f, top + 4f + ic.len)
        lineTo(ic.x - ic.halfW * 0.15f, top + 4f + ic.len)
        close()
    }
}

/**
 * Відрізки гілки інею (папороті): стебло завдовжки [length] від ([ox], [oy]) у напрямку одиничного
 * вектора ([dx], [dy]), на ньому [branches] пар гілок під ±55° (до верхівки коротшають), на кожній
 * гілці ще пара підгілок. Формат: x0, y0, x1, y1 підряд.
 */
internal fun frostFernSegments(
    ox: Float, oy: Float, dx: Float, dy: Float, length: Float, branches: Int = 6,
): FloatArray {
    val out = ArrayList<Float>((1 + branches * 6) * 4)
    fun seg(x0: Float, y0: Float, x1: Float, y1: Float) {
        out += x0; out += y0; out += x1; out += y1
    }
    fun rot(x: Float, y: Float, deg: Double): Pair<Float, Float> {
        val a = Math.toRadians(deg)
        val c = cos(a).toFloat()
        val s = sin(a).toFloat()
        return (x * c - y * s) to (x * s + y * c)
    }
    seg(ox, oy, ox + dx * length, oy + dy * length)
    for (i in 1..branches) {
        val t = 0.12f + i * (0.84f / branches)
        val bx = ox + dx * length * t
        val by = oy + dy * length * t
        val bl = length * 0.42f * (1f - 0.75f * t)
        for (sign in doubleArrayOf(-55.0, 55.0)) {
            val (ux, uy) = rot(dx, dy, sign)
            seg(bx, by, bx + ux * bl, by + uy * bl)
            val mx = bx + ux * bl * 0.55f
            val my = by + uy * bl * 0.55f
            for (sub in doubleArrayOf(-50.0, 50.0)) {
                val (vx, vy) = rot(ux, uy, sub)
                seg(mx, my, mx + vx * bl * 0.38f, my + vy * bl * 0.38f)
            }
        }
    }
    return out.toFloatArray()
}

/** Відрізки інею плитки [width]×[height] з заокругленням [corner]: велика папороть угорі праворуч і мала внизу. */
internal fun tileFrostSegments(width: Float, height: Float, corner: Float): FloatArray {
    val k = sqrt(0.5f)
    // Верхній правий: росте від правого краю під «шапкою» всередину й униз.
    val top = frostFernSegments(width - 4f, 34f, -0.8f, 0.6f, 84f)
    // Нижній правий: дрібна, у самому куті.
    val bottom = frostFernSegments(width - corner * 0.45f, height - corner * 0.45f, -k, -k, 42f, branches = 4)
    return top + bottom
}

internal fun tileFrostPath(width: Float, height: Float, corner: Float): Path {
    val segs = tileFrostSegments(width, height, corner)
    return Path().apply {
        var i = 0
        while (i < segs.size) {
            moveTo(segs[i], segs[i + 1])
            lineTo(segs[i + 2], segs[i + 3])
            i += 4
        }
    }
}
