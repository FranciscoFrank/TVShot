package com.tvshot.launcher.feature.idle

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.core.design.ProgressTrack
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/*
 * Картки заставки (LN-12.18). «Зараз грає» — пара до картки годинника: та сама форма (радіус 32),
 * відступи 40 × 34, проміжок 22 між верхом і нижнім рядком, а нижній рядок тим самим шрифтом, що й
 * дата. Диск 120 dp дорівнює висоті цифр годинника на фото, тож обидві картки однакові заввишки.
 */

/** Внутрішні відступи обох карток унизу (годинник і «зараз грає»). */
internal val IdleCardPaddingH = 40.dp
internal val IdleCardPaddingV = 34.dp
internal val IdleCardGap = 22.dp

/**
 * Картка «зараз грає»: диск (монограма станції чи нота), назва й другий рядок, а внизу «наживо»
 * для радіо чи прогрес для музики. [background] — непрозора підкладка (на фото `idleBg`), тож
 * контраст тексту не залежить від кадру. [labelStyle] — стиль дати сусідньої картки годинника.
 */
@Composable
internal fun NowPlayingCard(
    playing: IdleNowPlaying,
    p: IdlePalette,
    background: Color,
    labelStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    val t = TvShotTheme.typography
    val radio = playing.radio
    val description = IdleOverlayText.description(playing).asString()
    Column(
        modifier = modifier
            .widthIn(min = 520.dp, max = 720.dp)
            .background(background, RoundedCornerShape(Radii.circleButton))
            .padding(horizontal = IdleCardPaddingH, vertical = IdleCardPaddingV)
            .clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            Box(Modifier.size(120.dp).background(p.accent, CircleShape), contentAlignment = Alignment.Center) {
                if (radio != null) {
                    TvText(radio.mono, style = t.display, color = p.bg, maxLines = 1)
                } else {
                    TvIcon(IdleIcons.Music, p.bg, size = 52.dp)
                }
            }
            Column(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap)) {
                TvText(IdleOverlayText.title(playing), style = t.headline, color = p.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                IdleOverlayText.secondary(playing)?.let {
                    TvText(it.asString(), style = t.bodyL, color = p.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.height(IdleCardGap))
        when (val status = IdleOverlayText.status(playing)) {
            PlayingStatus.Live -> StatusLabel(stringResource(R.string.idle_status_radio_live), p, labelStyle, dot = true)
            PlayingStatus.Playing -> StatusLabel(stringResource(R.string.idle_status_playing), p, labelStyle, dot = false)
            is PlayingStatus.Progress -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                ProgressTrack(status.fraction, Modifier.weight(1f), trackColor = p.separator, fillColor = p.accent)
                TvText(status.text, style = labelStyle, color = p.secondary, maxLines = 1)
            }
        }
    }
}

/** Мітка нижнього рядка: ВЕРХНІЙ РЕГІСТР, як дата, але `secondary` (≥ 4,5:1 і на `panel`); [dot] — статична крапка «в ефірі». */
@Composable
private fun StatusLabel(text: String, p: IdlePalette, style: TextStyle, dot: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        if (dot) Box(Modifier.size(12.dp).background(p.accent, CircleShape))
        TvText(text, style = style, color = p.secondary, uppercase = true, maxLines = 1)
    }
}

/**
 * Чип фото вгорі справа: «ФОТО» + автор (або назва файлу чи сцени), джерело й лічильник «12 / 48»
 * у власній капсулі. Невідомі поля пропускаються; без жодного поля чип не малюється.
 */
@Composable
internal fun AttributionChip(attribution: IdleAttribution, p: IdlePalette, modifier: Modifier = Modifier) {
    if (!IdleOverlayText.hasContent(attribution)) return
    val t = TvShotTheme.typography
    val counter = IdleOverlayText.counter(attribution)
    val headline = attribution.author ?: attribution.title
    val description = IdleOverlayText.description(attribution).asString()
    Row(
        modifier = modifier
            .heightIn(min = 56.dp)
            .background(p.bg, RoundedCornerShape(28.dp))
            .padding(start = 24.dp, end = if (counter != null) 9.dp else 24.dp, top = 9.dp, bottom = 9.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.l),
    ) {
        if (headline != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap)) {
                if (attribution.author != null) TvText(stringResource(R.string.idle_photo_label), style = t.label, color = p.accent, uppercase = true, maxLines = 1)
                TvText(headline, style = t.titleM, color = p.primary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 480.dp))
            }
        }
        if (attribution.source != null) {
            if (headline != null) Box(Modifier.width(2.dp).height(22.dp).background(p.separator))
            TvText(attribution.source.asString(), style = t.meta, color = p.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 360.dp))
        }
        if (counter != null) {
            TvText(
                counter,
                style = t.metaStrong,
                color = p.primary,
                maxLines = 1,
                modifier = Modifier
                    .background(p.panel, RoundedCornerShape(19.dp))
                    .padding(horizontal = TvShotTheme.spacing.m, vertical = TvShotTheme.spacing.s),
            )
        }
    }
}
