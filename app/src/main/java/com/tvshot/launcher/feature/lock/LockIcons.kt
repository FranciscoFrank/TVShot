package com.tvshot.launcher.feature.lock

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Значки екрана PIN (шляхи з Pin.dc.html). */
internal object LockIcons {
    val Home: ImageVector by lazy { svg("Home", 1.75f, "M4 11l8-7 8 7v9H4z", "M10 20v-6h4v6") }
    val Sliders: ImageVector by lazy {
        svg(
            "Sliders", 1.75f,
            "M15 12a3 3 0 1 1-6 0 3 3 0 0 1 6 0z",
            "M12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9l2.1 2.1M17 17l2.1 2.1M4.9 19.1L7 17M17 7l2.1-2.1",
        )
    }
    val Lock: ImageVector by lazy { svg("Lock", 1.75f, "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2z", "M8 11V7a4 4 0 0 1 8 0v4") }
    val Backspace: ImageVector by lazy { svg("Backspace", 1.75f, "M9 5h11a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H9l-6-7z", "M12 9l6 6M18 9l-6 6") }
    val Check: ImageVector by lazy { svg("Check", 2.2f, "M5 12.5l4.5 4.5L19 7.5") }
    val Alert: ImageVector by lazy {
        svg("Alert", 1.75f, "M12 3l10 18H2z", "M12 10v5", "M12 18h.01")
    }

    private fun svg(name: String, stroke: Float, vararg d: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            for (data in d) {
                addPath(
                    pathData = PathParser().parsePathString(data).toNodes(),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = stroke,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}
