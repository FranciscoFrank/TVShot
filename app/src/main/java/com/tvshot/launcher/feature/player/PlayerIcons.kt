package com.tvshot.launcher.feature.player

import androidx.compose.ui.graphics.vector.ImageVector
import com.tvshot.launcher.core.design.filledSvgIcon
import com.tvshot.launcher.core.design.svgIcon

/**
 * Значки плеєрів: шляхи SVG з макетів Video / Music / Photo (24×24, штрих 1,75).
 * Колір задається тінтом у `TvIcon`.
 */
internal object PlayerIcons {
    val Play: ImageVector by lazy { filledSvgIcon("Play", "M8 5.5v13l11-6.5z") }
    val Pause: ImageVector by lazy {
        filledSvgIcon(
            "Pause",
            "M7 5h2a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1z",
            "M15 5h2a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1h-2a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1z",
        )
    }
    val Previous: ImageVector by lazy { svgIcon("Previous", "M18 5l-9 7 9 7z", "M6 5v14") }
    val Next: ImageVector by lazy { svgIcon("Next", "M6 5l9 7-9 7z", "M18 5v14") }
    val Back10: ImageVector by lazy { svgIcon("Back10", "M12 5a7 7 0 1 1-6.6 4.6", "M5 4v5h5") }
    val Forward10: ImageVector by lazy { svgIcon("Forward10", "M12 5a7 7 0 1 0 6.6 4.6", "M19 4v5h-5") }
    val Volume: ImageVector by lazy {
        svgIcon("Volume", "M4 10v4h4l5 4V6L8 10z", "M16 9a4 4 0 0 1 0 6M18.5 6.5a8 8 0 0 1 0 11")
    }
    val Subtitles: ImageVector by lazy {
        svgIcon("Subtitles", "M6 5h12a3 3 0 0 1 3 3v8a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V8a3 3 0 0 1 3-3z", "M10 10.5a2 2 0 1 0 0 3M17 10.5a2 2 0 1 0 0 3")
    }
    val Speed: ImageVector by lazy { svgIcon("Speed", "M12 13l4-4", "M4 16a8 8 0 1 1 16 0") }
    val Shuffle: ImageVector by lazy {
        svgIcon("Shuffle", "M3 7h3c3 0 5 10 9 10h6M3 17h3c1.5 0 2.6-1.4 3.6-3M13 9.5C14 8 15 7 16.5 7H21M18 4l3 3-3 3M18 14l3 3-3 3")
    }
    val Repeat: ImageVector by lazy {
        svgIcon("Repeat", "M4 11V9a3 3 0 0 1 3-3h13M17 3l3 3-3 3M20 13v2a3 3 0 0 1-3 3H4M7 21l-3-3 3-3")
    }
    val Rotate: ImageVector by lazy { svgIcon("Rotate", "M20 11a8 8 0 1 0-2.3 5.7M20 4v7h-7") }
    val Music: ImageVector by lazy {
        svgIcon("Music", "M9 18V5l11-2v13", "M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0z", "M20 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0z")
    }

}
