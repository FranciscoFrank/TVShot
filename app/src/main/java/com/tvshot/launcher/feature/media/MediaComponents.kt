package com.tvshot.launcher.feature.media

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.width
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.focusProperties
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.TvButton
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.core.i18n.rememberDateNames
import com.tvshot.launcher.core.data.media.MediaThumbnails
import com.tvshot.launcher.core.data.media.MediaType
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.ProgressTrack
import com.tvshot.launcher.core.design.Focus
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.ProgressTrack

/**
 * Картка накопичувача (макет Media, сайдбар): значок 52/r16, назва, `meta`, смужка заповнення.
 * Вибраний = `strong` навіть без фокуса. Кандидат у core разом із `MediaCard`.
 */
@Composable
internal fun SourceCard(
    source: MediaSource,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val monoStyle = t.metaStrong
    val name = source.name.asString()
    val meta = source.meta.asString()
    TvFocusSurface(
        onClick = onClick,
        contentDescription = stringResource(if (selected) R.string.media_source_description_open else R.string.media_description_pair, name, meta),
        modifier = modifier.fillMaxWidth(),
        radius = Radii.tileSmall,
        restColor = if (selected) c.strong else c.surface,
        restBorder = if (selected) null else c.outline,
        focusRequester = focusRequester,
        contentAlignment = Alignment.CenterStart,
    ) { focused ->
        val on = focused || selected
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Box(
                Modifier.size(52.dp).background(if (on) c.mid else c.surfaceMuted, RoundedCornerShape(Radii.plate)),
                contentAlignment = Alignment.Center,
            ) {
                if (source.usb) TvIcon(TvIcons.Usb, if (on) c.onStrong else c.text, size = 26.dp)
                else if (source.gallery) TvIcon(MediaIcons.Photo, if (on) c.onStrong else c.text, size = 26.dp)
                else TvText(source.mono.asString(), style = monoStyle, color = if (on) c.onStrong else c.text, maxLines = 1)
            }
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap),
            ) {
                TvText(name, style = t.title, color = if (on) c.onStrong else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                TvText(meta, style = t.meta, color = if (on) c.onStrongMuted else c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (source.usedFraction != null) {
                    ProgressTrack(
                        fraction = source.usedFraction,
                        trackColor = if (on) c.mid else c.outline,
                        fillColor = if (on) c.soft else c.mid,
                    )
                }
            }
        }
    }
}

/** Кнопка «Безпечне вилучення» під списком накопичувачів: прозора з рамкою `soft`. */
@Composable
internal fun EjectButton(onClick: () -> Unit, modifier: Modifier = Modifier, focusRequester: FocusRequester? = null) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val title = stringResource(EjectHelp.TITLE)
    TvFocusSurface(
        onClick = onClick,
        contentDescription = title,
        modifier = modifier.fillMaxWidth().height(56.dp),
        radius = Radii.chip,
        restColor = Color.Transparent,
        restBorder = c.soft,
        shadowElevation = 12.dp,
        focusRequester = focusRequester,
        contentAlignment = Alignment.Center,
    ) { focused ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TvIcon(TvIcons.Usb, if (focused) c.onStrong else c.text, size = 18.dp)
            TvText(title, style = t.bodyStrong, color = if (focused) c.onStrong else c.text, maxLines = 1)
        }
    }
}

/** Той самий діалог для екранів, що передають готову назву тому (налаштування сховища); нове використання: з [UiText]. */
@Composable
internal fun EjectDialog(
    sourceName: String,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) = EjectDialog(UiText.Raw(sourceName), onOpenSettings, onDismiss, modifier)

/** Пояснення «Безпечного вилучення»: `scrim`, панель, дві кнопки; фокус не виходить за панель. */
@Composable
@OptIn(ExperimentalComposeUiApi::class)
internal fun EjectDialog(
    sourceName: UiText,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val first = remember { FocusRequester() }
    RequestInitialFocus(first)
    BackHandler(onBack = onDismiss)
    Box(modifier.fillMaxSize().background(c.scrim), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .width(760.dp)
                .background(c.surface, RoundedCornerShape(Radii.panel))
                .border(2.dp, c.outline, RoundedCornerShape(Radii.panel))
                .padding(36.dp)
                .focusProperties { onExit = { cancelFocusChange() } }
                .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.xl),
        ) {
            TvText(stringResource(EjectHelp.TITLE), style = t.title)
            TvText(EjectHelp.body(sourceName).asString(), style = t.body, color = c.textMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m)) {
                TvButton(text = stringResource(R.string.media_eject_open_settings), onClick = onOpenSettings, primary = true, focusRequester = first)
                TvButton(text = stringResource(R.string.media_cancel), onClick = onDismiss)
            }
        }
    }
}

