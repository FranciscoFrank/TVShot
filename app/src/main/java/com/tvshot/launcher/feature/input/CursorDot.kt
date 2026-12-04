package com.tvshot.launcher.feature.input

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.AnimationMode
import com.tvshot.launcher.core.design.LocalAnimationMode
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/** Вигляд курсора-цятки (макет CursorSpec). */
enum class CursorKind {
    /** Цятка 22 dp з обідком. */
    Normal,

    /** Над кнопкою: кільце 48 dp навколо точки наведення. */
    OverButton,

    /** Над полем вводу: вертикальна риска. */
    OverText,

    /** Очікування: дуга, що обертається навколо цятки. */
    Waiting,
}

/** Розміри курсора в dp макета (CursorSpec) і чиста геометрія позиціонування. */
internal object CursorGeometry {
    /** Квадрат, у центрі якого точка наведення; вміщує найбільший стан. */
    const val BOX = 56f
    const val DOT = 22f
    const val DOT_BORDER = 3f
    const val RING_DIAMETER = 48f
    const val RING_STROKE = 3f
    const val RING_CORE = 10f
    const val BAR_WIDTH = 6f
    const val BAR_HEIGHT = 32f
    const val BAR_BORDER = 2f
    const val ARC_DIAMETER = 48f
    const val ARC_STROKE = 4f
    const val SHADOW_DY = 3f

    /** Лівий (верхній) край квадрата для центра в [position], якщо сторона [boxPx]. */
    fun topLeft(position: Float, boxPx: Float): Float = position - boxPx / 2f
}

/**
 * Курсор-цятка, домальована лаунчером поверх системної стрілки (API 23 без `PointerIcon`,
 * CLAUDE.md §5). Точка наведення в центрі; [position] у px вікна. Позицію читає лише
 * `graphicsLayer`, тож рух не викликає ні рекомпозиції, ні перекладки; кадр не створює
 * об'єктів. Розмістити в кореневому `Box(Modifier.fillMaxSize())` над усім UI.
 */
@Composable
fun CursorDot(kind: CursorKind, position: () -> Offset, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val mode = LocalAnimationMode.current
    val appear = remember { Animatable(1f) }
    LaunchedEffect(kind, mode) {
        if (mode == AnimationMode.Off) {
            appear.snapTo(1f)
        } else {
            appear.snapTo(0f)
            appear.animateTo(1f, tween(150, easing = FastOutSlowInEasing))
        }
    }
    Box(
        modifier = modifier
            .size(CursorGeometry.BOX.dp)
            .clearAndSetSemantics { }
            .graphicsLayer {
                val p = position()
                translationX = CursorGeometry.topLeft(p.x, size.width)
                translationY = CursorGeometry.topLeft(p.y, size.height)
                val s = 0.8f + 0.2f * appear.value
                scaleX = s
                scaleY = s
            }
            .drawWithCache {
                val ringStroke = Stroke(CursorGeometry.RING_STROKE.dp.toPx())
                val baseStroke = Stroke(CursorGeometry.ARC_STROKE.dp.toPx())
                val dotR = CursorGeometry.DOT.dp.toPx() / 2f
                val dotBorder = CursorGeometry.DOT_BORDER.dp.toPx()
                val ringR = CursorGeometry.RING_DIAMETER.dp.toPx() / 2f
                val coreR = CursorGeometry.RING_CORE.dp.toPx() / 2f
                val barBorder = CursorGeometry.BAR_BORDER.dp.toPx()
                val barW = CursorGeometry.BAR_WIDTH.dp.toPx()
                val barH = CursorGeometry.BAR_HEIGHT.dp.toPx()
                val shadowDy = CursorGeometry.SHADOW_DY.dp.toPx()
                val strong = c.strong
                val edge = c.onStrong
                val soft = c.soft
                val shadow = c.scrim
                onDrawBehind {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    when (kind) {
                        CursorKind.Normal -> {
                            drawCircle(shadow, dotR, center + Offset(0f, shadowDy))
                            drawDot(center, dotR, dotBorder, strong, edge)
                        }
                        CursorKind.Waiting -> {
                            drawCircle(soft, ringR, center, style = baseStroke)
                            drawDot(center, dotR, dotBorder, strong, edge)
                        }
                        CursorKind.OverButton -> {
                            drawCircle(shadow, ringR, center + Offset(0f, shadowDy))
                            drawCircle(edge.copy(alpha = 0.18f), ringR, center)
                            drawCircle(strong, ringR - ringStroke.width / 2f, center, style = ringStroke)
                            drawCircle(strong, coreR, center)
                        }
                        CursorKind.OverText -> {
                            val outerW = barW + 2 * barBorder
                            val outerH = barH + 2 * barBorder
                            drawRoundRect(
                                edge,
                                Offset(center.x - outerW / 2f, center.y - outerH / 2f),
                                Size(outerW, outerH),
                                CornerRadius(outerW / 2f),
                            )
                            drawRoundRect(
                                strong,
                                Offset(center.x - barW / 2f, center.y - barH / 2f),
                                Size(barW, barH),
                                CornerRadius(barW / 2f),
                            )
                        }
                    }
                }
            },
    ) {
        if (kind == CursorKind.Waiting) WaitingArc()
    }
}

private fun DrawScope.drawDot(
    center: Offset,
    radius: Float,
    border: Float,
    fill: Color,
    edge: Color,
) {
    drawCircle(edge, radius, center)
    drawCircle(fill, radius - border, center)
}

/** Чверть-дуга, що обертається; окремий шар, обертання лише через `graphicsLayer`. */
@Composable
private fun WaitingArc() {
    val strong = TvShotTheme.colors.strong
    val animate = LocalAnimationMode.current != AnimationMode.Off
    val rotation = if (animate) {
        rememberInfiniteTransition(label = "cursor-wait").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
            label = "cursor-wait-angle",
        )
    } else {
        null
    }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { rotationZ = rotation?.value ?: 0f }
            .drawWithCache {
                val stroke = Stroke(CursorGeometry.ARC_STROKE.dp.toPx(), cap = StrokeCap.Round)
                val d = CursorGeometry.ARC_DIAMETER.dp.toPx()
                val topLeft = Offset((size.width - d) / 2f, (size.height - d) / 2f)
                val arcSize = Size(d, d)
                onDrawBehind {
                    drawArc(strong, -90f, 90f, false, topLeft, arcSize, style = stroke)
                }
            },
    )
}

@Composable
private fun CursorSpecPreview(mode: ThemeMode) {
    TvShotTheme(mode = mode) {
        val c = TvShotTheme.colors
        Box(Modifier.fillMaxSize().background(c.bg)) {
            val kinds = CursorKind.entries
            kinds.forEachIndexed { i, k ->
                val x = 300f + i * 300f
                CursorDot(k, { Offset(x, 300f) })
                TvText(k.name, Modifier.offset((x - 40f).dp, 380.dp), color = c.textMuted)
            }
        }
    }
}

@Preview(name = "Cursor light", widthDp = 1920, heightDp = 1080)
@Composable
private fun CursorLightPreview() = CursorSpecPreview(ThemeMode.Light)

@Preview(name = "Cursor dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun CursorDarkPreview() = CursorSpecPreview(ThemeMode.Dark)
