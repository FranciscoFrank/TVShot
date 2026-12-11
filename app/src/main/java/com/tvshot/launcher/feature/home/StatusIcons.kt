package com.tvshot.launcher.feature.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Значки рядка стану з макета Main (`<footer>`): 24×24, stroke 1,75, круглі кінці й стики. */
internal object StatusIcons {

    private fun icon(name: String, block: PathBuilder.() -> Unit) =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block,
            )
        }.build()

    /** Аналог `<rect rx>` з SVG. */
    private fun PathBuilder.roundRect(x: Float, y: Float, w: Float, h: Float, r: Float) {
        moveTo(x + r, y)
        lineTo(x + w - r, y)
        arcTo(r, r, 0f, false, true, x + w, y + r)
        lineTo(x + w, y + h - r)
        arcTo(r, r, 0f, false, true, x + w - r, y + h)
        lineTo(x + r, y + h)
        arcTo(r, r, 0f, false, true, x, y + h - r)
        lineTo(x, y + r)
        arcTo(r, r, 0f, false, true, x + r, y)
        close()
    }

    private fun PathBuilder.line(x1: Float, y1: Float, x2: Float, y2: Float) {
        moveTo(x1, y1)
        lineTo(x2, y2)
    }

    val Cpu: ImageVector by lazy {
        icon("StatusCpu") {
            roundRect(6f, 6f, 12f, 12f, 1.5f)
            moveTo(9.5f, 9.5f); lineTo(14.5f, 9.5f); lineTo(14.5f, 14.5f); lineTo(9.5f, 14.5f); close()
            for (p in listOf(9f, 15f)) {
                line(p, 3f, p, 6f)
                line(p, 18f, p, 21f)
                line(3f, p, 6f, p)
                line(18f, p, 21f, p)
            }
        }
    }

    val Memory: ImageVector by lazy {
        icon("StatusMemory") {
            roundRect(3f, 7f, 18f, 10f, 1.5f)
            for (x in listOf(7f, 11f, 15f)) {
                line(x, 17f, x, 20f)
                line(x, 10f, x, 14f)
            }
        }
    }

    val Storage: ImageVector by lazy {
        icon("StatusStorage") {
            // ellipse cx=12 cy=6 rx=8 ry=3
            moveTo(4f, 6f)
            arcTo(8f, 3f, 0f, true, false, 20f, 6f)
            arcTo(8f, 3f, 0f, true, false, 4f, 6f)
            close()
            moveTo(4f, 6f)
            verticalLineToRelative(12f)
            curveToRelative(0f, 1.7f, 3.6f, 3f, 8f, 3f)
            reflectiveCurveToRelative(8f, -1.3f, 8f, -3f)
            verticalLineTo(6f)
            moveTo(4f, 12f)
            curveToRelative(0f, 1.7f, 3.6f, 3f, 8f, 3f)
            reflectiveCurveToRelative(8f, -1.3f, 8f, -3f)
        }
    }

    val Thermometer: ImageVector by lazy {
        icon("StatusThermometer") {
            moveTo(10f, 14f)
            verticalLineTo(5f)
            arcToRelative(2f, 2f, 0f, false, true, 4f, 0f)
            verticalLineToRelative(9f)
            arcToRelative(4f, 4f, 0f, true, true, -4f, 0f)
            close()
        }
    }
}
