package com.tvshot.launcher.core.design

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density

val LocalTvShotColors = staticCompositionLocalOf { TvShotPalette }
val LocalTvShotTypography = staticCompositionLocalOf<TvShotTypography> {
    error("TvShotTypography не надано: оберніть вміст у TvShotTheme")
}
val LocalTvShotShapes = staticCompositionLocalOf<TvShotShapes> {
    error("TvShotShapes не надано: оберніть вміст у TvShotTheme")
}
val LocalTvShotSpacing = staticCompositionLocalOf<TvShotSpacing> {
    error("TvShotSpacing не надано: оберніть вміст у TvShotTheme")
}

/** Доступ до токенів теми: `TvShotTheme.colors.bg`, `TvShotTheme.typography.body` тощо. */
object TvShotTheme {
    val colors: TvShotColors
        @Composable @ReadOnlyComposable get() = LocalTvShotColors.current
    val typography: TvShotTypography
        @Composable @ReadOnlyComposable get() = LocalTvShotTypography.current
    val shapes: TvShotShapes
        @Composable @ReadOnlyComposable get() = LocalTvShotShapes.current
    val spacing: TvShotSpacing
        @Composable @ReadOnlyComposable get() = LocalTvShotSpacing.current
}

/** Ширина макета в px (docs/design). Усі токени dp/sp задані в одиницях макета. */
const val DESIGN_WIDTH_PX = 1920f

/**
 * Щільність, за якої 1 dp = 1 px макета 1920×1080 на будь-якому екрані.
 * Системна density приставки 1,5 (hdpi) робила б усе в 1,5 раза більшим за макет.
 */
internal fun designDensity(screenWidthPx: Int, screenHeightPx: Int, fontScale: Float): Density =
    Density(density = maxOf(screenWidthPx, screenHeightPx) / DESIGN_WIDTH_PX, fontScale = fontScale)

@Composable
fun TvShotTheme(
    mode: ThemeMode = ThemeMode.Light,
    accent: Accent = Accent.Olive,
    animationMode: AnimationMode = AnimationMode.Light,
    content: @Composable () -> Unit,
) {
    val colors = remember(mode, accent) { tvShotColors(mode, accent) }
    val typography = remember { TvShotTypography() }
    val shapes = remember { TvShotShapes() }
    val spacing = remember { TvShotSpacing() }
    val metrics = LocalResources.current.displayMetrics
    val fontScale = LocalDensity.current.fontScale
    val density = remember(metrics.widthPixels, metrics.heightPixels, fontScale) {
        designDensity(metrics.widthPixels, metrics.heightPixels, fontScale)
    }
    CompositionLocalProvider(
        LocalDensity provides density,
        LocalTvShotColors provides colors,
        LocalAnimationMode provides animationMode,
        LocalTvShotTypography provides typography,
        LocalTvShotShapes provides shapes,
        LocalTvShotSpacing provides spacing,
        content = content,
    )
}

/**
 * Мінімальна обгортка над [BasicText]: колір за замовчуванням `text`.
 * `uppercase = true` для стилю `label` (CLAUDE.md §4).
 */
@Composable
fun TvText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = TvShotTheme.typography.body,
    color: Color = TvShotTheme.colors.text,
    uppercase: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    BasicText(
        text = if (uppercase) text.uppercase() else text,
        modifier = modifier,
        style = style.copy(color = color),
        maxLines = maxLines,
        overflow = overflow,
    )
}
