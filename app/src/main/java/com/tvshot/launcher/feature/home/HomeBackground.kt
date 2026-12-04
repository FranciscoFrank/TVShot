package com.tvshot.launcher.feature.home

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.tooling.preview.Preview
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvShotTheme

/**
 * Статичний декоративний візерунок головного екрана (CLAUDE.md §4 «Фон», LN-2.8).
 *
 * Малюється один раз у [drawWithCache]: усі фігури збираються в кеші, а `onDrawBehind`
 * лише викликає готові об'єкти. Анімацій і перерахунку на кожен кадр немає. Кеш перебудовується
 * лише при зміні розміру чи кольорів теми. Координати макета 1920×1080, масштаб до розміру канви.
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
 * а не шаром `graphicsLayer(alpha)`: повноекранний offscreen-шар дорогий для Mali-450.
 * Не відтворено `filter: blur(1.5px)` (на API 23 немає
 * blur, CLAUDE.md §7).
 *
 * @param enabled `false` — нічого не малювати (перемикач у налаштуваннях).
 */
@Composable
fun HomeBackground(enabled: Boolean, modifier: Modifier = Modifier) {
    if (!enabled) return
    val colors = TvShotTheme.colors
    val pattern = colors.pattern
    val soft = colors.soft
    Spacer(
        modifier
            .fillMaxSize()
            .drawWithCache {
                val s = backgroundScale(size.width)
                fun at(x: Float, y: Float): Offset = Offset(x * s, y * s)

                // Велике зовнішнє кільце (1830,60) r250.
                val outerCenter = at(1830f, 60f)
                val outerRadius = 250f * s
                val outerStroke = Stroke(width = 2f * s)

                // Пунктирне кільце (1830,60) r185: dash 3/12, круглі кінці.
                val dashedRadius = 185f * s
                val dashedStroke = Stroke(
                    width = 2f * s,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f * s, 12f * s)),
                )

                // Залите коло (90,1070) r230 і внутрішнє кільце r150.
                val blobCenter = at(90f, 1070f)
                val blobRadius = 230f * s
                val innerRadius = 150f * s
                val innerStroke = Stroke(width = 2f * s)

                // Точкова сітка: прямокутник 1580,790 264×132, комірка 22, центр точки (3,3).
                val dotPoints = dotGridPoints(
                    rectX = 1580f, rectY = 790f, rectWidth = 264f, rectHeight = 132f,
                    cell = 22f, dotOffset = 3f,
                ).map { at(it.x, it.y) }
                val dotStrokeWidth = 4.4f * s

                // Хвиляста лінія: M330 862, чотири плавні кубічні сегменти (s-команди SVG
                // розгорнуті в явні контрольні точки), stroke soft α 0,55, товщина 3.
                val wave = Path().apply {
                    moveTo(330f * s, 862f * s)
                    relativeCubicTo(22f * s, -26f * s, 44f * s, -26f * s, 66f * s, 0f)
                    relativeCubicTo(22f * s, 26f * s, 44f * s, 26f * s, 66f * s, 0f)
                    relativeCubicTo(22f * s, -26f * s, 44f * s, -26f * s, 66f * s, 0f)
                    relativeCubicTo(22f * s, 26f * s, 44f * s, 26f * s, 66f * s, 0f)
                }
                val waveStroke = Stroke(width = 3f * s, cap = StrokeCap.Round)
                val waveColor = soft.faded(0.55f)

                // Хрестики: центр (cx, cy) і півдовжина плеча; перший 22 px, решта 18 px.
                val crosses = Path().apply {
                    addCross(1001f, 820f, 11f, s)
                    addCross(1459f, 196f, 9f, s)
                    addCross(649f, 120f, 9f, s)
                    addCross(1329f, 905f, 9f, s)
                }
                val crossStroke = Stroke(width = 2.5f * s, cap = StrokeCap.Round)

                // Маленька крапка (1180,840) r9, soft α 0,5.
                val accentDotCenter = at(1180f, 840f)
                val accentDotRadius = 9f * s
                val accentDotColor = soft.faded(0.5f)

                // «Пілюля» 760,880 120×26 rx13, повернута на -8° навколо (820,893).
                val pillPivot = at(820f, 893f)
                val pillTopLeft = at(760f, 880f)
                val pillSize = Size(120f * s, 26f * s)
                val pillRadius = CornerRadius(13f * s)
                val pillStroke = Stroke(width = 2f * s)

                // Дуга (28,360) → (88,300), радіус 60, центр (88,360), за годинниковою стрілкою.
                val arc = Path().apply {
                    val arcStart = at(28f, 360f)
                    moveTo(arcStart.x, arcStart.y)
                    arcTo(
                        rect = Rect(
                            left = 28f * s, top = 300f * s,
                            right = 148f * s, bottom = 420f * s,
                        ),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false,
                    )
                }
                val arcStroke = Stroke(width = 2f * s, cap = StrokeCap.Round)

                val patternRing = pattern.ring.faded()
                val patternRingOuter = pattern.ringOuter.faded()
                val patternBlob = pattern.blob.faded()
                val patternDot = pattern.dot.faded()
                val patternCross = pattern.cross.faded()
                val patternPill = pattern.pill.faded()

                onDrawBehind {
                    drawCircle(
                        color = patternRingOuter,
                        radius = outerRadius,
                        center = outerCenter,
                        style = outerStroke,
                    )
                    drawCircle(
                        color = patternRing,
                        radius = dashedRadius,
                        center = outerCenter,
                        style = dashedStroke,
                    )
                    drawCircle(
                        color = patternBlob,
                        radius = blobRadius,
                        center = blobCenter,
                    )
                    drawCircle(
                        color = patternRing,
                        radius = innerRadius,
                        center = blobCenter,
                        style = innerStroke,
                    )
                    drawPoints(
                        points = dotPoints,
                        pointMode = PointMode.Points,
                        color = patternDot,
                        strokeWidth = dotStrokeWidth,
                        cap = StrokeCap.Round,
                    )
                    drawPath(path = wave, color = waveColor, style = waveStroke)
                    drawPath(path = crosses, color = patternCross, style = crossStroke)
                    drawCircle(
                        color = accentDotColor,
                        radius = accentDotRadius,
                        center = accentDotCenter,
                    )
                    rotate(degrees = -8f, pivot = pillPivot) {
                        drawRoundRect(
                            color = patternPill,
                            topLeft = pillTopLeft,
                            size = pillSize,
                            cornerRadius = pillRadius,
                            style = pillStroke,
                        )
                    }
                    drawPath(path = arc, color = patternRing, style = arcStroke)
                }
            },
    )
}

/** Додає хрестик «+» із центром (cx, cy) і півдовжиною плеча [half] (координати макета). */
private fun Path.addCross(cx: Float, cy: Float, half: Float, s: Float) {
    moveTo((cx - half) * s, cy * s)
    lineTo((cx + half) * s, cy * s)
    moveTo(cx * s, (cy - half) * s)
    lineTo(cx * s, (cy + half) * s)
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
