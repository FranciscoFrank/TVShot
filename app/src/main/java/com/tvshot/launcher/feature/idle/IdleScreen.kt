package com.tvshot.launcher.feature.idle

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.design.ClockText
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

private const val DESCRIPTION = "Заставка з годинником. Натисніть будь-яку кнопку, щоб повернутися"

/**
 * Заставка «Годинник» (Idle.dc.html). Увесь вміст, крім фонового декору, зсувається на
 * [IdleUiState.shift]. Будь-яка кнопка викликає [IdleActions.onDismiss].
 */
@Composable
fun IdleScreen(state: IdleUiState, actions: IdleActions, modifier: Modifier = Modifier) {
    val p = rememberIdlePalette()
    val t = TvShotTheme.typography
    // Розміри заставки (годинник 240/120 sp, дата 20-24 sp) унікальні для цього екрана: не токени.
    val timeStyle = remember(t) { t.clock.copy(fontSize = 240.sp, lineHeight = 240.sp, letterSpacing = (-6).sp) }
    val dateStyle = remember(t) { t.label.copy(fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = 2.sp) }
    val tempStyle = t.clockS

    IdleSurface(actions.onDismiss, DESCRIPTION, modifier) {
        IdleBackground(p)
        Column(
            Modifier
                .fillMaxSize()
                .burnInShift(state.shift)
                .padding(horizontal = TvShotTheme.spacing.safeHorizontal, vertical = TvShotTheme.spacing.safeVertical),
        ) {
            Spacer(Modifier.weight(1f))
            if (state.showClock) Column(Modifier.padding(start = 120.dp), verticalArrangement = Arrangement.spacedBy(40.dp)) {
                ClockText(state.time, style = timeStyle, color = p.primary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                    if (state.date.isNotEmpty()) {
                        TvText(state.date, style = dateStyle, color = p.accent, uppercase = true, maxLines = 1)
                    }
                    if (state.weather != null) {
                        if (state.date.isNotEmpty()) {
                            Box(Modifier.width(2.dp).height(28.dp).background(p.separator, RoundedCornerShape(1.dp)))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            TvIcon(TvIcons.Cloud, p.secondary, size = 34.dp)
                            TvText(state.weather.temperature, style = tempStyle, color = p.secondary, maxLines = 1)
                            TvText(state.weather.condition, style = t.bodyL, color = p.accent, maxLines = 1)
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (state.nowPlaying != null) NowPlaying(state.nowPlaying, p) else Spacer(Modifier)
                TvText("будь-яка кнопка — повернутися", style = t.meta, color = p.accent, maxLines = 1)
            }
        }
    }
}

/** Пілюля «зараз грає» на обох заставках: радіо або музика. */
@Composable
internal fun NowPlaying(playing: IdleNowPlaying, p: IdlePalette) {
    val radio = playing.radio
    if (radio != null) RadioPill(radio, p) else NowPlayingPill(playing, p)
}

@Composable
private fun NowPlayingPill(playing: IdleNowPlaying, p: IdlePalette) {
    val t = TvShotTheme.typography
    val meta = t.metaS
    Row(
        modifier = Modifier
            .height(72.dp)
            .background(p.panel, RoundedCornerShape(36.dp))
            .padding(start = 14.dp, end = 28.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(Modifier.size(46.dp).background(p.accent, RoundedCornerShape(23.dp)), contentAlignment = Alignment.Center) {
            TvIcon(IdleIcons.Music, p.bg, size = 22.dp)
        }
        TvText(playing.title, style = t.titleM, color = p.primary, maxLines = 1)
        TvText(playing.details, style = meta, color = p.secondary, maxLines = 1)
    }
}

/**
 * Радіо на заставці: та сама пілюля, що й для музики, але монограма станції замість ноти й бейдж
 * «НАЖИВО» замість прогресу. Назва з ICY показується, лише якщо є.
 */
@Composable
private fun RadioPill(radio: IdleRadio, p: IdlePalette) {
    val t = TvShotTheme.typography
    Row(
        modifier = Modifier
            .height(72.dp)
            .background(p.panel, RoundedCornerShape(36.dp))
            .padding(start = 14.dp, end = 28.dp)
            .semantics {
                contentDescription = "Радіо: ${radio.station}" + (radio.icyTitle?.let { ", $it" } ?: "") + ", наживо"
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(Modifier.size(46.dp).background(p.accent, RoundedCornerShape(23.dp)), contentAlignment = Alignment.Center) {
            TvText(radio.mono, style = t.metaStrong, color = p.bg, maxLines = 1)
        }
        TvText(radio.station, style = t.titleM, color = p.primary, maxLines = 1)
        if (radio.icyTitle != null) {
            TvText(radio.icyTitle, style = t.metaS, color = p.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 640.dp))
        }
        TvText(
            "НАЖИВО",
            style = t.label,
            color = p.bg,
            modifier = Modifier.background(p.accent, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 6.dp),
            maxLines = 1,
        )
    }
}

@Preview(name = "Idle light", widthDp = 1920, heightDp = 1080)
@Composable
private fun IdleLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) { IdleScreen(fakeIdleState(), IdleActions.Noop) }
}

@Preview(name = "Idle dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun IdleDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) { IdleScreen(fakeIdleState(), IdleActions.Noop) }
}
