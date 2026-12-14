package com.tvshot.launcher.feature.home

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.tooling.preview.Preview
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.season.DecorLayers
import com.tvshot.launcher.core.design.season.DecorZones
import com.tvshot.launcher.core.design.season.SeasonDecors
import com.tvshot.launcher.core.system.Season
import kotlin.math.roundToInt

/**
 * Статичний декоративний візерунок головного екрана (CLAUDE.md §4 «Фон», LN-2.8).
 *
 * Кожна фігура растеризується **один раз** у власний маленький бітмап за своїми межами
 * ([layerBounds]), а кадр лише малює ці текстури. Векторні фігури (великі кола, пунктир, шляхи)
 * HWUI на Mali-450 перемальовував на кожному кадрі руху фокуса: +11 мс видачі команд GPU і ~80%
 * повільних кадрів. Один повноекранний бітмап коштував би 4 МБ (бітмап + текстура) і змішування
 * всіх 2 млн пікселів; шари займають ~250 тис. пікселів. Кеш перебудовується лише при зміні
 * розміру чи кольорів теми. Координати макета 1920×1080, масштаб до розміру канви.
 *
 * Відповідність SVG → токени (`PatternColors`, `soft`):
 * - точкова сітка → `pattern.dot`;
 * - зовнішнє кільце → `pattern.ringOuter`;
 * - пунктирне кільце, внутрішнє кільце, дуга → `pattern.ring`;
 * - залите коло → `pattern.blob`;
 * - хрестики → `pattern.cross`;
 * - «пілюля» → `pattern.pill`;
 * - хвиляста лінія → `soft` з альфою 0,55;
 * - маленька крапка → `soft` з альфою 0,5.
 *
 * Загальна прозорість SVG 0,55 застосовується множенням альфи кожного кольору ([PATTERN_ALPHA]),
 * а не шаром `graphicsLayer(alpha)`. Не відтворено `filter: blur(1.5px)` (на API 23 немає blur,
 * CLAUDE.md §7).
 *
 * @param enabled `false` — нічого не малювати (перемикач у налаштуваннях).
 * @param season сезонні прикраси поверх візерунка (LN-29), лише в порожніх зонах `DecorZones`;
 *   `Season.None` — без них. Малюються тим самим кешем і так само один раз.
 */
@Composable
fun HomeBackground(enabled: Boolean, modifier: Modifier = Modifier, season: Season = Season.None) {
    if (!enabled) return
    val colors = TvShotTheme.colors
    val pattern = colors.pattern
    val soft = colors.soft
    Spacer(
        modifier
            .fillMaxSize()
            .drawWithCache {
                val s = backgroundScale(size.width)
                val layers = ArrayList<PatternLayer>(12)
                val vectors = ArrayList<DrawScope.() -> Unit>(4)
                fun layer(left: Float, top: Float, right: Float, bottom: Float, block: DrawScope.() -> Unit) {
                    rasterize(left, top, right, bottom, s, block)?.let(layers::add)
                }
                fun at(x: Float, y: Float): Offset = Offset(x * s, y * s)

                val ring = pattern.ring.faded()

                // Велике зовнішнє кільце (1830,60) r250 і пунктирне r185 (dash 3/12, круглі кінці).
                layer(1830f - 252f, 60f - 252f, 1830f + 252f, 60f + 252f) {
                    drawCircle(pattern.ringOuter.faded(), 250f * s, at(1830f, 60f), style = Stroke(2f * s))
                    drawCircle(
                        color = ring,
                        radius = 185f * s,
                        center = at(1830f, 60f),
                        style = Stroke(
                            width = 2f * s,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f * s, 12f * s)),
                        ),
                    )
                }

                // Залите коло (90,1070) r230 і внутрішнє кільце r150.
                layer(90f - 232f, 1070f - 232f, 90f + 232f, 1070f + 232f) {
                    drawCircle(pattern.blob.faded(), 230f * s, at(90f, 1070f))
                    drawCircle(ring, 150f * s, at(90f, 1070f), style = Stroke(2f * s))
                }

                // Точкова сітка: прямокутник 1580,790 264×132, комірка 22, центр точки (3,3).
                layer(1576f, 786f, 1848f, 926f) {
                    drawPoints(
                        points = dotGridPoints(
                            rectX = 1580f, rectY = 790f, rectWidth = 264f, rectHeight = 132f,
                            cell = 22f, dotOffset = 3f,
                        ).map { at(it.x, it.y) },
                        pointMode = PointMode.Points,
                        color = pattern.dot.faded(),
                        strokeWidth = 4.4f * s,
                        cap = StrokeCap.Round,
                    )
                }

                // Хвиляста лінія: M330 862, чотири плавні кубічні сегменти (s-команди SVG
                // розгорнуті в явні контрольні точки), stroke soft α 0,55, товщина 3.
                layer(326f, 838f, 598f, 886f) {
                    val wave = Path().apply {
                        moveTo(330f * s, 862f * s)
                        relativeCubicTo(22f * s, -26f * s, 44f * s, -26f * s, 66f * s, 0f)
                        relativeCubicTo(22f * s, 26f * s, 44f * s, 26f * s, 66f * s, 0f)
                        relativeCubicTo(22f * s, -26f * s, 44f * s, -26f * s, 66f * s, 0f)
                        relativeCubicTo(22f * s, 26f * s, 44f * s, 26f * s, 66f * s, 0f)
                    }
                    drawPath(wave, soft.faded(0.55f), style = Stroke(3f * s, cap = StrokeCap.Round))
                }

                // Хрестики: центр (cx, cy) і півдовжина плеча; перший 22 px, решта 18 px.
                val cross = pattern.cross.faded()
                for ((cx, cy, half) in CROSSES) {
                    layer(cx - half - 2f, cy - half - 2f, cx + half + 2f, cy + half + 2f) {
                        drawCross(cx, cy, half, s, cross)
                    }
                }

                // Маленька крапка (1180,840) r9, soft α 0,5.
                layer(1169f, 829f, 1191f, 851f) {
                    drawCircle(soft.faded(0.5f), 9f * s, at(1180f, 840f))
                }

                // «Пілюля» 760,880 120×26 rx13, повернута на -8° навколо (820,893).
                layer(754f, 868f, 886f, 918f) {
                    rotate(degrees = -8f, pivot = at(820f, 893f)) {
                        drawRoundRect(
                            color = pattern.pill.faded(),
                            topLeft = at(760f, 880f),
                            size = Size(120f * s, 26f * s),
                            cornerRadius = CornerRadius(13f * s),
                            style = Stroke(2f * s),
                        )
                    }
                }

                // Дуга (28,360) → (88,300), радіус 60, центр (88,360), за годинниковою стрілкою.
                layer(24f, 296f, 92f, 364f) {
                    drawArc(
                        color = ring,
                        startAngle = 180f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = at(28f, 300f),
                        size = Size(120f * s, 120f * s),
                        style = Stroke(2f * s, cap = StrokeCap.Round),
                    )
                }

                SeasonDecors.of(season)?.paintBackground(
                    layers = object : DecorLayers {
                        override val scale = s
                        override fun layer(
                            left: Float, top: Float, right: Float, bottom: Float, block: DrawScope.() -> Unit,
                        ) = layer(left, top, right, bottom, block)

                        override fun vector(block: DrawScope.() -> Unit) {
                            vectors += block
                        }
                    },
                    zones = DecorZones(),
                    colors = colors.season,
                )

                onDrawBehind {
                    for (l in layers) drawImage(l.bitmap, l.topLeft)
                    for (v in vectors) v()
                }
            },
    )
}

