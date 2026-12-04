package com.tvshot.launcher.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.design.IconButton
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/** Значок із SVG-шляхів 24×24 (контур, штрих 1,75 як у макеті). Копія приватного `svg` з `TvIcons`. */
internal fun svgIcon(name: String, vararg d: String): ImageVector =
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

/** Значки екранів Cast / Weather / Quick, шляхи з макетів (docs/design). */
internal object ShellIcons {
    val Smartphone: ImageVector by lazy {
        svgIcon(
            "Smartphone",
            "M9.5 2.5h5A2.5 2.5 0 0 1 17 5v14a2.5 2.5 0 0 1-2.5 2.5h-5A2.5 2.5 0 0 1 7 19V5a2.5 2.5 0 0 1 2.5-2.5z",
            "M11 18.5h2",
        )
    }
    val Laptop: ImageVector by lazy {
        svgIcon("Laptop", "M5.5 5h13A1.5 1.5 0 0 1 20 6.5v8a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 14.5v-8A1.5 1.5 0 0 1 5.5 5z", "M2 19h20")
    }
    val Moon: ImageVector by lazy { svgIcon("Moon", "M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z") }
    val Restart: ImageVector by lazy { svgIcon("Restart", "M4 12a8 8 0 1 0 2.3-5.7M4 4v5h5") }
    val FreeMemory: ImageVector by lazy { svgIcon("FreeMemory", "M14 4l6 6M12 6l6 6-7 7H6v-5z", "M8 14l3 3") }
    val Home: ImageVector by lazy { svgIcon("Home", "M4 11l8-7 8 7v9H4z", "M10 20v-6h4v6") }
    val Search: ImageVector by lazy { svgIcon("Search", "M17.5 11a6.5 6.5 0 1 1-13 0 6.5 6.5 0 0 1 13 0z", "M16 16l5 5") }
    val MapPin: ImageVector by lazy {
        svgIcon("MapPin", "M12 21s-7-6.2-7-11a7 7 0 0 1 14 0c0 4.8-7 11-7 11z", "M14.5 10a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0z")
    }
    val ArrowUpRight: ImageVector by lazy { svgIcon("ArrowUpRight", "M7 17L17 7M9 7h8v8") }
}

/** Шапка екрана макета: кругла «Назад» 64, заголовок 44 sp, праворуч довільний вміст. */
@Composable
internal fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().height(72.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            IconButton(TvIcons.Back, "Назад", onBack)
            TvText(
                title,
                style = TvShotTheme.typography.titleL.copy(
                    fontSize = 44.sp,
                    lineHeight = 52.sp,
                ),
                maxLines = 1,
            )
        }
        trailing()
    }
}

/** Просить стартовий фокус кілька кадрів поспіль (вузол може ще не бути приєднаний). */
internal suspend fun FocusRequester.requestFocusSoon() {
    repeat(5) {
        if (runCatching { requestFocus() }.getOrDefault(false)) return
        withFrameNanos { }
    }
}
