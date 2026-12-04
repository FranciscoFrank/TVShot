package com.tvshot.launcher.feature.settings

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Значки екранів налаштувань: шляхи з SVG макетів Settings / ClockSettings, 24×24. */
internal object SettingsIcons {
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

    /** Шеврон «назад» кнопки в шапці (M15 5l-7 7 7 7). */
    val ChevronLeft: ImageVector by lazy { svg("ChevronLeft", 1.75f, "M15 5l-7 7 7 7") }

    /** Стрілка «↗» кнопки «Усі налаштування Android». */
    val ArrowUpRight: ImageVector by lazy { svg("ArrowUpRight", 2f, "M7 17L17 7M9 7h8v8") }

    /** Хмара біля температури в перегляді годинника. */
    val Cloud: ImageVector by lazy {
        svg("Cloud", 1.6f, "M7 18h10a4 4 0 0 0 .5-7.97A6 6 0 0 0 6.1 11.1 3.5 3.5 0 0 0 7 18z")
    }
}