/** Растеризована фігура: бітмап і його місце на канві. */
private class PatternLayer(val bitmap: ImageBitmap, val topLeft: Offset)

/**
 * Малює [block] (у координатах канви) у бітмап за межами прямокутника макета
 * [left]..[right] × [top]..[bottom]. `null`, якщо прямокутник поза канвою.
 */
private fun CacheDrawScope.rasterize(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    scale: Float,
    block: DrawScope.() -> Unit,
): PatternLayer? {
    val r = layerBounds(
        left, top, right, bottom, scale,
        canvasWidth = size.width.roundToInt(),
        canvasHeight = size.height.roundToInt(),
    ) ?: return null
    val bitmap = ImageBitmap(r.width, r.height)
    CanvasDrawScope().draw(this, layoutDirection, Canvas(bitmap), Size(r.width.toFloat(), r.height.toFloat())) {
        translate(-r.x.toFloat(), -r.y.toFloat(), block)
    }
    return PatternLayer(bitmap, Offset(r.x.toFloat(), r.y.toFloat()))
}

/** Хрестики «+»: центр і півдовжина плеча в координатах макета. */
private val CROSSES = listOf(
    Triple(1001f, 820f, 11f),
    Triple(1459f, 196f, 9f),
    Triple(649f, 120f, 9f),
    Triple(1329f, 905f, 9f),
)

/** Хрестик «+» із центром (cx, cy) і півдовжиною плеча [half] (координати макета). */
private fun DrawScope.drawCross(cx: Float, cy: Float, half: Float, s: Float, color: Color) {
    val width = 2.5f * s
    drawLine(color, Offset((cx - half) * s, cy * s), Offset((cx + half) * s, cy * s), width, StrokeCap.Round)
    drawLine(color, Offset(cx * s, (cy - half) * s), Offset(cx * s, (cy + half) * s), width, StrokeCap.Round)
}

@Preview(name = "HomeBackground light", widthDp = 1920, heightDp = 1080)
@Composable
private fun HomeBackgroundLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) {
        HomeBackground(enabled = true, modifier = Modifier)
    }
}

@Preview(name = "HomeBackground dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun HomeBackgroundDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) {
        HomeBackground(enabled = true, modifier = Modifier)
    }
}

/** Загальна прозорість візерунка з макета (`opacity:.55` на корені SVG). */
internal const val PATTERN_ALPHA = 0.55f

/** Колір з альфою елемента [own], помноженою на загальну прозорість візерунка. */
private fun Color.faded(own: Float = 1f): Color = copy(alpha = alpha * own * PATTERN_ALPHA)
