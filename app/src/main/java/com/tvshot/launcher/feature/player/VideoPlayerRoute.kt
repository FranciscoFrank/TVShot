package com.tvshot.launcher.feature.player

import android.view.KeyEvent
import android.view.SurfaceView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tvshot.launcher.core.data.media.EntrySort
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.feature.island.IslandBadge
import com.tvshot.launcher.feature.island.rememberIslandState
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.asString
import kotlinx.coroutines.delay

/** Через скільки секунд бездіяльності під час відтворення накладка ховається. */
private const val ControlsHideMs = 5_000L

/**
 * Відеоплеєр на реальному файлі: ExoPlayer живе між STARTED і STOPPED екрана (на STOP позиція
 * зберігається, декодер звільняється), накладка ховається за 5 с без кнопок.
 */
@Composable
internal fun VideoPlayerRoute(path: String, sort: EntrySort, graph: AppGraph, onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val playback = remember(path) {
        VideoPlayback(context, graph.playbackPositions, graph.mediaBrowser, scope, path, sort)
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(playback, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> playback.start()
                Lifecycle.Event.ON_STOP -> playback.stop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            playback.stop()
        }
    }

    val ui = playback.ui
    var activity by remember { mutableIntStateOf(0) }
    LaunchedEffect(ui.controlsVisible, ui.playing, activity, playback.error) {
        if (ui.controlsVisible && ui.playing && playback.error == null) {
            delay(ControlsHideMs)
            playback.hideControls()
        }
    }
    val actions = remember(playback, onBack) {
        VideoPlayerActions(
            onBack = onBack,
            onPlayPause = playback::playPause,
            onSeekTo = playback::seekTo,
            onSkipBack = { playback.skip(-10_000L) },
            onSkipForward = { playback.skip(10_000L) },
            onPrevious = playback::previous,
            onNext = playback::next,
            onAudio = playback::cycleAudio,
            onSubtitles = playback::cycleSubtitles,
            onSpeed = playback::cycleSpeed,
            onShowControls = playback::showControls,
        )
    }
    val c = TvShotTheme.colors
    val error = playback.error
    if (error != null) {
        Box(Modifier.fillMaxSize().background(c.idleBg), contentAlignment = Alignment.Center) {
            PlayerErrorPanel(stringResource(R.string.player_error_title), error.asString(), onBack)
        }
        return
    }
    val island by rememberIslandState(graph)
    Box(
        Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                activity++
                when (e.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> { playback.playPause(); playback.showControls(); true }
                    KeyEvent.KEYCODE_MEDIA_PLAY -> { playback.play(); true }
                    KeyEvent.KEYCODE_MEDIA_PAUSE -> { playback.pause(); true }
                    KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> { playback.skip(30_000L); true }
                    KeyEvent.KEYCODE_MEDIA_REWIND -> { playback.skip(-10_000L); true }
                    else -> false
                }
            },
    ) {
        VideoPlayerScreen(
            state = ui,
            actions = actions,
            background = {
                AndroidView(
                    factory = { ctx -> SurfaceView(ctx).also(playback::attachSurface) },
                    onRelease = { playback.attachSurface(null) },
                    modifier = Modifier.fillMaxSize(),
                )
            },
        )
        // LN-25.5: тривога поверх відео лише значком.
        IslandBadge(island)
        playback.cue?.let { text ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                val textColor = if (c.mode == ThemeMode.Light) c.bg else c.text
                TvText(
                    text,
                    modifier = Modifier
                        .padding(horizontal = 200.dp)
                        .padding(bottom = if (ui.controlsVisible) 340.dp else 90.dp)
                        .background(c.idleBg.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    style = TvShotTheme.typography.titleM.copy(textAlign = TextAlign.Center),
                    color = textColor,
                    maxLines = 3,
                )
            }
        }
    }
}
