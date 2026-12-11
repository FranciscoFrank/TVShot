package com.tvshot.launcher.feature.idle

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.LightNeutral
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.accentColors

/**
 * Кольори заставки. Екран завжди темний (`idleBg`), тож текст бере світлі токени палітри,
 * а не `text` (у світлій темі він темний). Похідні від акценту: `soft`, а підкладки як `soft` з альфою.
 */
@Immutable
internal class IdlePalette(
    val bg: Color,
    /** Годинник і основний текст. */
    val primary: Color,
    /** Дата, декор: `soft` акценту. */
    val accent: Color,
    /** Вторинний текст (погода, метадані). */
    val secondary: Color,
    /** Підкладка плашки «зараз грає». */
    val panel: Color,
    val separator: Color,
)

@Composable
internal fun rememberIdlePalette(): IdlePalette {
    val c = TvShotTheme.colors
    return remember(c) {
        val light = accentColors(ThemeMode.Light, c.accent)
        IdlePalette(
            bg = c.idleBg,
            primary = LightNeutral.bg,
            accent = c.soft,
            secondary = light.onStrongMuted,
            panel = c.soft.copy(alpha = 0.14f).compositeOver(c.idleBg),
            separator = light.strong,
        )
    }
}

/**
 * Корінь заставки: фон `idleBg`, фокус, будь-яка кнопка пульта (перше натискання, без повторів)
 * викликає [onDismiss].
 */
@Composable
internal fun IdleSurface(
    onDismiss: () -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    background: Color = TvShotTheme.colors.idleBg,
    content: @Composable BoxScope.() -> Unit,
) {
    val requester = remember { FocusRequester() }
    val dismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(Unit) {
        try {
            requester.requestFocus()
        } catch (_: IllegalStateException) {
            // вузол ще не прикріплено: фокус отримає перший натиск
        }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .focusRequester(requester)
            .focusable()
            .onKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown && e.nativeKeyEvent.repeatCount == 0) dismiss()
                true
            }
            .semantics { contentDescription = description },
        content = content,
    )
}

/** Статичний зсув проти вигорання: лише `graphicsLayer`, без перерахунку layout. */
internal fun Modifier.burnInShift(shift: ShiftOffset): Modifier = graphicsLayer {
    translationX = shift.dx.dp.toPx()
    translationY = shift.dy.dp.toPx()
}

/**
 * Статичний декор заставки (Idle.dc.html): кільця, пунктир, точкова сітка, хвиля, хрестики.
 * Кольори — `soft` з альфою, підібраною під відтінки макета. Малюється лише при зміні розміру
 * чи кольорів; заставка перемальовується раз на хвилину. Blur макета не відтворено (API 23).
 */
@Composable
internal fun IdleBackground(palette: IdlePalette, modifier: Modifier = Modifier) {
    val accent = palette.accent
    Spacer(
        modifier
            .fillMaxSize()
            .drawWithCache {
                val s = size.width / 1920f
                fun at(x: Float, y: Float) = Offset(x * s, y * s)
                val ring = accent.copy(alpha = 0.11f)
                val blob = accent.copy(alpha = 0.06f)
                val cross = accent.copy(alpha = 0.26f)
                val dotColor = accent.copy(alpha = 0.16f)
                val wave = Path().apply {
                    moveTo(150f * s, 960f * s)
                    relativeCubicTo(24f * s, -28f * s, 48f * s, -28f * s, 72f * s, 0f)
                    relativeCubicTo(24f * s, 28f * s, 48f * s, 28f * s, 72f * s, 0f)
                    relativeCubicTo(24f * s, -28f * s, 48f * s, -28f * s, 72f * s, 0f)
                    relativeCubicTo(24f * s, 28f * s, 48f * s, 28f * s, 72f * s, 0f)
                }
                val dots = ArrayList<Offset>(72).also { list ->
                    var y = 96f + 3f
                    while (y < 96f + 144f) {
                        var x = 120f + 3f
                        while (x < 120f + 288f) {
                            list.add(at(x, y))
                            x += 24f
                        }
                        y += 24f
                    }
                }
                onDrawBehind {
                    drawCircle(ring, 420f * s, at(1700f, 900f), style = Stroke(2f * s))
                    drawCircle(
                        ring, 320f * s, at(1700f, 900f),
                        style = Stroke(
                            2f * s, cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f * s, 14f * s)),
                        ),
                    )
                    drawCircle(blob, 220f * s, at(1700f, 900f))
                    drawPoints(dots, PointMode.Points, dotColor, 4.4f * s, StrokeCap.Round)
                    drawPath(wave, accent.copy(alpha = 0.36f), style = Stroke(3f * s, cap = StrokeCap.Round))
                    for ((cx, cy, half) in CROSSES) {
                        drawLine(cross, at(cx - half, cy), at(cx + half, cy), 2.5f * s, StrokeCap.Round)
                        drawLine(cross, at(cx, cy - half), at(cx, cy + half), 2.5f * s, StrokeCap.Round)
                    }
                }
            },
    )
}

private val CROSSES = listOf(Triple(1160f, 170f, 10f), Triple(769f, 860f, 9f))
