package com.tvshot.launcher.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.data.apps.AppEntry
import com.tvshot.launcher.core.data.image.AppImage
import com.tvshot.launcher.core.data.image.AppImageLoader
import com.tvshot.launcher.core.data.image.ImageKind
import com.tvshot.launcher.core.data.apps.AppVisual
import com.tvshot.launcher.core.data.apps.subtitle
import com.tvshot.launcher.core.data.pins.BuiltinId
import com.tvshot.launcher.core.design.AppVisualMark
import com.tvshot.launcher.core.design.SectionLabel
import com.tvshot.launcher.core.design.rememberAppVisual
import com.tvshot.launcher.core.design.rememberOriginalImage
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.i18n.asString

/** Розмір плиток головного екрана (LN-7.5 «Звичайні / Компактні»). */
enum class TileSize { Normal, Compact }

/**
 * Розкладка головного екрана для [TileSize]: колонки, розміри плиток і відступи в dp макета
 * (1 dp = 1 px 1920×1080). Чиста модель без Compose, значення з макетів Main / MainCompact.
 * Ряд закріплених лишається 5 плиток шириною 336 в обох варіантах: компактні нижчі,
 * а сітка має 10 колонок замість 8.
 */
@Immutable
data class HomeLayoutSpec(
    val pinnedWidth: Int,
    val pinnedHeight: Int,
    val pinnedRadius: Int,
    val pinnedPad: Int,
    val pinnedPlate: Int,
    val pinnedPlateRadius: Int,
    val pinnedIcon: Int,
    val pinnedTitleSp: Int,
    val pinnedStackGap: Int,
    val pinnedGap: Int,
    val gridColumns: Int,
    val gridGap: Int,
    val gridHeight: Int,
    val gridRadius: Int,
    val gridPad: Int,
    val gridPlate: Int,
    val gridPlateRadius: Int,
    val gridIcon: Int,
    val gridLabelSp: Int,
) {
    /** Ширина плитки сітки в контенті завширшки [contentWidth] dp. */
    fun gridTileWidth(contentWidth: Float): Float =
        (contentWidth - gridGap * (gridColumns - 1)) / gridColumns

    /** Скільки рядків сітки вміщається у [availableHeight] dp (без урахування scale фокуса). */
    fun gridRowsFitting(availableHeight: Int): Int =
        if (availableHeight < gridHeight) 0 else (availableHeight + gridGap) / (gridHeight + gridGap)

    companion object {
        val Normal = HomeLayoutSpec(
            pinnedWidth = 336, pinnedHeight = 300, pinnedRadius = 28, pinnedPad = 28,
            pinnedPlate = 68, pinnedPlateRadius = 20, pinnedIcon = 36, pinnedTitleSp = 32,
            pinnedStackGap = 14, pinnedGap = 24,
            gridColumns = 8, gridGap = 20, gridHeight = 150, gridRadius = 22, gridPad = 20,
            gridPlate = 48, gridPlateRadius = 14, gridIcon = 28, gridLabelSp = 20,
        )
        val Compact = HomeLayoutSpec(
            pinnedWidth = 336, pinnedHeight = 220, pinnedRadius = 24, pinnedPad = 22,
            pinnedPlate = 54, pinnedPlateRadius = 16, pinnedIcon = 28, pinnedTitleSp = 26,
            pinnedStackGap = 10, pinnedGap = 24,
            gridColumns = 10, gridGap = 16, gridHeight = 120, gridRadius = 18, gridPad = 16,
            gridPlate = 40, gridPlateRadius = 12, gridIcon = 24, gridLabelSp = 18,
        )

        fun of(size: TileSize): HomeLayoutSpec = if (size == TileSize.Compact) Compact else Normal
    }
}

