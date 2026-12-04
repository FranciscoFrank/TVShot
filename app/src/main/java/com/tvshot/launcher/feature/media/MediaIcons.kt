package com.tvshot.launcher.feature.media

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Значки браузера медіа (макет Media): 24×24, штрих 1,5–1,75. Кандидати для core. */
internal object MediaIcons {
    val Folder: ImageVector by lazy {
        stroke("Folder", 1.5f, "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z")
    }
    val PlayOutline: ImageVector by lazy { stroke("PlayOutline", 1.5f, "M8 5.5v13l11-6.5z") }
    val PlayFilled: ImageVector by lazy {
        ImageVector.Builder("PlayFilled", 24.dp, 24.dp, 24f, 24f).apply {
            addPath(
                pathData = PathParser().parsePathString("M8 5.5v13l11-6.5z").toNodes(),
                fill = SolidColor(Color.Black),
            )
        }.build()
    }
    val Music: ImageVector by lazy {
        stroke("Music", 1.5f, "M9 18V5l11-2v13", "M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0z", "M20 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0z")
    }
    val Photo: ImageVector by lazy {
        stroke(
            "Photo", 1.5f,
            "M5 4h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z",
            "M3 16l5-5 4 4 3-3 6 6",
            "M8.5 8.5h.01",
        )
    }

    private fun stroke(name: String, width: Float, vararg d: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            for (data in d) {
                addPath(
                    pathData = PathParser().parsePathString(data).toNodes(),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = width,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}
