package com.tvshot.launcher.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.R
import com.tvshot.launcher.core.design.ProgressTrack
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/**
 * Міні-плеєр екрана Медіа (макет Media, нижня смуга 88 dp): значок, назва, час, прогрес і
 * кнопки Пауза / Наступний. Фокусуються лише кнопки; група пам'ятає останню.
 */
@Composable
fun MiniPlayer(
    state: MiniPlayerState,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val title = t.bodyStrong
    val playRequester = remember { FocusRequester() }
    val shape = RoundedCornerShape(Radii.panel)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(88.dp)
            .background(c.surface, shape)
            .border(2.dp, c.outline, shape)
            .padding(start = 18.dp, end = 28.dp)
            .focusRestorer(playRequester),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Box(
            Modifier.size(56.dp).background(c.soft, RoundedCornerShape(Radii.plate)),
            contentAlignment = Alignment.Center,
        ) {
            TvIcon(PlayerIcons.Music, c.text, size = 26.dp)
        }
        Column(Modifier.width(300.dp), verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap)) {
            TvText(state.title, style = title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            TvText(state.subtitle.asString(), style = t.meta, color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        TvText(formatClock(state.positionMs), style = t.meta, color = c.text)
        ProgressTrack(
            fraction = fractionOf(state.positionMs, state.durationMs),
            trackColor = c.outline,
            fillColor = c.mid,
            modifier = Modifier.weight(1f),
        )
        TvText(formatClock(state.durationMs), style = t.meta, color = c.textMuted)
        RoundControl(
            icon = if (state.playing) PlayerIcons.Pause else PlayerIcons.Play,
            contentDescription = stringResource(if (state.playing) R.string.player_pause else R.string.player_play),
            onClick = onPlayPause,
            primary = true,
            size = 52.dp,
            iconSize = 22.dp,
            focusRequester = playRequester,
        )
        RoundControl(
            icon = PlayerIcons.Next,
            contentDescription = stringResource(R.string.player_next_track),
            onClick = onNext,
            size = 52.dp,
            iconSize = 22.dp,
        )
    }
}
