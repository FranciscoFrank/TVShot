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

/** Значки розділів «Батьківський контроль», «Резервна копія», «FTP-сервер» (шляхи з макетів). */
internal object SectionIcons {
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

    /** Замок: прямокутник тіла (rect 5,11 14×10 r2) і дужка. */
    val Lock: ImageVector by lazy {
        svg("Lock", 1.75f, "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2z", "M8 11V7a4 4 0 0 1 8 0v4")
    }
    val LockOpen: ImageVector by lazy {
        svg("LockOpen", 1.75f, "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2z", "M8 11V7a4 4 0 0 1 7.5-2")
    }
    val Upload: ImageVector by lazy { svg("Upload", 1.75f, "M12 19V5M6 11l6-6 6 6", "M4 21h16") }
    val Download: ImageVector by lazy { svg("Download", 1.75f, "M12 5v14M6 13l6 6 6-6", "M4 3h16") }
    val File: ImageVector by lazy { svg("File", 1.75f, "M7 3h7l5 5v13H7z", "M14 3v5h5") }
    val Check: ImageVector by lazy { svg("CheckSmall", 2.2f, "M5 12.5l4.5 4.5L19 7.5") }
    val Key: ImageVector by lazy { svg("Key", 1.75f, "M12 14a4 4 0 1 1-8 0 4 4 0 0 1 8 0z", "M11 11l9-9M17 5l3 3") }
    val Computer: ImageVector by lazy {
        svg("Computer", 1.75f, "M5.5 5h13A1.5 1.5 0 0 1 20 6.5v8a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 14.5v-8A1.5 1.5 0 0 1 5.5 5z", "M2 19h20")
    }
}
