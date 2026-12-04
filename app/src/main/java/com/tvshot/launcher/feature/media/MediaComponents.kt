package com.tvshot.launcher.feature.media

import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.Focus
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.feature.player.ProgressTrack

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
    val monoStyle = remember(t) { t.meta.copy(fontWeight = FontWeight.SemiBold) }
    TvFocusSurface(
        onClick = onClick,
        contentDescription = "${source.name}, ${source.meta}" + if (selected) ", відкрито" else "",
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
                Modifier.size(52.dp).background(if (on) c.mid else c.surfaceMuted, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (source.usb) TvIcon(TvIcons.Usb, if (on) c.onStrong else c.text, size = 26.dp)
                else TvText(source.mono, style = monoStyle, color = if (on) c.onStrong else c.text, maxLines = 1)
            }
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap),
            ) {
                TvText(source.name, style = t.title, color = if (on) c.onStrong else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                TvText(source.meta, style = t.meta, color = if (on) c.onStrongMuted else c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

/** Рядок мережевого джерела заввишки 56 dp, радіус 14 (блок «Мережа»). */
@Composable
internal fun NetworkRow(
    source: NetworkSource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    TvFocusSurface(
        onClick = onClick,
        contentDescription = "${source.name}, ${source.protocol}",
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
            TvText(source.name, style = t.body, color = if (focused) c.onStrong else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            TvText(source.protocol, style = t.meta, color = if (focused) c.onStrongMuted else c.textMuted, maxLines = 1)
        }
    }
}

/** Кнопка «Додати мережеву папку»: прозора з рамкою `soft`, у фокусі `strong`. */
@Composable
internal fun AddNetworkButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val label = remember(t) { t.body.copy(fontWeight = FontWeight.Medium) }
    TvFocusSurface(
        onClick = onClick,
        contentDescription = "Додати мережеву папку",
        modifier = modifier.fillMaxWidth().height(56.dp),
        radius = Radii.chip,
        restColor = Color.Transparent,
        restBorder = c.soft,
        shadowElevation = 12.dp,
        contentAlignment = Alignment.Center,
    ) { focused ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TvIcon(TvIcons.Plus, if (focused) c.onStrong else c.text, size = 18.dp)
            TvText("Додати мережеву папку", style = label, color = if (focused) c.onStrong else c.text, maxLines = 1)
        }
    }
}

/**
 * Картка медіа (макет Media): мініатюра 140 dp зверху, назва й метадані знизу, смужка
 * «Продовжити» 5 dp по низу мініатюри. Фокус: scale 1.05 ([Focus.MEDIA_CARD_SCALE]).
 * Мініатюра — заглушка за типом, доки не підключено завантажувач (LN-9.4).
 */
@Composable
internal fun MediaCard(
    item: MediaItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val nameStyle = remember(t) { t.body.copy(fontWeight = FontWeight.Medium) }
    val placeholder = remember(c) { c.soft.copy(alpha = 0.55f) }
    val kindLabel = when (item.kind) {
        MediaKind.Folder -> "Папка"
        MediaKind.Video -> "Відео"
        MediaKind.Audio -> "Музика"
        MediaKind.Photo -> "Фото"
    }
    TvFocusSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        contentDescription = "$kindLabel ${item.name}, ${item.meta}" +
            if (item.progress != null) ", переглянуто ${(item.progress * 100).toInt()}%" else "",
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
                }
                TvIcon(icon, fg, size = 44.dp)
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
                TvText(item.meta, style = t.meta, color = if (focused) c.onStrongMuted else c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Хлібні крихти: сегменти `meta` через `›` (`soft`), останній — `text` жирніше. Не фокусуються. */
@Composable
internal fun Breadcrumbs(segments: List<String>, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val base = remember(t) { t.meta.copy(fontSize = t.meta.fontSize * 18f / 16f) }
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
                s,
                style = if (isLast) last else base,
                color = if (isLast) c.text else c.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
