package com.tvshot.launcher.feature.idle

import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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


/**
 * Заставка «Годинник» (Idle.dc.html). Ліворуч годинник, праворуч на одній лінії з його низом картка
 * «зараз грає» (LN-12.18; лише коли щось грає). Увесь вміст, крім фонового декору, зсувається на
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

    IdleSurface(actions.onDismiss, stringResource(R.string.idle_clock_description), modifier) {
        IdleBackground(p)
        Column(
            Modifier
                .fillMaxSize()
                .burnInShift(state.shift)
                .padding(horizontal = TvShotTheme.spacing.safeHorizontal, vertical = TvShotTheme.spacing.safeVertical),
        ) {
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth().padding(horizontal = 120.dp), verticalAlignment = Alignment.Bottom) {
                if (state.showClock) Column(verticalArrangement = Arrangement.spacedBy(40.dp)) {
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
                Spacer(Modifier.weight(1f).widthIn(min = 40.dp))
                // Без фото підкладка `panel`: картка видна на фоні `idleBg`, декор крізь неї не просвічує.
                if (state.nowPlaying != null) NowPlayingCard(state.nowPlaying, p, background = p.panel, labelStyle = dateStyle)
            }
            Spacer(Modifier.weight(1f))
            TvText(
                stringResource(R.string.idle_dismiss_hint),
                modifier = Modifier.align(Alignment.End),
                style = t.meta,
                color = p.accent,
                maxLines = 1,
            )
        }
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