/** Розмір задає [HomeLayoutSpec] (Normal/Compact), тому не токен. */
@Composable
private fun pinnedTitleStyle(spec: HomeLayoutSpec): TextStyle {
    val base = TvShotTheme.typography.titleL
    return remember(base, spec.pinnedTitleSp) {
        base.copy(fontSize = spec.pinnedTitleSp.sp, lineHeight = (spec.pinnedTitleSp + 8).sp)
    }
}

@Composable
private fun gridLabelStyle(spec: HomeLayoutSpec): TextStyle {
    val base = TvShotTheme.typography.body
    return remember(base, spec.gridLabelSp) {
        base.copy(fontSize = spec.gridLabelSp.sp, lineHeight = (spec.gridLabelSp + 8).sp)
    }
}

/** Тіло закріпленої плитки: значок на підкладці зверху, назва (й підпис) знизу. */
@Composable
private fun PinnedBody(
    spec: HomeLayoutSpec,
    focused: Boolean,
    title: String,
    subtitle: String?,
    plate: @Composable () -> Unit,
) {
    val c = TvShotTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(spec.pinnedPad.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .size(spec.pinnedPlate.dp)
                .background(
                    if (focused) c.mid else c.surfaceMuted,
                    RoundedCornerShape(spec.pinnedPlateRadius.dp),
                ),
            contentAlignment = Alignment.Center,
        ) { plate() }
        Column(verticalArrangement = Arrangement.spacedBy(spec.pinnedStackGap.dp)) {
            TvText(
                title,
                style = pinnedTitleStyle(spec),
                color = if (focused) c.onStrong else c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                TvText(
                    subtitle,
                    style = TvShotTheme.typography.meta,
                    color = if (focused) c.onStrongMuted else c.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Закріплена плитка зі значком із вектора (вбудовані «Трансляція» / «Медіа», прев'ю). */
@Composable
internal fun CompactPinnedTile(
    title: String,
    subtitle: String?,
    icon: ImageVector,
    spec: HomeLayoutSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    seasonTop: Boolean = true,
) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        contentDescription = if (subtitle != null) "$title, $subtitle" else title,
        modifier = modifier.size(spec.pinnedWidth.dp, spec.pinnedHeight.dp),
        radius = spec.pinnedRadius.dp,
        focusRequester = focusRequester,
        seasonTop = seasonTop,
    ) { focused ->
        PinnedBody(spec, focused, title, subtitle) {
            TvIcon(icon, if (focused) c.onStrong else c.text, size = spec.pinnedIcon.dp)
        }
    }
}

/** Вбудована плитка (та сама пара текстів, що й [BuiltinTile]) у розмірах [spec]. */
@Composable
internal fun CompactBuiltinTile(
    id: BuiltinId,
    spec: HomeLayoutSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    seasonTop: Boolean = true,
) {
    val (title, subtitle, icon) = when (id) {
        BuiltinId.Cast -> Triple("Трансляція", "AirPlay · Cast · Miracast", TvIcons.Cast)
        BuiltinId.Media -> Triple("Медіа", "USB · SD · DLNA", TvIcons.Media)
        BuiltinId.Radio -> Triple("Радіо", "ТАВР Медіа · онлайн", TvIcons.Radio)
    }
    CompactPinnedTile(title, subtitle, icon, spec, onClick, modifier, onLongClick, focusRequester, seasonTop)
}

/** Плитка сітки: підкладка зі значком або монограмою зверху, назва знизу. */
@Composable
internal fun CompactGridTile(
    title: String,
    spec: HomeLayoutSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    monogram: String? = null,
    onLongClick: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        contentDescription = title,
        modifier = modifier.height(spec.gridHeight.dp),
        radius = spec.gridRadius.dp,
        focusRequester = focusRequester,
    ) { focused ->
        GridBody(spec, focused, title) {
            val fg = if (focused) c.onStrong else c.text
            if (icon != null) {
                TvIcon(icon, fg, size = spec.gridIcon.dp)
            } else if (monogram != null) {
                TvText(monogram, style = TvShotTheme.typography.meta, color = fg, maxLines = 1)
            }
        }
    }
}

@Composable
private fun GridBody(spec: HomeLayoutSpec, focused: Boolean, title: String, plate: @Composable () -> Unit) {
    val c = TvShotTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(spec.gridPad.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .size(spec.gridPlate.dp)
                .background(
                    if (focused) c.mid else c.surfaceMuted,
                    RoundedCornerShape(spec.gridPlateRadius.dp),
                ),
            contentAlignment = Alignment.Center,
        ) { plate() }
        TvText(
            title,
            style = gridLabelStyle(spec),
            color = if (focused) c.onStrong else c.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Плитка застосунку у розмірах [spec]: [pinned] = велика плитка ряду (банер на всю плитку,
 * інакше значок і назва), інакше плитка сітки без банера (як [AppTile]).
 */
@Composable
internal fun CompactAppTile(
    entryIn: AppEntry,
    pinned: Boolean,
    spec: HomeLayoutSpec,
    loader: AppImageLoader,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    seasonTop: Boolean = pinned,
) {
    val c = TvShotTheme.colors
    val density = LocalDensity.current
    val visual = rememberAppVisual(entryIn)
    val entry = remember(entryIn, pinned) { if (pinned) entryIn else entryIn.copy(hasBanner = false) }
    val plate = if (pinned) spec.pinnedPlate else spec.gridPlate
    val (reqW, reqH) = remember(entry.hasBanner, pinned, spec, density) {
        with(density) {
            if (entry.hasBanner) spec.pinnedWidth.dp.roundToPx() to spec.pinnedHeight.dp.roundToPx()
            else ((plate * 0.75f).dp.roundToPx()).let { it to it }
        }
    }
    // Власний значок чи монограма: зображення з PackageManager не вантажимо взагалі (LN-30).
    val image = rememberOriginalImage(visual, loader, entry, reqW, reqH)
    val radius = (if (pinned) spec.pinnedRadius else spec.gridRadius).dp
    TvFocusSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        contentDescription = entry.label,
        modifier = modifier.then(
            if (pinned) Modifier.size(spec.pinnedWidth.dp, spec.pinnedHeight.dp)
            else Modifier.height(spec.gridHeight.dp),
        ),
        radius = radius,
        focusRequester = focusRequester,
        seasonTop = seasonTop,
    ) { focused ->
        val img = image
        if (img != null && img.kind == ImageKind.Banner) {
            CompactBannerFill(img, radius)
        } else {
            val plateContent: @Composable () -> Unit = {
                if (visual is AppVisual.Original) {
                    if (img != null) CompactIconImage(img, (plate * 0.75f).dp)
                } else {
                    AppVisualMark(
                        visual,
                        if (focused) c.onStrong else c.text,
                        (if (pinned) spec.pinnedIcon else spec.gridIcon).dp,
                    )
                }
            }
            if (pinned) PinnedBody(spec, focused, entry.label, visual.subtitle()?.asString(), plateContent)
            else GridBody(spec, focused, entry.label, plateContent)
        }
    }
}

@Composable
private fun CompactBannerFill(img: AppImage, radius: Dp) {
    val bitmap = remember(img.bitmap) { img.bitmap.asImageBitmap() }
    Image(
        bitmap = bitmap,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(radius)),
    )
}

@Composable
private fun CompactIconImage(img: AppImage, size: Dp) {
    val bitmap = remember(img.bitmap) { img.bitmap.asImageBitmap() }
    Image(
        bitmap = bitmap,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(size),
    )
}

/** Завершальна плитка «Закріпити» у розмірах [spec]. */
@Composable
internal fun CompactPinTile(spec: HomeLayoutSpec, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = "Закріпити застосунок на головному",
        modifier = modifier.height(spec.gridHeight.dp),
        radius = spec.gridRadius.dp,
        restColor = Color.Transparent,
        restBorder = c.soft,
    ) { focused ->
        GridBody(spec, focused, "Закріпити") {
            TvIcon(TvIcons.Plus, if (focused) c.onStrong else c.text, size = spec.gridIcon.dp)
        }
    }
}

/** Рядок плиток закріплених з вигаданими даними (для прев'ю й демо); без ледачого списку. */
@Composable
internal fun FakeHomeBody(
    spec: HomeLayoutSpec,
    modifier: Modifier = Modifier,
    firstPinnedFocus: FocusRequester? = null,
    firstPinnedModifier: Modifier = Modifier,
) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    val noop = remember { {} }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.xxl)) {
        Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.l)) {
            SectionLabel("Головне", color = c.textMuted)
            Row(
                modifier = Modifier.padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(spec.pinnedGap.dp),
            ) {
                FakePinned.forEachIndexed { i, p ->
                    CompactPinnedTile(
                        p.title, p.subtitle, p.icon, spec, noop,
                        modifier = if (i == 0) firstPinnedModifier else Modifier,
                        focusRequester = if (i == 0) firstPinnedFocus else null,
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.l)) {
            SectionLabel("Усі застосунки", color = c.textMuted)
            Column(verticalArrangement = Arrangement.spacedBy(spec.gridGap.dp)) {
                val tileWidth = spec.gridTileWidth(PREVIEW_CONTENT_WIDTH).dp
                FakeApps.chunked(spec.gridColumns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(spec.gridGap.dp)) {
                        row.forEach { a ->
                            CompactGridTile(a.first, spec, noop, Modifier.width(tileWidth), monogram = a.second)
                        }
                    }
                }
            }
        }
    }
}

