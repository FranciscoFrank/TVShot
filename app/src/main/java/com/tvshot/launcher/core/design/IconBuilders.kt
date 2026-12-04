package com.tvshot.launcher.core.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Штрих за замовчуванням для значків макета (Lucide-подібні, 24×24). */
private const val DefaultStroke = 1.75f

/** Контурний значок 24×24 із SVG-шляхів, штрих [strokeWidth] з круглими кінцями й стиками. Колір задає тінт. */
fun svgIcon(name: String, strokeWidth: Float, vararg d: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        for (data in d) {
            addPath(
                pathData = PathParser().parsePathString(data).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

/** Контурний значок зі штрихом 1,75 (як у макеті). */
fun svgIcon(name: String, vararg d: String): ImageVector = svgIcon(name, DefaultStroke, *d)

/** Залитий значок 24×24 з тонким круглим контуром (стик скруглює кути). */
fun filledSvgIcon(name: String, vararg d: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        for (data in d) {
            addPath(
                pathData = PathParser().parsePathString(data).toNodes(),
                fill = SolidColor(Color.Black),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = DefaultStroke,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

/** Контурний значок 24×24, збудований DSL-ом `PathBuilder` (для дуг і складних форм). */
fun pathIcon(name: String, strokeWidth: Float = DefaultStroke, block: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }.build()
