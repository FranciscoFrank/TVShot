package com.tvshot.launcher.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.apps.AppEntry
import com.tvshot.launcher.core.data.image.AppImage
import com.tvshot.launcher.core.data.image.AppImageLoader
import com.tvshot.launcher.core.data.image.ImageKind
import com.tvshot.launcher.core.data.apps.AppVisual
import com.tvshot.launcher.core.data.apps.subtitle
import com.tvshot.launcher.core.data.pins.BuiltinId
import com.tvshot.launcher.core.design.AppVisualMark
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.rememberAppVisual
import com.tvshot.launcher.core.design.rememberOriginalImage
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import androidx.compose.ui.graphics.vector.ImageVector
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import androidx.compose.ui.focus.FocusRequester
import com.tvshot.launcher.core.i18n.asString

/** Розміри плиток за макетом Main (1 dp = 1 px макета). */
internal object TileSpec {
    val largeWidth = 336.dp
    val largeHeight = 300.dp
    val largePad = 28.dp
    val largePlate = 68.dp
    val smallHeight = 150.dp
    val smallPad = 20.dp
    val smallPlate = 48.dp
}

/**
 * Велика плитка застосунку: банер на всю плитку, інакше іконка на підкладці з назвою знизу.
 */
@Composable
internal fun AppTile(
    entryIn: AppEntry,
    large: Boolean,
    loader: AppImageLoader,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    seasonTop: Boolean = large,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val radius = if (large) Radii.tileLarge else Radii.tileSmall
    val tileW = if (large) TileSpec.largeWidth else null
    val plate = if (large) TileSpec.largePlate else TileSpec.smallPlate
    val pad = if (large) TileSpec.largePad else TileSpec.smallPad
    val density = LocalDensity.current
    val visual = rememberAppVisual(entryIn)
    // У сітці показуємо значки без банерів (як у макеті): банер 16:9 обрізався б у плитці 204×150.
    val entry = remember(entryIn, large) { if (large) entryIn else entryIn.copy(hasBanner = false) }
    // Банер вантажимо під розмір плитки, іконку під розмір значка на підкладці (екон. пам'яті).
    val (reqW, reqH) = remember(entry.hasBanner, large, density) {
        with(density) {
            if (entry.hasBanner) {
                if (large) TileSpec.largeWidth.roundToPx() to TileSpec.largeHeight.roundToPx()
                else 204.dp.roundToPx() to TileSpec.smallHeight.roundToPx()
            } else {
                val side = (plate * 0.75f).roundToPx()
                side to side
            }
        }
    }
    // Власний значок чи монограма: зображення з PackageManager не вантажимо взагалі (LN-30).
    val image = rememberOriginalImage(visual, loader, entry, reqW, reqH)
    TvFocusSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        contentDescription = entry.label,
        modifier = modifier
            .then(if (tileW != null) Modifier.size(tileW, TileSpec.largeHeight) else Modifier.height(TileSpec.smallHeight)),
        radius = radius,
        focusRequester = focusRequester,
        seasonTop = seasonTop,
    ) { focused ->
        val img = image
        if (img != null && img.kind == ImageKind.Banner) {
            BannerFill(img, radius)
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .size(plate)
                        .background(
                            if (focused) c.mid else c.surfaceMuted,
                            RoundedCornerShape(if (large) 20.dp else 14.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (visual is AppVisual.Original) {
                        if (img != null) IconImage(img, plate * 0.75f)
                    } else {
                        AppVisualMark(visual, if (focused) c.onStrong else c.text, if (large) 36.dp else 28.dp)
                    }
                }
                val subtitle = if (large) visual.subtitle()?.asString() else null
                if (subtitle == null) {
                    TvText(
                        entry.label,
                        style = if (large) t.titleL else t.body,
                        color = if (focused) c.onStrong else c.text,
                        maxLines = if (large) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    // Назва й підпис, як у вбудованих плитках: інакше назва сідає нижче за сусідні.
                    Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGapLarge)) {
                        TvText(entry.label, style = t.titleL, color = if (focused) c.onStrong else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        TvText(subtitle, style = t.meta, color = if (focused) c.onStrongMuted else c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun BannerFill(img: AppImage, radius: Dp) {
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
private fun IconImage(img: AppImage, size: Dp) {
    val bitmap = remember(img.bitmap) { img.bitmap.asImageBitmap() }
    Image(
        bitmap = bitmap,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(size),
    )
}

@StringRes
internal fun builtinTitleRes(id: BuiltinId): Int = when (id) {
    BuiltinId.Cast -> R.string.home_tile_cast_title
    BuiltinId.Media -> R.string.home_tile_media_title
    BuiltinId.Radio -> R.string.home_tile_radio_title
}

/** Назва, підпис і значок вбудованої плитки (спільні для великої й компактної). */
@Composable
internal fun builtinTexts(id: BuiltinId): Triple<String, String, ImageVector> = when (id) {
    BuiltinId.Cast -> Triple(stringResource(builtinTitleRes(id)), "AirPlay · Cast · Miracast", TvIcons.Cast)
    BuiltinId.Media -> Triple(stringResource(builtinTitleRes(id)), "USB · SD · DLNA", TvIcons.Media)
    BuiltinId.Radio -> Triple(stringResource(builtinTitleRes(id)), stringResource(R.string.home_tile_radio_subtitle), TvIcons.Radio)
}

/** Вбудована велика плитка («Трансляція», «Медіа»). */
@Composable
internal fun BuiltinTile(
    id: BuiltinId,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    seasonTop: Boolean = true,
) {
    val (title, subtitle, icon) = builtinTexts(id)
    LargeTextTile(title, subtitle, icon, onClick, modifier, onLongClick, focusRequester, seasonTop)
}

/** Велика плитка рядка «Головне» з підкладкою-значком, назвою й підписом (вбудовані, «Продовжити»). */
@Composable
internal fun LargeTextTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    seasonTop: Boolean = true,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    TvFocusSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        contentDescription = "$title, $subtitle",
        modifier = modifier.size(TileSpec.largeWidth, TileSpec.largeHeight),
        radius = Radii.tileLarge,
        focusRequester = focusRequester,
        seasonTop = seasonTop,
    ) { focused ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(TileSpec.largePad),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(TileSpec.largePlate)
                    .background(if (focused) c.mid else c.surfaceMuted, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center,
            ) {
                TvIcon(icon, if (focused) c.onStrong else c.text, size = 36.dp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGapLarge)) {
                TvText(
                    title,
                    style = t.titleL,
                    color = if (focused) c.onStrong else c.text,
                    maxLines = 1,
                )
                TvText(
                    subtitle,
                    style = t.meta,
                    color = if (focused) c.onStrongMuted else c.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Завершальна плитка сітки «Закріпити». */
@Composable
internal fun PinTile(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = stringResource(R.string.home_tile_pin_a11y),
        modifier = modifier.height(TileSpec.smallHeight),
        radius = Radii.tileSmall,
        restColor = Color.Transparent,
        restBorder = c.soft,
    ) { focused ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(TileSpec.smallPad),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(TileSpec.smallPlate)
                    .background(if (focused) c.mid else c.surfaceMuted, RoundedCornerShape(Radii.chip)),
                contentAlignment = Alignment.Center,
            ) {
                TvIcon(TvIcons.Plus, if (focused) c.onStrong else c.text, size = 28.dp)
            }
            TvText(
                stringResource(R.string.home_tile_pin),
                style = TvShotTheme.typography.body,
                color = if (focused) c.onStrong else c.text,
                maxLines = 1,
            )
        }
    }
}