/** Рядок мережевого джерела заввишки 56 dp, радіус 14 (блок «Мережа»). */
@Composable
internal fun NetworkRow(
    source: NetworkSource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val name = source.name.asString()
    TvFocusSurface(
        onClick = onClick,
        contentDescription = stringResource(R.string.media_description_pair, name, source.protocol),
        modifier = modifier.fillMaxWidth().height(56.dp),
        radius = Radii.chip,
        restBorder = null,
        shadowElevation = 12.dp,
        contentAlignment = Alignment.CenterStart,
    ) { focused ->
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TvText(name, style = t.body, color = if (focused) c.onStrong else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            TvText(source.protocol, style = t.meta, color = if (focused) c.onStrongMuted else c.textMuted, maxLines = 1)
        }
    }
}

/** Кнопка «Додати мережеву папку»: прозора з рамкою `soft`, у фокусі `strong`. */
@Composable
internal fun AddNetworkButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val label = t.bodyStrong
    val title = stringResource(R.string.media_network_add)
    TvFocusSurface(
        onClick = onClick,
        contentDescription = title,
        modifier = modifier.fillMaxWidth().height(56.dp),
        radius = Radii.chip,
        restColor = Color.Transparent,
        restBorder = c.soft,
        shadowElevation = 12.dp,
        contentAlignment = Alignment.Center,
    ) { focused ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TvIcon(TvIcons.Plus, if (focused) c.onStrong else c.text, size = 18.dp)
            TvText(title, style = label, color = if (focused) c.onStrong else c.text, maxLines = 1)
        }
    }
}

/**
 * Картка медіа (макет Media): мініатюра 140 dp зверху, назва й метадані знизу, смужка
 * «Продовжити» 5 dp по низу мініатюри. Фокус: scale 1.05 ([Focus.MEDIA_CARD_SCALE]).
 * Мініатюра з [thumbnails] (LN-9.4) вантажиться, лише поки картка в композиції (тобто видима
 * в сітці); до того і для папок — значок за типом.
 */