/** Ширина контенту без безпечних зон 72 dp (1920 - 2 * 72). */
private const val PREVIEW_CONTENT_WIDTH = 1776f

@Immutable
private class FakePin(val title: String, val subtitle: String, val icon: ImageVector)

private val FakePinned = listOf(
    FakePin("YouTube", "SmartTube · без реклами", TvIcons.Play),
    FakePin("Трансляція", "AirPlay · Cast · Miracast", TvIcons.Cast),
    FakePin("Медіа", "USB · SD · DLNA", TvIcons.Media),
    FakePin("sweet.tv", "Телеканали", TvIcons.Grid),
    FakePin("Netflix", "Фільми та серіали", TvIcons.Dots),
)

private val FakeApps = listOf(
    "Chrome" to "Ch", "Google Play" to "Gp", "Файли" to "Fl", "Медіацентр" to "Dl",
    "Miracast" to "Mc", "AirScreen" to "As", "Музика" to "Mu", "Фото" to "Ph",
    "Android" to "An", "Закріпити" to "+",
)

@Composable
private fun CompactPreviewScreen(mode: ThemeMode, size: TileSize) {
    TvShotTheme(mode = mode) {
        Box(
            Modifier
                .fillMaxSize()
                .background(TvShotTheme.colors.bg),
        ) {
            HomeBackground(enabled = true)
            FakeHomeBody(
                HomeLayoutSpec.of(size),
                Modifier
                    .fillMaxWidth()
                    .padding(start = 72.dp, end = 72.dp, top = 56.dp + 88.dp + 40.dp),
            )
        }
    }
}

@Preview(name = "Compact light", widthDp = 1920, heightDp = 1080)
@Composable
private fun CompactLightPreview() = CompactPreviewScreen(ThemeMode.Light, TileSize.Compact)

@Preview(name = "Compact dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun CompactDarkPreview() = CompactPreviewScreen(ThemeMode.Dark, TileSize.Compact)

@Preview(name = "Normal light (порівняння)", widthDp = 1920, heightDp = 1080)
@Composable
private fun NormalLightPreview() = CompactPreviewScreen(ThemeMode.Light, TileSize.Normal)
