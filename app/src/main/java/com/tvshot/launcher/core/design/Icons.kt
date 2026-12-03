package com.tvshot.launcher.core.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Прості контурні значки 24×24 (без material-icons). Колір задається тінтом при показі. */
object TvIcons {
    private fun icon(name: String, block: PathBuilder.() -> Unit) =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block,
            )
        }.build()

    val Back: ImageVector by lazy {
        icon("Back") { moveTo(20f, 12f); lineTo(4f, 12f); moveTo(10f, 6f); lineTo(4f, 12f); lineTo(10f, 18f) }
    }
    val Chevron: ImageVector by lazy {
        icon("Chevron") { moveTo(9f, 5f); lineTo(16f, 12f); lineTo(9f, 19f) }
    }
    val Check: ImageVector by lazy {
        icon("Check") { moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f) }
    }
    val Grid: ImageVector by lazy {
        icon("Grid") {
            for (x in listOf(4f, 14f)) for (y in listOf(4f, 14f)) {
                moveTo(x, y); lineTo(x + 6f, y); lineTo(x + 6f, y + 6f); lineTo(x, y + 6f); close()
            }
        }
    }
    val Play: ImageVector by lazy {
        icon("Play") { moveTo(7f, 5f); lineTo(19f, 12f); lineTo(7f, 19f); close() }
    }
    val Dots: ImageVector by lazy {
        icon("Dots") { moveTo(6f, 12f); lineTo(6.01f, 12f); moveTo(12f, 12f); lineTo(12.01f, 12f); moveTo(18f, 12f); lineTo(18.01f, 12f) }
    }
}

/** Показує [icon], пофарбований у [color]. Без `contentDescription`: підпис дає батьківський компонент. */
@Composable
fun TvIcon(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
) {
    Image(
        imageVector = icon,
        contentDescription = null,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(color),
    )
}
