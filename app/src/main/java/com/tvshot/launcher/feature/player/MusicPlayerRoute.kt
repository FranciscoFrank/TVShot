package com.tvshot.launcher.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.tvshot.launcher.core.data.media.EntrySort
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.R
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.asString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val PollMs = 500L

/** Обкладинка 560 px макета; декодується не більшою, ніж треба. */
private const val CoverPx = 560

/**
 * Аудіоплеєр на реальній черзі папки. Екран лише показує й керує [AudioPlayback]; вихід
 * (Back) не зупиняє музику. Позиція опитується раз на 0,5 с лише на STARTED.
 */
@Composable
internal fun MusicPlayerRoute(path: String, sort: EntrySort, graph: AppGraph, onBack: () -> Unit) {
    val audio = graph.audio
    LaunchedEffect(path) { audio.open(path, sort) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val snapshot by produceState<AudioSnapshot?>(null, audio, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = audio.snapshot()
                delay(PollMs)
            }
        }
    }
    val actions = remember(audio, onBack) {
        MusicPlayerActions(
            onBack = onBack,
            onPlayPause = audio::toggle,
            onSeekTo = audio::seekTo,
            onPrevious = audio::previous,
            onNext = audio::next,
            onShuffle = audio::toggleShuffle,
            onRepeat = audio::cycleRepeat,
            onTrack = audio::select,
        )
    }
    val snap = snapshot
    val error = snap?.error
    if (error != null) {
        Box(Modifier.fillMaxSize().background(TvShotTheme.colors.bg), contentAlignment = Alignment.Center) {
            PlayerErrorPanel(stringResource(R.string.player_error_title), error.asString(), onBack)
        }
        return
    }
    val state = remember(snap, path) { snap?.toUiState() ?: loadingState(path) }
    val trackPath = snap?.queue?.getOrNull(snap.currentIndex)?.id ?: path
    val context = LocalContext.current.applicationContext
    val cover by produceState<ImageBitmap?>(null, trackPath) {
        value = withContext(Dispatchers.IO) { loadAudioCover(context, trackPath, CoverPx) }?.asImageBitmap()
    }
    MusicPlayerScreen(state, actions, cover = cover)
}

private fun AudioSnapshot.toUiState() = MusicPlayerUiState(
    pathLabel = folder,
    title = title,
    artist = artist,
    techMeta = techMeta,
    positionMs = positionMs,
    durationMs = durationMs,
    playing = playing,
    shuffle = shuffle,
    repeat = repeat,
    queue = queue,
    currentIndex = currentIndex,
)

/** Поки черга читається з диска: назва файлу без черги й без заглушки обкладинки-підпису. */
private fun loadingState(path: String): MusicPlayerUiState {
    return MusicPlayerUiState(
        pathLabel = sourceFolderLabel(path),
        title = titleFromFileName(sourceName(path)),
        artist = UiText.Empty,
        techMeta = UiText.Empty,
        positionMs = 0L,
        durationMs = 0L,
        playing = false,
        queue = emptyList(),
        currentIndex = 0,
    )
}
