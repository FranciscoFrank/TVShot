package com.tvshot.launcher.feature.onboarding

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Значки майстра (шляхи з Onboarding.dc.html). */
internal object OnboardingIcons {
    val Check: ImageVector by lazy { svg("Check", 2.2f, "M5 12.5l4.5 4.5L19 7.5") }
    val Next: ImageVector by lazy { svg("Next", 2f, "M9 5l7 7-7 7") }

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
