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
import androidx.compose.ui.graphics.vector.PathParser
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

    // Значки макета (Lucide-подібні, штрих 1.75): шляхи взято з docs/design/Main.dc.html.
    val Ethernet: ImageVector by lazy {
        svg("Ethernet", "M6 9h12a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2z", "M8 20v-3M12 20v-3M16 20v-3M9 9V5h6v4")
    }
    val WiFi: ImageVector by lazy {
        svg("WiFi", "M2 9a15 15 0 0 1 20 0M5 12.5a10 10 0 0 1 14 0M8.5 16a5 5 0 0 1 7 0", "M12 19.5h.01")
    }
    val WiFiOff: ImageVector by lazy {
        svg("WiFiOff", "M2 9a15 15 0 0 1 20 0M5 12.5a10 10 0 0 1 14 0M8.5 16a5 5 0 0 1 7 0", "M3 3l18 18")
    }
    val Usb: ImageVector by lazy {
        svg("Usb", "M9 3h6v6H9z", "M7 9h10v8a4 4 0 0 1-4 4h-2a4 4 0 0 1-4-4z")
    }
    val Gear: ImageVector by lazy {
        svg(
            "Gear",
            "M15 12a3 3 0 1 1-6 0 3 3 0 0 1 6 0z",
            "M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z",
        )
    }
    val Cast: ImageVector by lazy {
        svg("Cast", "M3 8V6a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-6", "M3 12a8 8 0 0 1 8 8M3 16a4 4 0 0 1 4 4", "M3.5 20h.01")
    }
    val Media: ImageVector by lazy {
        svg("Media", "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z", "M10 10.5v5l4.2-2.5z")
    }
    val Plus: ImageVector by lazy {
        svg("Plus", "M12 5v14M5 12h14")
    }
    val Pin: ImageVector by lazy { svg("Pin", "M12 17v5M9 3h6l-1 6 4 3v2H6v-2l4-3z") }
    val Move: ImageVector by lazy { svg("Move", "M5 12h14M9 8l-4 4 4 4M15 8l4 4-4 4") }
    val EyeOff: ImageVector by lazy {
        svg(
            "EyeOff",
            "M3 3l18 18M10.6 10.6a2 2 0 0 0 2.8 2.8M9.9 5.2A9.6 9.6 0 0 1 12 5c5 0 9 4.5 10 7a13 13 0 0 1-3.3 4.3M6.3 6.3C4 7.8 2.6 10 2 12c1 2.5 5 7 10 7 1.5 0 2.9-.4 4.1-1",
        )
    }
    val Info: ImageVector by lazy { svg("Info", "M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0z", "M12 11v5M12 8h.01") }
    val Trash: ImageVector by lazy { svg("Trash", "M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3") }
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

/** Значок із SVG-шляхів 24×24 (лише контур, штрих 1,75 як у макеті). */
private fun svg(name: String, vararg d: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        for (data in d) {
            addPath(
                pathData = PathParser().parsePathString(data).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()