@Composable
internal fun MediaCard(
    item: MediaItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    thumbnails: MediaThumbnails? = null,
) {
    val thumb = rememberCardThumbnail(item, thumbnails)
    // Метадані лише на справжньому екрані (там є мініатюри), не в превʼю.
    val details = rememberCardDetails(item, enabled = thumbnails != null)
    var meta = (details ?: item.meta).asString()
    // Дата зміни (фільтр «Файли»): у підписі з метаданих лише для фото, як і раніше.
    if (item.metaDateMs > 0L && (details == null || item.kind == MediaKind.Photo)) {
        val date = FileOpenLogic.modifiedLabel(item.metaDateMs, rememberDateNames())
        if (date != null) meta = stringResource(R.string.media_meta_join2, meta, date)
    }
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val nameStyle = t.bodyStrong
    val placeholder = remember(c) { c.soft.copy(alpha = 0.55f) }
    val kindLabel = stringResource(
        when (item.kind) {
            MediaKind.Folder -> R.string.media_kind_folder
            MediaKind.Video -> R.string.media_kind_video
            MediaKind.Audio -> R.string.media_kind_music
            MediaKind.Photo -> R.string.media_kind_photo
            MediaKind.File -> if (FileOpenLogic.isApk(item.name)) R.string.media_kind_app else R.string.media_kind_file
        },
    )
    val description = if (item.progress != null) {
        stringResource(R.string.media_card_description_progress, kindLabel, item.name, meta, (item.progress * 100).toInt())
    } else {
        stringResource(R.string.media_card_description, kindLabel, item.name, meta)
    }
    TvFocusSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        contentDescription = description,
        hint = com.tvshot.launcher.core.design.HintKind.MediaCard,
        modifier = modifier.fillMaxWidth().height(236.dp),
        radius = Radii.tileSmall,
        scale = Focus.MEDIA_CARD_SCALE,
        focusRequester = focusRequester,
    ) { focused ->
        Column(Modifier.fillMaxSize().padding(2.dp).clip(RoundedCornerShape(Radii.tileSmall - 2.dp))) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(
                        when {
                            focused -> c.mid
                            item.kind == MediaKind.Folder -> c.surfaceMuted
                            else -> placeholder
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                val fg = if (focused) c.onStrong else c.text
                val icon = when (item.kind) {
                    MediaKind.Folder -> MediaIcons.Folder
                    MediaKind.Video -> if (focused) MediaIcons.PlayFilled else MediaIcons.PlayOutline
                    MediaKind.Audio -> MediaIcons.Music
                    MediaKind.Photo -> MediaIcons.Photo
                    MediaKind.File -> if (FileOpenLogic.isApk(item.name)) MediaIcons.Package else MediaIcons.File
                }
                if (thumb != null) {
                    Image(thumb, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    // На превʼю відео у фокусі — кнопка «грати» на плашці, щоб було видно, що OK запустить.
                    if (focused && item.kind == MediaKind.Video) {
                        Box(
                            Modifier.size(72.dp).background(c.strong.copy(alpha = 0.85f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { TvIcon(MediaIcons.PlayFilled, c.onStrong, size = 36.dp) }
                    }
                } else {
                    TvIcon(icon, fg, size = 44.dp)
                }
                if (item.progress != null) {
                    val bar = if (focused) c.onStrong else c.strong
                    val frac = item.progress.coerceIn(0f, 1f)
                    Box(
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(5.dp)
                            .drawBehind { drawRect(bar, size = Size(size.width * frac, size.height)) },
                    )
                }
            }
            Column(
                Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap),
            ) {
                TvText(item.name, style = nameStyle, color = if (focused) c.onStrong else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                TvText(meta, style = t.meta, color = if (focused) c.onStrongMuted else c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Хлібні крихти: сегменти `meta` через `›` (`soft`), останній — `text` жирніше. Не фокусуються. */
@Composable
internal fun Breadcrumbs(segments: List<UiText>, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val base = t.metaL
    val last = remember(base) { base.copy(fontWeight = FontWeight.Medium) }
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        segments.forEachIndexed { i, s ->
            val isLast = i == segments.lastIndex
            if (i > 0) TvText("›", style = base, color = c.soft)
            TvText(
                s.asString(),
                style = if (isLast) last else base,
                color = if (isLast) c.text else c.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Завантажувач мініатюр на час екрана Медіа: пам'ять звільняється, щойно екран закрито. */
@Composable
internal fun rememberMediaThumbnails(): MediaThumbnails {
    val context = LocalContext.current.applicationContext
    val thumbnails = remember(context) { MediaThumbnails(context) }
    DisposableEffect(thumbnails) { onDispose(thumbnails::clear) }
    return thumbnails
}

/** Метадані картки (LN-9.5) або `null`, поки читаються чи коли їх немає: тоді лишається розмір. */
@Composable
private fun rememberCardDetails(item: MediaItem, enabled: Boolean): UiText? {
    if (!enabled || item.unsupported || item.kind == MediaKind.Folder || item.kind == MediaKind.File) return null
    val details by produceState(MediaDetails.cached(item.id), item.id) {
        if (value == null) value = MediaDetails.load(item.id, item.kind, item.meta)
    }
    return details
}

/** Мініатюра картки або `null` (папка, непідтримуваний формат, ще вантажиться, помилка). */
@Composable
private fun rememberCardThumbnail(item: MediaItem, thumbnails: MediaThumbnails?): ImageBitmap? {
    val type = when (item.kind) {
        MediaKind.Video -> MediaType.Video
        MediaKind.Audio -> MediaType.Music
        MediaKind.Photo -> MediaType.Photo
        MediaKind.Folder, MediaKind.File -> null
    }
    if (thumbnails == null || type == null || item.unsupported) return null
    val bitmap by produceState(thumbnails.cached(item.id), item.id, thumbnails) {
        if (value == null) value = thumbnails.load(item.id, type)
    }
    return remember(bitmap) { bitmap?.asImageBitmap() }
}
