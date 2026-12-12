package com.tvshot.launcher.feature.media

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.svgIcon

/** Значки браузера медіа (макет Media): 24×24, штрих 1,5. */
internal object MediaIcons {
    val Folder: ImageVector by lazy {
        svgIcon("Folder", 1.5f, "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z")
    }
    val PlayOutline: ImageVector by lazy { svgIcon("PlayOutline", 1.5f, "M8 5.5v13l11-6.5z") }

    /** Єдиний залитий значок без контуру (на відміну від `filledSvgIcon`). */
    val PlayFilled: ImageVector by lazy {
        ImageVector.Builder("PlayFilled", 24.dp, 24.dp, 24f, 24f).apply {
            addPath(
                pathData = PathParser().parsePathString("M8 5.5v13l11-6.5z").toNodes(),
                fill = SolidColor(Color.Black),
            )
        }.build()
    }
    val Music: ImageVector by lazy {
        svgIcon("Music", 1.5f, "M9 18V5l11-2v13", "M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0z", "M20 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0z")
    }
    val File: ImageVector by lazy {
        svgIcon("File", 1.5f, "M6 3h8l4 4v14H6z", "M14 3v4h4", "M9 12h6M9 16h6")
    }
    val Package: ImageVector by lazy {
        svgIcon("Package", 1.5f, "M12 3l8 4.5v9L12 21l-8-4.5v-9z", "M4 7.5l8 4.5 8-4.5", "M12 12v9")
    }
    val Photo: ImageVector by lazy {
        svgIcon(
            "Photo", 1.5f,
            "M5 4h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z",
            "M3 16l5-5 4 4 3-3 6 6",
            "M8.5 8.5h.01",
        )
    }
}
