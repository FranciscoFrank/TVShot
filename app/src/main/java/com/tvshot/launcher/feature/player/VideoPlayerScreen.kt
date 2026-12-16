package com.tvshot.launcher.feature.player

import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

private val PanelShape = RoundedCornerShape(Radii.cardLarge)

/**
 * Накладка відеоплеєра (макет Video). Стартовий фокус: Пауза/Відтворити. ↑ веде на смужку
 * перемотування (◀/▶ зсувають позицію), ↓ повертає до кнопок. Поки накладка схована
 * ([VideoPlayerUiState.controlsVisible] = false), будь-яка клавіша її показує.
 * [background] — шар відео під накладкою (за замовчуванням заглушка кадру).
 */
@Composable
fun VideoPlayerScreen(
    state: VideoPlayerUiState,
    actions: VideoPlayerActions,
    modifier: Modifier = Modifier,
    background: @Composable BoxScope.() -> Unit = { VideoScenePlaceholder() },
) {
    val c = TvShotTheme.colors
    val sp = TvShotTheme.spacing
    BackHandler(onBack = actions.onBack)
    Box(modifier.fillMaxSize().background(c.idleBg)) {
        background()
        if (state.controlsVisible) {
            val playRequester = remember { FocusRequester() }
            RequestInitialFocus(playRequester)
            if (state.resumeFromMs != null) {
                ResumeChip(
                    resumeFromMs = state.resumeFromMs,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = sp.safeHorizontal, top = sp.safeVertical),
                )
            }
            ControlPanel(
                state = state,
                actions = actions,
                playRequester = playRequester,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = sp.safeHorizontal, end = sp.safeHorizontal, bottom = sp.safeVertical),
            )
        } else {
            val catcher = remember { FocusRequester() }
            val controlsHint = stringResource(R.string.player_video_description)
            RequestInitialFocus(catcher)
            Box(
                Modifier
                    .fillMaxSize()
                    .focusRequester(catcher)
                    .onPreviewKeyEvent { e ->
                        // Back і гучність не показують накладку: Back має закрити плеєр (§5).
                        if (passesHiddenControls(e.nativeKeyEvent.keyCode)) return@onPreviewKeyEvent false
                        if (e.type == KeyEventType.KeyDown) {
                            when (e.nativeKeyEvent.keyCode) {
                                android.view.KeyEvent.KEYCODE_DPAD_LEFT -> actions.onSkipBack()
                                android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> actions.onSkipForward()
                            }
                            actions.onShowControls()
                        }
                        true
                    }
                    .focusable()
                    .semantics { contentDescription = controlsHint },
            )
        }
    }
}

@Composable
private fun ResumeChip(resumeFromMs: Long, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val strong = TvShotTheme.typography.metaStrong
    val description = stringResource(R.string.player_resume_description, formatClock(resumeFromMs))
    Row(
        modifier = modifier
            .height(60.dp)
            .background(c.surface, RoundedCornerShape(Radii.cardLarge))
            .padding(start = 18.dp, end = 24.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = description
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TvIcon(PlayerIcons.Back10, c.text, size = 24.dp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TvText(stringResource(R.string.player_resume_label), style = t.body, color = c.text)
            TvText(formatClock(resumeFromMs), style = strong, color = c.text)
        }
        TvText(stringResource(R.string.player_resume_hint), style = t.meta, color = c.textMuted)
    }
}

@Composable
private fun ControlPanel(
    state: VideoPlayerUiState,
    actions: VideoPlayerActions,
    playRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val strong = TvShotTheme.typography.metaStrong
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(c.surface, PanelShape)
            .padding(horizontal = 36.dp, vertical = 30.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TvText(state.title, style = t.titleL, maxLines = 1)
                TvText(state.meta.asString(), style = t.meta, color = c.textMuted, maxLines = 1)
            }
            if (state.endsAtLabel != null) {
                TvText(state.endsAtLabel.asString(), style = t.meta, color = c.textMuted, maxLines = 1)
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            TvText(formatClock(state.positionMs), style = strong, color = c.text)
            SeekBar(
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                onSeekTo = actions.onSeekTo,
                contentDescription = stringResource(R.string.player_seek),
                modifier = Modifier.weight(1f),
                baseStepMs = state.seekStepMs,
            )
            TvText(formatClock(state.durationMs), style = t.meta, color = c.textMuted)
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                RoundControl(PlayerIcons.Previous, stringResource(R.string.player_previous), actions.onPrevious)
                RoundControl(PlayerIcons.Back10, stringResource(R.string.player_skip_back, (state.seekStepMs / 1000).toInt()), actions.onSkipBack)
                RoundControl(
                    icon = if (state.playing) PlayerIcons.Pause else PlayerIcons.Play,
                    contentDescription = stringResource(if (state.playing) R.string.player_pause else R.string.player_play),
                    onClick = actions.onPlayPause,
                    primary = true,
                    size = 76.dp,
                    iconSize = 34.dp,
                    focusRequester = playRequester,
                )
                RoundControl(PlayerIcons.Forward10, stringResource(R.string.player_skip_forward, (state.seekStepMs / 1000).toInt()), actions.onSkipForward)
                RoundControl(PlayerIcons.Next, stringResource(R.string.player_next), actions.onNext)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PillControl(PlayerIcons.Volume, stringResource(R.string.player_pill_audio), state.audioValue.asString(), actions.onAudio)
                PillControl(PlayerIcons.Subtitles, stringResource(R.string.player_pill_subtitles), state.subtitlesValue.asString(), actions.onSubtitles)
                PillControl(PlayerIcons.Speed, stringResource(R.string.player_pill_speed), state.speedValue.asString(), actions.onSpeed)
            }
        }
    }
}

/** Демо-обгортка для прев'ю: стан у `remember`, щоб ◀/▶ справді зсували позицію. */
@Composable
private fun VideoPlayerDemo(mode: ThemeMode) {
    TvShotTheme(mode = mode) {
        var s by remember { mutableStateOf(fakeVideoPlayerState()) }
        val actions = remember {
            VideoPlayerActions(
                onPlayPause = { s = s.copy(playing = !s.playing) },
                onSeekTo = { s = s.copy(positionMs = it) },
            )
        }
        VideoPlayerScreen(s, actions)
    }
}

@Preview(name = "Video light", widthDp = 1920, heightDp = 1080)
@Composable
private fun VideoPlayerLightPreview() = VideoPlayerDemo(ThemeMode.Light)

@Preview(name = "Video dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun VideoPlayerDarkPreview() = VideoPlayerDemo(ThemeMode.Dark)

/**
 * Клавіші, які прихована накладка не перехоплює: Back закриває плеєр одразу, а гучність
 * обробляє система. Решта клавіш лише показує накладку.
 */
internal fun passesHiddenControls(keyCode: Int): Boolean = when (keyCode) {
    android.view.KeyEvent.KEYCODE_BACK,
    android.view.KeyEvent.KEYCODE_ESCAPE,
    android.view.KeyEvent.KEYCODE_VOLUME_UP,
    android.view.KeyEvent.KEYCODE_VOLUME_DOWN,
    android.view.KeyEvent.KEYCODE_VOLUME_MUTE,
    -> true
    else -> false
}
