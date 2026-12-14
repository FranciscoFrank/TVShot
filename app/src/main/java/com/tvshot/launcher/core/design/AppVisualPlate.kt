package com.tvshot.launcher.core.design

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.tvshot.launcher.core.data.apps.AppEntry
import com.tvshot.launcher.core.data.apps.AppIconStyle
import com.tvshot.launcher.core.data.apps.AppVisual
import com.tvshot.launcher.core.data.apps.AppVisualResolver
import com.tvshot.launcher.core.data.image.AppImage
import com.tvshot.launcher.core.data.image.AppImageLoader
import com.tvshot.launcher.core.data.image.rememberAppImage

/** Налаштування стилю іконок застосунків (LN-30), доступні всьому дереву через [LocalAppIconConfig]. */
@Immutable
data class AppIconConfig(val style: AppIconStyle = AppIconStyle.Original, val monograms: Boolean = false)

val LocalAppIconConfig = compositionLocalOf { AppIconConfig() }

/** Єдиний вигляд застосунку для всіх екранів (плитки, меню, налаштування). */
@Composable
fun rememberAppVisual(entry: AppEntry): AppVisual {
    val cfg = LocalAppIconConfig.current
    return remember(entry.packageName, entry.label, cfg) {
        AppVisualResolver.resolve(entry.packageName, entry.label, cfg.style, cfg.monograms)
    }
}

/** Зображення з `PackageManager` вантажиться лише для [AppVisual.Original]; інакше `null` без запиту. */
@Composable
fun rememberOriginalImage(
    visual: AppVisual,
    loader: AppImageLoader,
    entry: AppEntry,
    widthPx: Int,
    heightPx: Int,
): AppImage? =
    if (visual is AppVisual.Original) rememberAppImage(loader, entry, widthPx, heightPx).value else null

/** Власний значок чи монограма на підкладці; для [AppVisual.Original] нічого не малює. */
@Composable
fun AppVisualMark(visual: AppVisual, tint: Color, glyphSize: Dp) {
    when (visual) {
        is AppVisual.Glyph -> TvIcon(visual.glyph.vector(), tint, size = glyphSize)
        is AppVisual.Monogram -> TvText(visual.text, style = TvShotTheme.typography.meta, color = tint, maxLines = 1)
        AppVisual.Original -> Unit
    }
}

/**
 * Вміст підкладки розміру [plate] для іконки застосунку: власний значок/монограма чи оригінальна
 * іконка (тоді вантажиться через [loader]).
 */
@Composable
fun AppPlateContent(
    entry: AppEntry,
    loader: AppImageLoader,
    plate: Dp,
    tint: Color,
    glyphSize: Dp = plate * 0.58f,
) {
    val visual = rememberAppVisual(entry)
    if (visual is AppVisual.Original) {
        val side = plate * 0.75f
        val px = with(LocalDensity.current) { side.roundToPx() }
        val icon = remember(entry) { entry.copy(hasBanner = false) }
        val image = rememberOriginalImage(visual, loader, icon, px, px)
        image?.let {
            val bitmap = remember(it.bitmap) { it.bitmap.asImageBitmap() }
            Image(bitmap, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.size(side))
        }
    } else {
        AppVisualMark(visual, tint, glyphSize)
    }
}
