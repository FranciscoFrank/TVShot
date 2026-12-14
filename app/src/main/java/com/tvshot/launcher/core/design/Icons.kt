package com.tvshot.launcher.core.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
    private fun icon(name: String, block: PathBuilder.() -> Unit) = pathIcon(name, 2.2f, block)

    val Back: ImageVector by lazy {
        icon("Back") { moveTo(20f, 12f); lineTo(4f, 12f); moveTo(10f, 6f); lineTo(4f, 12f); lineTo(10f, 18f) }
    }
    val Chevron: ImageVector by lazy {
        icon("Chevron") { moveTo(9f, 5f); lineTo(16f, 12f); lineTo(9f, 19f) }
    }
    val ChevronDown: ImageVector by lazy { svgIcon("ChevronDown", 2.2f, "M5 9l7 7 7-7") }
    val Check: ImageVector by lazy { svgIcon("Check", 2.2f, "M5 12.5l4.5 4.5L19 7.5") }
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
        svgIcon("Ethernet", "M6 9h12a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2z", "M8 20v-3M12 20v-3M16 20v-3M9 9V5h6v4")
    }
    val WiFi: ImageVector by lazy {
        svgIcon("WiFi", "M2 9a15 15 0 0 1 20 0M5 12.5a10 10 0 0 1 14 0M8.5 16a5 5 0 0 1 7 0", "M12 19.5h.01")
    }
    val WiFiOff: ImageVector by lazy {
        svgIcon("WiFiOff", "M2 9a15 15 0 0 1 20 0M5 12.5a10 10 0 0 1 14 0M8.5 16a5 5 0 0 1 7 0", "M3 3l18 18")
    }
    // Wi-Fi з рівнем сигналу 0..3: на нижчих рівнях лишається менше дуг (повний набір = [WiFi]).
    private val WiFiLevel0: ImageVector by lazy { svgIcon("WiFiLevel0", "M12 19.5h.01") }
    private val WiFiLevel1: ImageVector by lazy { svgIcon("WiFiLevel1", "M8.5 16a5 5 0 0 1 7 0", "M12 19.5h.01") }
    private val WiFiLevel2: ImageVector by lazy { svgIcon("WiFiLevel2", "M5 12.5a10 10 0 0 1 14 0M8.5 16a5 5 0 0 1 7 0", "M12 19.5h.01") }

    /** Значок Wi-Fi для рівня сигналу 0..3 (`null` або 3 = повний). */
    fun wifiAtLevel(level: Int?): ImageVector = when (level) {
        0 -> WiFiLevel0
        1 -> WiFiLevel1
        2 -> WiFiLevel2
        else -> WiFi
    }

    val Usb: ImageVector by lazy {
        svgIcon("Usb", "M9 3h6v6H9z", "M7 9h10v8a4 4 0 0 1-4 4h-2a4 4 0 0 1-4-4z")
    }
    val Gear: ImageVector by lazy {
        svgIcon(
            "Gear",
            "M15 12a3 3 0 1 1-6 0 3 3 0 0 1 6 0z",
            "M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z",
        )
    }
    val Radio: ImageVector by lazy {
        svgIcon("Radio", "M4 9h16a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2z", "M6 9l11-5", "M16 14.5a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0z", "M5.5 13h.01M5.5 16h.01")
    }
    val Cast: ImageVector by lazy {
        svgIcon("Cast", "M3 8V6a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-6", "M3 12a8 8 0 0 1 8 8M3 16a4 4 0 0 1 4 4", "M3.5 20h.01")
    }
    val Media: ImageVector by lazy {
        svgIcon("Media", "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z", "M10 10.5v5l4.2-2.5z")
    }
    val Plus: ImageVector by lazy {
        svgIcon("Plus", "M12 5v14M5 12h14")
    }
    val Pin: ImageVector by lazy { svgIcon("Pin", "M12 17v5M9 3h6l-1 6 4 3v2H6v-2l4-3z") }
    val Move: ImageVector by lazy { svgIcon("Move", "M5 12h14M9 8l-4 4 4 4M15 8l4 4-4 4") }
    val EyeOff: ImageVector by lazy {
        svgIcon(
            "EyeOff",
            "M3 3l18 18M10.6 10.6a2 2 0 0 0 2.8 2.8M9.9 5.2A9.6 9.6 0 0 1 12 5c5 0 9 4.5 10 7a13 13 0 0 1-3.3 4.3M6.3 6.3C4 7.8 2.6 10 2 12c1 2.5 5 7 10 7 1.5 0 2.9-.4 4.1-1",
        )
    }
    val Info: ImageVector by lazy { svgIcon("Info", "M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0z", "M12 11v5M12 8h.01") }
    val Home: ImageVector by lazy { svgIcon("Home", "M4 11l8-7 8 7v9H4z", "M10 20v-6h4v6") }
    val Lock: ImageVector by lazy {
        svgIcon("Lock", "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2z", "M8 11V7a4 4 0 0 1 8 0v4")
    }
    /** Ноутбук (rect 4,5 16x11 r1.5 і підставка). */
    val Laptop: ImageVector by lazy {
        svgIcon("Laptop", "M5.5 5h13A1.5 1.5 0 0 1 20 6.5v8a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 14.5v-8A1.5 1.5 0 0 1 5.5 5z", "M2 19h20")
    }
    /** Хмара з тоншим штрихом (1,6) для підписів температури. */
    val Cloud: ImageVector by lazy {
        svgIcon("Cloud", 1.6f, "M7 18h10a4 4 0 0 0 .5-7.97A6 6 0 0 0 6.1 11.1 3.5 3.5 0 0 0 7 18z")
    }
    val ArrowUpRight: ImageVector by lazy { svgIcon("ArrowUpRight", "M7 17L17 7M9 7h8v8") }
    /** Посилання (Wi-Fi Direct у заголовку Miracast). */
    val Link: ImageVector by lazy {
        svgIcon("Link", "M10 14a4 4 0 0 0 5.66 0l3-3a4 4 0 0 0-5.66-5.66l-1 1", "M14 10a4 4 0 0 0-5.66 0l-3 3a4 4 0 0 0 5.66 5.66l1-1")
    }
    /** Телефон (картки Android і iPhone в Miracast). */
    val Phone: ImageVector by lazy {
        svgIcon("Phone", "M9.5 2.5h5A2.5 2.5 0 0 1 17 5v14a2.5 2.5 0 0 1-2.5 2.5h-5A2.5 2.5 0 0 1 7 19V5a2.5 2.5 0 0 1 2.5-2.5z", "M11 18.5h2")
    }
    /** Олівець («Перейменувати»). */
    val Pencil: ImageVector by lazy { svgIcon("Pencil", "M4 20h4L19 9l-4-4L4 16z", "M13 7l4 4") }
    val Trash: ImageVector by lazy { svgIcon("Trash", "M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3") }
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

