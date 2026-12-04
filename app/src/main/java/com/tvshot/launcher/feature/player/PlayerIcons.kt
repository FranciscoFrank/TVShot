package com.tvshot.launcher.feature.player

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Значки плеєрів: шляхи SVG з макетів Video / Music / Photo (24×24, штрих 1,75).
 * Колір задається тінтом у `TvIcon`. Кандидати на перенесення в `core/design/Icons.kt`.
 */
internal object PlayerIcons {
    val Play: ImageVector by lazy { fill("Play", "M8 5.5v13l11-6.5z") }
    val Pause: ImageVector by lazy {
        fill(
            "Pause",
            "M7 5h2a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1z",
            "M15 5h2a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1h-2a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1z",
        )
    }
    val Previous: ImageVector by lazy { stroke("Previous", "M18 5l-9 7 9 7z", "M6 5v14") }
    val Next: ImageVector by lazy { stroke("Next", "M6 5l9 7-9 7z", "M18 5v14") }
    val Back10: ImageVector by lazy { stroke("Back10", "M12 5a7 7 0 1 1-6.6 4.6", "M5 4v5h5") }
    val Forward10: ImageVector by lazy { stroke("Forward10", "M12 5a7 7 0 1 0 6.6 4.6", "M19 4v5h-5") }
    val Volume: ImageVector by lazy {
        stroke("Volume", "M4 10v4h4l5 4V6L8 10z", "M16 9a4 4 0 0 1 0 6M18.5 6.5a8 8 0 0 1 0 11")
    }
    val Subtitles: ImageVector by lazy {
        stroke("Subtitles", "M6 5h12a3 3 0 0 1 3 3v8a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V8a3 3 0 0 1 3-3z", "M10 10.5a2 2 0 1 0 0 3M17 10.5a2 2 0 1 0 0 3")
    }
    val Speed: ImageVector by lazy { stroke("Speed", "M12 13l4-4", "M4 16a8 8 0 1 1 16 0") }
    val Shuffle: ImageVector by lazy {
        stroke("Shuffle", "M3 7h3c3 0 5 10 9 10h6M3 17h3c1.5 0 2.6-1.4 3.6-3M13 9.5C14 8 15 7 16.5 7H21M18 4l3 3-3 3M18 14l3 3-3 3")
    }
    val Repeat: ImageVector by lazy {
        stroke("Repeat", "M4 11V9a3 3 0 0 1 3-3h13M17 3l3 3-3 3M20 13v2a3 3 0 0 1-3 3H4M7 21l-3-3 3-3")
    }
    val Rotate: ImageVector by lazy { stroke("Rotate", "M20 11a8 8 0 1 0-2.3 5.7M20 4v7h-7") }
    val Info: ImageVector by lazy { stroke("Info", "M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0z", "M12 11v5M12 8h.01") }
    val Music: ImageVector by lazy {
        stroke("Music", "M9 18V5l11-2v13", "M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0z", "M20 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0z")
    }

    private fun stroke(name: String, vararg d: String): ImageVector =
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

    private fun fill(name: String, vararg d: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            for (data in d) {
                addPath(
                    pathData = PathParser().parsePathString(data).toNodes(),
                    fill = SolidColor(Color.Black),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.75f,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}
