package com.tvshot.launcher.core.design.season

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.tvshot.launcher.core.design.HalloweenColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/*
 * Фігури Гелловіну (LN-29.3). Усе в px макета 1920×1080. Чиста геометрія розкладки
 * ([halloweenSpots]) не залежить від малювання й покрита тестом; решта будує заздалегідь
 * `Path`-и ([Piece]) у локальних координатах (початок у центрі фігури), а [placed] переносить їх у
 * пікселі канви. Фігури растеризує групами [HalloweenDecor] ([drawPieces], LN-17.6).
 */

/** Одна деталь малюнка: шлях у пікселях канви, колір і товщина лінії (0 — заливка, px макета). */
internal class Piece(val path: Path, val color: Color, val stroke: Float = 0f)

/** Малює [pieces] (шляхи вже в пікселях канви); [s] — коефіцієнт макет → пікселі для товщини ліній. */
internal fun DrawScope.drawPieces(pieces: List<Piece>, s: Float) {
    for (p in pieces) {
        if (p.stroke == 0f) {
            drawPath(p.path, p.color)
        } else {
            drawPath(p.path, p.color, style = Stroke(p.stroke * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** Переносить локальні шляхи в канву: поворот [angle]°, дзеркало ([flipX], [flipY]), зсув у ([x], [y]) макета. */
internal fun List<Piece>.placed(
    x: Float, y: Float, s: Float, angle: Float = 0f, flipX: Float = 1f, flipY: Float = 1f,
): List<Piece> {
    val m = Matrix()
    m.translate(x * s, y * s)
    if (angle != 0f) m.rotateZ(angle)
    m.scale(flipX * s, flipY * s)
    for (p in this) p.path.transform(m)
    return this
}

private fun MutableList<Piece>.fill(color: Color, build: Path.() -> Unit) {
    add(Piece(Path().apply(build), color))
}

private fun MutableList<Piece>.line(color: Color, width: Float, build: Path.() -> Unit) {
    add(Piece(Path().apply(build), color, width))
}

/** Заливка з контуром (два окремі шляхи: [placed] змінює їх на місці). */
private fun MutableList<Piece>.fillEdge(fill: Color, edge: Color, width: Float, build: Path.() -> Unit) {
    fill(fill, build)
    line(edge, width, build)
}

private fun Path.oval(cx: Float, cy: Float, rx: Float, ry: Float) = addOval(Rect(cx - rx, cy - ry, cx + rx, cy + ry))

// ---------------------------------------------------------------------------------------------
// Фігури (початок координат у центрі, r — радіус «footprint» у px макета)
// ---------------------------------------------------------------------------------------------

/**
 * Чверть павутини з кутом у (0,0), промені йдуть у +x/+y (дзеркаліть через [placed]). 6 променів,
 * 4 кільця-дуги (хорди провисають до кута).
 */
internal fun cobwebPieces(c: HalloweenColors, r: Float): List<Piece> =
    buildList { line(c.web, 2f) { cobwebPath(this, r) } }

internal fun cobwebPath(path: Path, r: Float) {
    val threads = 6
    val radii = floatArrayOf(0.3f * r, 0.55f * r, 0.78f * r, r)
    fun pt(k: Int, rad: Float): Offset {
        val a = (PI / 2) * k / (threads - 1)
        return Offset(rad * cos(a).toFloat(), rad * sin(a).toFloat())
    }
    for (k in 0 until threads) {
        path.moveTo(0f, 0f)
        val p = pt(k, r)
        path.lineTo(p.x, p.y)
    }
    for (rad in radii) {
        var prev = pt(0, rad)
        path.moveTo(prev.x, prev.y)
        for (k in 1 until threads) {
            val next = pt(k, rad)
            val mx = (prev.x + next.x) / 2
            val my = (prev.y + next.y) / 2
            path.quadraticBezierTo(mx - mx * 0.22f, my - my * 0.22f, next.x, next.y)
            prev = next
        }
    }
}

/** Павучок на нитці завдовжки [thread] над тілом (тіло в (0,0), нитка вгору до (0,-thread)). */
internal fun spiderPieces(c: HalloweenColors, thread: Float): List<Piece> = buildList {
    line(c.web, 1.6f) {
        moveTo(0f, -thread)
        lineTo(0f, -4f)
    }
    line(c.ink, 1.5f) {
        for (side in intArrayOf(-1, 1)) {
            for (i in 0 until 4) {
                val dy = -5f + i * 3.4f
                moveTo(side * 4f, dy)
                lineTo(side * 11f, dy - 6f + i)
                lineTo(side * 15f, dy + 4f)
            }
        }
    }
    fill(c.ink) {
        oval(0f, 3f, 7f, 7f)
        oval(0f, -4.5f, 4.5f, 4.5f)
    }
}

/** Гарбузик шириною [w] із центром у (0,0); обличчя від 34 px. */
internal fun pumpkinPieces(c: HalloweenColors, w: Float): List<Piece> = buildList {
    val h = w * 0.82f
    fill(c.pumpkin) {
        oval(-w * 0.19f, 0f, w * 0.31f, h / 2)
        oval(w * 0.19f, 0f, w * 0.31f, h / 2)
        oval(0f, 0f, w * 0.29f, h / 2)
    }
    line(c.pumpkinFace.copy(alpha = 0.3f), 1.5f) { oval(0f, 0f, w * 0.29f, h / 2) }
    val top = -h / 2
    fill(c.pumpkinStem) {
        moveTo(-3f, top + 3f)
        lineTo(-2f, top - 6f)
        lineTo(3f, top - 7f)
        lineTo(3f, top + 3f)
        close()
    }
    fill(c.pumpkinStem) {
        moveTo(3f, top + 1f)
        quadraticBezierTo(9f, top - 9f, 15f, top - 4f)
        quadraticBezierTo(9f, top + 1f, 3f, top + 1f)
        close()
    }
    if (w >= 34f) {
        val ey = -h * 0.1f
        val e = w * 0.09f
        for (side in intArrayOf(-1, 1)) {
            val ex = side * w * 0.17f
            fill(c.pumpkinFace) {
                moveTo(ex, ey - e)
                lineTo(ex - e, ey + e * 0.8f)
                lineTo(ex + e, ey + e * 0.8f)
                close()
            }
        }
        line(c.pumpkinFace, 2f) {
            arcTo(Rect(-w * 0.19f, 0f, w * 0.19f, h * 0.3f), 25f, 130f, true)
        }
    }
}

/** Кажанчик із розмахом ≈ 44 px × [k], силует; центр у (0,0). */
internal fun batPieces(c: HalloweenColors, k: Float): List<Piece> = buildList {
    fill(c.ink) {
        fun x(v: Float, side: Int) = side * v * k
        fun y(v: Float) = v * k
        moveTo(x(0f, 1), y(-4f))
        for (side in intArrayOf(1, -1)) {
            lineTo(x(2.5f, side), y(-9f))
            lineTo(x(4f, side), y(-4f))
            quadraticBezierTo(x(14f, side), y(-12f), x(22f, side), y(-5f))
            quadraticBezierTo(x(19f, side), y(0f), x(15f, side), y(0f))
            quadraticBezierTo(x(13f, side), y(5f), x(9f, side), y(3f))
            quadraticBezierTo(x(7f, side), y(8f), x(3f, side), y(5f))
            lineTo(x(0f, side), y(9f))
            if (side == 1) {
                lineTo(x(0f, -1), y(9f))
                lineTo(x(3f, -1), y(5f))
                quadraticBezierTo(x(7f, -1), y(8f), x(9f, -1), y(3f))
                quadraticBezierTo(x(13f, -1), y(5f), x(15f, -1), y(0f))
                quadraticBezierTo(x(19f, -1), y(0f), x(22f, -1), y(-5f))
                quadraticBezierTo(x(14f, -1), y(-12f), x(4f, -1), y(-4f))
                lineTo(x(2.5f, -1), y(-9f))
                break
            }
        }
        close()
    }
}

/**
 * Привидик заввишки 2r (ширина 1,65r). [pose]: 0 — руки опущені й «о»-ротик, 1 — руки вгору й
 * усмішка з рум'янцем, 2 — одна рука вгору, заплющені оченята й широка усмішка.
 */
internal fun ghostPieces(c: HalloweenColors, r: Float, pose: Int): List<Piece> = buildList {
    val w = r * 1.65f
    val h = r * 2f
    val hw = w / 2
    val top = -h / 2
    val bottom = h / 2
    val hem = bottom - h * 0.12f
    for (side in intArrayOf(-1, 1)) {
        val up = pose == 1 || (pose == 2 && side == 1)
        val ay = if (up) -h * 0.14f else h * 0.08f
        fillEdge(c.ghost, c.ghostEdge, 2.5f) { oval(side * (hw + w * 0.02f), ay, w * 0.1f, w * 0.15f) }
    }
    fillEdge(c.ghost, c.ghostEdge, 2.5f) {
        moveTo(-hw, top + hw)
        arcTo(Rect(-hw, top, hw, top + w), 180f, 180f, false)
        lineTo(hw, hem)
        for (i in 0 until 3) {
            val x0 = hw - i * w / 3
            val x1 = x0 - w / 3
            quadraticBezierTo((x0 + x1) / 2, 2 * bottom - hem, x1, hem)
        }
        close()
    }
    val ey = -h * 0.1f
    for (side in intArrayOf(-1, 1)) {
        val ex = side * w * 0.2f
        if (pose == 2) {
            line(c.pumpkinFace, 2.2f) {
                moveTo(ex - w * 0.07f, ey + w * 0.03f)
                quadraticBezierTo(ex, ey - w * 0.1f, ex + w * 0.07f, ey + w * 0.03f)
            }
        } else {
            fill(c.pumpkinFace) { oval(ex, ey, w * 0.065f, w * 0.1f) }
        }
        if (pose != 0) fill(c.candyA.copy(alpha = 0.45f)) { oval(side * w * 0.3f, h * 0.07f, w * 0.07f, w * 0.045f) }
    }
    when (pose) {
        0 -> fill(c.pumpkinFace) { oval(0f, h * 0.12f, w * 0.07f, w * 0.09f) }
        1 -> line(c.pumpkinFace, 2.2f) {
            moveTo(-w * 0.1f, h * 0.09f)
            quadraticBezierTo(0f, h * 0.2f, w * 0.1f, h * 0.09f)
        }
        else -> fill(c.pumpkinFace) {
            moveTo(-w * 0.11f, h * 0.08f)
            quadraticBezierTo(0f, h * 0.3f, w * 0.11f, h * 0.08f)
            close()
        }
    }
}

/** Повний місяць із кратерами. */
internal fun moonPieces(c: HalloweenColors, r: Float): List<Piece> = buildList {
    fillEdge(c.moon, c.moonEdge, 2f) { oval(0f, 0f, r, r) }
    fill(c.crater) {
        oval(-r * 0.3f, -r * 0.3f, r * 0.22f, r * 0.22f)
        oval(r * 0.32f, -r * 0.05f, r * 0.15f, r * 0.15f)
        oval(-r * 0.1f, r * 0.38f, r * 0.2f, r * 0.2f)
        oval(r * 0.45f, r * 0.45f, r * 0.08f, r * 0.08f)
    }
}

/** Місяць-серп (опуклістю вліво). */
internal fun crescentPieces(c: HalloweenColors, r: Float): List<Piece> = buildList {
    fun crescent() = Path.combine(
        PathOperation.Difference,
        Path().apply { oval(0f, 0f, r, r) },
        Path().apply { oval(r * 0.5f, -r * 0.12f, r * 0.84f, r * 0.84f) },
    )
    add(Piece(crescent(), c.moon))
    add(Piece(crescent(), c.moonEdge, 2f))
}

/** Цукерка в обгортці: бантики по боках, довжина 2r. */
internal fun candyPieces(c: HalloweenColors, r: Float): List<Piece> = buildList {
    for (side in intArrayOf(-1, 1)) {
        val twist: Path.() -> Unit = {
            moveTo(side * r * 0.4f, 0f)
            lineTo(side * r, -r * 0.42f)
            lineTo(side * r, r * 0.42f)
            close()
        }
        fill(c.candyB, twist)
        line(c.edge, 1.5f, twist)
    }
    fill(c.candyA) { oval(0f, 0f, r * 0.55f, r * 0.4f) }
    line(c.edge, 1.5f) { oval(0f, 0f, r * 0.55f, r * 0.4f) }
    line(c.ghost.copy(alpha = 0.7f), 2f) {
        moveTo(-r * 0.2f, -r * 0.22f)
        quadraticBezierTo(r * 0.05f, 0f, -r * 0.2f, r * 0.22f)
    }
}

/** Цукрова кукурудза: трикутник заввишки 2r, смуги біла, оранжева, жовта. */
internal fun cornPieces(c: HalloweenColors, r: Float): List<Piece> = buildList {
    val half = r * 0.75f
    fun halfAt(y: Float) = half * (y + r) / (2 * r)
    val y1 = -r * 0.35f
    val y2 = r * 0.25f
    fill(c.cornWhite) {
        moveTo(0f, -r)
        lineTo(halfAt(y1), y1)
        lineTo(-halfAt(y1), y1)
        close()
    }
    fill(c.cornOrange) {
        moveTo(-halfAt(y1), y1)
        lineTo(halfAt(y1), y1)
        lineTo(halfAt(y2), y2)
        lineTo(-halfAt(y2), y2)
        close()
    }
    fill(c.cornYellow) {
        moveTo(-halfAt(y2), y2)
        lineTo(halfAt(y2), y2)
        lineTo(half, r)
        lineTo(-half, r)
        close()
    }
    line(c.edge, 1.5f) {
        moveTo(0f, -r)
        lineTo(half, r)
        lineTo(-half, r)
        close()
    }
}

/**
 * Свічки з полум'ям на блюдці: [variant] 0 — три свічки, 1 — пара. Центр у (0,0), блюдце внизу
 * (y = r), полум'я вгорі в межах ±r.
 */
internal fun candlesPieces(c: HalloweenColors, r: Float, variant: Int): List<Piece> = buildList {
    val heights = if (variant == 0) floatArrayOf(r * 0.8f, r * 1.1f, r * 0.65f) else floatArrayOf(r * 0.9f, r * 0.6f)
    val gap = 24f
    val baseY = r - 6f
    val start = -gap * (heights.size - 1) / 2
    val plateHalf = gap * heights.size / 2 + 4f
    fillEdge(c.web, c.edge, 1.5f) {
        addRoundRect(RoundRect(Rect(-plateHalf, baseY, plateHalf, baseY + 6f), CornerRadius(3f)))
    }
    for ((i, hgt) in heights.withIndex()) {
        val cx = start + i * gap
        val topY = baseY - hgt
        fillEdge(c.wax, c.edge, 1.8f) {
            addRoundRect(RoundRect(Rect(cx - 8f, topY, cx + 8f, baseY), CornerRadius(3f)))
        }
        fill(c.wax) { oval(cx + 4f, topY + 7f, 2.6f, 6f) }
        line(c.ink, 1.5f) {
            moveTo(cx, topY)
            lineTo(cx, topY - 5f)
        }
        val fb = topY - 4f
        val ft = topY - 25f
        fill(c.flame) {
            moveTo(cx, ft)
            cubicTo(cx + 10f, ft + 11f, cx + 7f, fb, cx, fb)
            cubicTo(cx - 7f, fb, cx - 10f, ft + 11f, cx, ft)
            close()
        }
        fill(c.flameCore) {
            moveTo(cx, ft + 9f)
            cubicTo(cx + 5f, ft + 14f, cx + 3.5f, fb - 1f, cx, fb - 1f)
            cubicTo(cx - 3.5f, fb - 1f, cx - 5f, ft + 14f, cx, ft + 9f)
            close()
        }
    }
}

/** Відьомський капелюх із вигнутою верхівкою, ширина крис 2r. */
internal fun hatPieces(c: HalloweenColors, r: Float): List<Piece> = buildList {
    fill(c.ink) { oval(0f, r * 0.6f, r, r * 0.2f) }
    fill(c.ink) {
        moveTo(-r * 0.52f, r * 0.55f)
        cubicTo(-r * 0.42f, -r * 0.1f, -r * 0.1f, -r * 0.55f, r * 0.55f, -r * 0.95f)
        cubicTo(r * 0.28f, -r * 0.4f, r * 0.45f, r * 0.1f, r * 0.52f, r * 0.55f)
        close()
    }
    fill(c.pumpkin) {
        moveTo(-r * 0.46f, r * 0.2f)
        lineTo(r * 0.47f, r * 0.2f)
        lineTo(r * 0.5f, r * 0.45f)
        lineTo(-r * 0.5f, r * 0.45f)
        close()
    }
    line(c.star, 1.8f) {
        addRoundRect(RoundRect(Rect(-r * 0.12f, r * 0.24f, r * 0.12f, r * 0.42f), CornerRadius(2f)))
    }
}

/** Чотирипроменева зірочка радіусом [r] (увігнуті сторони). */
internal fun starPieces(c: HalloweenColors, r: Float): List<Piece> = buildList {
    fill(c.star) {
        moveTo(0f, -r)
        quadraticBezierTo(0f, 0f, r, 0f)
        quadraticBezierTo(0f, 0f, 0f, r)
        quadraticBezierTo(0f, 0f, -r, 0f)
        quadraticBezierTo(0f, 0f, 0f, -r)
        close()
    }
}

// ---------------------------------------------------------------------------------------------
// Розкладка (чиста геометрія)
// ---------------------------------------------------------------------------------------------

internal enum class HalloweenKind { Cobweb, Spider, Pumpkin, Bat, Ghost, Moon, Crescent, Candy, Corn, Candles, Hat, Star }

/**
 * Одне місце на екрані. [size]: для павутини радіус променів, для гарбуза ширина, для решти радіус
 * «footprint». [variant]: поза привидика, кількість свічок; для павутини 1 — дзеркало (правий
 * кут). [angle]: поворот у градусах.
 */
internal data class HalloweenSpot(
    val kind: HalloweenKind,
    val x: Float,
    val y: Float,
    val size: Float,
    val variant: Int = 0,
    val angle: Float = 0f,
) {
    /** Радіус кола, що вміщує фігуру (px макета), для фільтрації й перевірки перетинів. */
    val footprint: Float
        get() = when (kind) {
            HalloweenKind.Spider -> 22f
            HalloweenKind.Pumpkin -> size * 0.6f
            else -> size
        }
}

/** Місця візерунка фону й плитки, які сезонні фігури мають оминати (px макета). */
internal fun halloweenAvoid(zones: DecorZones): List<Rect> = listOf(
    zones.bigTileRow,
    zones.smallTileRow,
    Rect(1570f, 780f, 1850f, 935f), // точкова сітка
    Rect(320f, 830f, 610f, 895f), // хвиляста лінія
    Rect(750f, 865f, 895f, 925f), // «пілюля»
    Rect(990f, 805f, 1015f, 835f), // хрестик
    Rect(1318f, 893f, 1340f, 917f), // хрестик
    Rect(1165f, 825f, 1195f, 855f), // крапка
)

private fun HalloweenSpot.overlapsRect(rect: Rect, gap: Float): Boolean {
    val dx = maxOf(rect.left - x, 0f, x - rect.right)
    val dy = maxOf(rect.top - y, 0f, y - rect.bottom)
    return hypot(dx, dy) < footprint + gap
}

private fun HalloweenSpot.overlapsSpot(o: HalloweenSpot, gap: Float): Boolean {
    // Гарбузи в «грядці» можуть частково накладатися один на одного.
    if (kind == HalloweenKind.Pumpkin && o.kind == HalloweenKind.Pumpkin) return false
    return hypot(x - o.x, y - o.y) < footprint + o.footprint + gap
}

private fun bat(x: Float, y: Float, k: Float, angle: Float = 0f) =
    HalloweenSpot(HalloweenKind.Bat, x, y, 22f * k, angle = angle)

private fun ghost(x: Float, y: Float, r: Float, pose: Int) = HalloweenSpot(HalloweenKind.Ghost, x, y, r, pose)
private fun star(x: Float, y: Float, r: Float) = HalloweenSpot(HalloweenKind.Star, x, y, r)
private fun candy(x: Float, y: Float, r: Float, angle: Float) = HalloweenSpot(HalloweenKind.Candy, x, y, r, angle = angle)
private fun corn(x: Float, y: Float, r: Float, angle: Float) = HalloweenSpot(HalloweenKind.Corn, x, y, r, angle = angle)
private fun pumpkin(x: Float, y: Float, w: Float) = HalloweenSpot(HalloweenKind.Pumpkin, x, y, w)

/** Якорі з першого раунду: павутинки, павучок, кажанчик над годинником і гарбузики в кутах. */
private fun fixedSpots(zones: DecorZones): List<HalloweenSpot> = listOf(
    HalloweenSpot(HalloweenKind.Cobweb, 0f, 0f, 96f),
    HalloweenSpot(HalloweenKind.Cobweb, zones.width, 0f, 86f, variant = 1),
    HalloweenSpot(HalloweenKind.Spider, 40f, 168f, 22f),
    HalloweenSpot(HalloweenKind.Bat, zones.nearClock.x, zones.nearClock.y, 22f),
    pumpkin(1790f, 1002f, 58f),
    pumpkin(1735f, 1012f, 38f),
    pumpkin(195f, 1004f, 54f),
    pumpkin(140f, 1014f, 36f),
)

/** Кандидати за пріоритетом: що не пройшло фільтр, просто відкидається. */
private fun candidateSpots(): List<HalloweenSpot> = buildList {
    // Привидики в різних позах: ліворуч унизу, праворуч у центрі, у нижній частині й у правій смузі.
    add(ghost(200f, 872f, 60f, 1))
    add(ghost(1460f, 855f, 46f, 0))
    add(ghost(1060f, 882f, 40f, 2))
    add(ghost(1884f, 742f, 30f, 1))
    // Місяці в бокових смугах.
    add(HalloweenSpot(HalloweenKind.Moon, 1884f, 300f, 30f))
    add(HalloweenSpot(HalloweenKind.Crescent, 34f, 330f, 24f))
    // Капелюх і свічки.
    add(HalloweenSpot(HalloweenKind.Hat, 1250f, 868f, 44f, angle = -8f))
    add(HalloweenSpot(HalloweenKind.Candles, 1884f, 408f, 34f, variant = 1))
    add(HalloweenSpot(HalloweenKind.Candles, 34f, 450f, 34f, variant = 1))
    // Кілька кажанів у верхній смузі й у проміжку над рядком плиток.
    add(bat(440f, 30f, 1.0f, 6f))
    add(bat(1330f, 30f, 1.0f, -6f))
    add(bat(1640f, 28f, 1.0f, -10f))
    add(bat(250f, 190f, 1.1f, -9f))
    add(bat(1450f, 190f, 0.85f, -7f))
    // Цукерки й цукрова кукурудза.
    add(candy(440f, 802f, 17f, -18f))
    add(candy(820f, 812f, 20f, 14f))
    add(candy(640f, 912f, 20f, -10f))
    add(candy(230f, 28f, 16f, 12f))
    add(corn(1360f, 812f, 17f, -14f))
    add(corn(1386f, 814f, 15f, 18f))
    add(corn(1120f, 790f, 16f, 8f))
    // Зірочки: верхня смуга, бокові смуги й вільна нижня ділянка.
    val stars = listOf(
        1884f to 238f, 1884f to 366f, 34f to 270f, 34f to 392f,
        250f to 30f, 380f to 18f, 700f to 26f, 980f to 24f, 1270f to 30f, 1400f to 20f, 1560f to 32f, 1700f to 18f,
        96f to 800f, 560f to 790f, 940f to 806f, 1130f to 806f, 1400f to 835f, 1530f to 905f, 420f to 922f,
        1080f to 932f, 700f to 840f, 1260f to 800f,
    )
    for ((i, p) in stars.withIndex()) add(star(p.first, p.second, 6f + (i % 4) * 1.5f))
    // Кілька гарбузиків уздовж нижнього краю, поза підказкою кнопок.
    val patch = listOf(
        360f to 36f, 480f to 40f, 610f to 34f,
        1290f to 36f, 1420f to 40f, 1560f to 34f,
    )
    for (p in patch) add(pumpkin(p.first, 1057f, p.second))
}

/**
 * Усі місця Гелловіну: якорі першого раунду та кандидати, що вільні від [DecorZones.keepOut]
 * (через [DecorZones.isFree]), не лягають на плитки й візерунок фону й не перетинають уже прийняті
 * фігури. Детермінована: той самий результат для тих самих зон.
 */
internal fun halloweenSpots(zones: DecorZones): List<HalloweenSpot> {
    val avoid = halloweenAvoid(zones)
    val result = ArrayList<HalloweenSpot>(fixedSpots(zones))
    for (spot in candidateSpots()) {
        if (!zones.isFree(Offset(spot.x, spot.y), spot.footprint)) continue
        if (avoid.any { spot.overlapsRect(it, 4f) }) continue
        if (result.any { spot.overlapsSpot(it, 4f) }) continue
        result += spot
    }
    return result
}

/** Кількість якорів першого раунду на початку [halloweenSpots]. */
internal const val HalloweenFixedCount = 8

/** Деталі фігури [spot] у пікселях канви ([s] — коефіцієнт макет → пікселі). */
internal fun HalloweenSpot.pieces(c: HalloweenColors, s: Float): List<Piece> = when (kind) {
    HalloweenKind.Cobweb -> cobwebPieces(c, size).placed(x, y, s, flipX = if (variant == 1) -1f else 1f)
    HalloweenKind.Spider -> spiderPieces(c, y).placed(x, y, s)
    HalloweenKind.Pumpkin -> pumpkinPieces(c, size).placed(x, y, s)
    HalloweenKind.Bat -> batPieces(c, size / 22f).placed(x, y, s, angle)
    HalloweenKind.Ghost -> ghostPieces(c, size, variant).placed(x, y, s, angle)
    HalloweenKind.Moon -> moonPieces(c, size).placed(x, y, s)
    HalloweenKind.Crescent -> crescentPieces(c, size).placed(x, y, s)
    HalloweenKind.Candy -> candyPieces(c, size).placed(x, y, s, angle)
    HalloweenKind.Corn -> cornPieces(c, size).placed(x, y, s, angle)
    HalloweenKind.Candles -> candlesPieces(c, size, variant).placed(x, y, s)
    HalloweenKind.Hat -> hatPieces(c, size).placed(x, y, s, angle)
    HalloweenKind.Star -> starPieces(c, size).placed(x, y, s)
}

// ---------------------------------------------------------------------------------------------
// Павутинка в куті плитки
// ---------------------------------------------------------------------------------------------

/** Кешовані шляхи прикраси плитки w×h (px плитки): обрізання, павутина, нитка, лапки й тіло павучка. */
internal class TileCobweb(
    val width: Float,
    val height: Float,
    val corner: Float,
    val clip: Path,
    val web: Path,
    val thread: Path,
    val legs: Path,
    val body: Path,
)

/**
 * Павутинка у верхньому правому куті плитки (значок зліва, підписи знизу) з крихітним павучком на
 * нитці. Радіус не більший за чверть ширини, щоб не зачепити значок.
 */
internal fun tileCobweb(width: Float, height: Float, corner: Float): TileCobweb {
    val r = minOf(62f, width * 0.26f, height * 0.4f)
    val clip = Path().apply {
        addRoundRect(RoundRect(Rect(0f, 0f, width, height), CornerRadius(corner)))
    }
    val web = Path().also { cobwebPath(it, r) }
    web.transform(Matrix().apply { translate(width, 0f); scale(-1f, 1f) })
    val sx = width - r * 0.42f
    val sy = r * 0.9f
    val thread = Path().apply {
        moveTo(sx, 0f)
        lineTo(sx, sy - 3f)
    }
    val legs = Path().apply {
        for (side in intArrayOf(-1, 1)) {
            for (i in 0 until 3) {
                val dy = sy - 2f + i * 2.4f
                moveTo(sx + side * 2.5f, dy)
                lineTo(sx + side * 7f, dy - 3f + i)
                lineTo(sx + side * 9.5f, dy + 3f)
            }
        }
    }
    val body = Path().apply {
        oval(sx, sy + 1.5f, 4.5f, 4.5f)
        oval(sx, sy - 3f, 3f, 3f)
    }
    return TileCobweb(width, height, corner, clip, web, thread, legs, body)
}

/**
 * Межі [pieces] (шляхи в пікселях канви) у px макета з запасом на товщину ліній і згладжування,
 * щоб растр фігури (LN-17.6) не обрізав краї; `null`, якщо всі шляхи порожні.
 */
internal fun piecesBounds(pieces: List<Piece>, s: Float): Rect? {
    var l = Float.POSITIVE_INFINITY
    var t = Float.POSITIVE_INFINITY
    var r = Float.NEGATIVE_INFINITY
    var b = Float.NEGATIVE_INFINITY
    for (p in pieces) {
        if (p.path.isEmpty) continue
        val box = p.path.getBounds()
        val pad = p.stroke * s / 2f
        l = minOf(l, box.left - pad)
        t = minOf(t, box.top - pad)
        r = maxOf(r, box.right + pad)
        b = maxOf(b, box.bottom + pad)
    }
    if (l > r) return null
    return Rect(l / s - RasterPad, t / s - RasterPad, r / s + RasterPad, b / s + RasterPad)
}

/** Запас растру фігури на згладжування, px макета. */
internal const val RasterPad = 2f
