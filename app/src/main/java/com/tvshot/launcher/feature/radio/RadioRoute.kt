package com.tvshot.launcher.feature.radio

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.system.SleepTimerLogic
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.tvshot.launcher.core.i18n.asString

private const val PollMs = 500L

/** Як часто питаємо o.tavr.media (макет радить 5 с, але приставка слабка, тож рідше). */
private const val OnAirRefreshMs = 20_000L

/**
 * «Радіо» на спільному аудіоплеєрі ([AppGraph.audio], LN-27.2): сторінка лише показує й керує,
 * вихід (Back) не зупиняє звук, як і в музичному плеєрі; міні-плеєр у Медіа лишається. Стан
 * опитується раз на 0,5 с лише на STARTED. Станція не вмикається, доки не натиснуто OK.
 * Обране й історія (LN-27.3) живуть у DataStore; «зараз в ефірі» тягнемо з o.tavr.media лише на STARTED.
 */
@Composable
internal fun RadioRoute(graph: AppGraph, onBack: () -> Unit, onClip: (Intent) -> Unit = {}) {
    val audio = graph.audio
    var snapshot by remember { mutableStateOf(audio.radioSnapshot()) }
    val custom by graph.customStations.stations.collectAsStateWithLifecycle(initialValue = emptyList())
    val favorites by graph.radioLists.favorites.collectAsStateWithLifecycle(initialValue = emptyList())
    val recent by graph.radioLists.recent.collectAsStateWithLifecycle(initialValue = emptyList())
    val stations = remember(custom) { RadioStations.all + custom }
    val currentStations by rememberUpdatedState(stations)
    var tab by remember { mutableStateOf(RadioTab.All) }
    val shown = remember(tab, stations, favorites, recent) { RadioLists.forTab(tab, stations, favorites, recent) }
    val currentShown by rememberUpdatedState(shown)
    var chosen by remember { mutableStateOf(snapshot?.station ?: RadioStations.all.first()) }
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(audio, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                snapshot = audio.radioSnapshot()
                delay(PollMs)
            }
        }
    }

    // «Зараз в ефірі»: лише для станції, що звучить, і лише поки сторінку видно.
    val airStation = snapshot?.station
    var onAir by remember { mutableStateOf<OnAir?>(null) }
    LaunchedEffect(airStation?.slug, lifecycle) {
        onAir = null
        val channel = airStation?.channel ?: return@LaunchedEffect
        val name = airStation.name
        var failures = 0
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val fetched = withContext(Dispatchers.IO) { runCatching { graph.tavrMedia.fetch(channel, name) }.getOrNull() }
                failures = TavrMedia.nextFailures(failures, fetched != null)
                if (fetched != null) onAir = fetched else if (TavrMedia.shouldHide(failures)) onAir = null
                delay(OnAirRefreshMs)
            }
        }
    }
    // Лічильник «зіграно»: раз на секунду, лише поки є трек і сторінку видно.
    var elapsed by remember { mutableStateOf<String?>(null) }
    val startedAt = onAir?.current?.stime
    LaunchedEffect(startedAt, lifecycle) {
        elapsed = null
        if (startedAt == null) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val text = TavrMedia.elapsedSeconds(startedAt, System.currentTimeMillis())?.let(TavrMedia::formatElapsed)
                if (text != elapsed) elapsed = text
                delay(1_000L)
            }
        }
    }

    // SmartTube (чи інший обробник посилання) шукаємо один раз на сторінку, поза головним потоком.
    val context = LocalContext.current
    var clipPackage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(context) { clipPackage = withContext(Dispatchers.IO) { ClipLogic.resolvePackage(context) } }
    val clipTrack = if (clipPackage != null && snapshot?.phase == RadioPhase.Playing) ClipLogic.pick(onAir) else null
    val currentClipPackage by rememberUpdatedState(clipPackage)
    val currentOnClip by rememberUpdatedState(onClip)

    val actions = remember(audio, onBack) {
        /** Список для «наступна/попередня»: вкладка, якщо поточна станція в ній, інакше всі. */
        fun cycle(): List<RadioStation> =
            currentShown.takeIf { list -> list.any { it.slug == chosen.slug } } ?: currentStations
        fun play(station: RadioStation) {
            chosen = station
            audio.openRadio(station)
            snapshot = audio.radioSnapshot()
            scope.launch { graph.radioLists.recordPlayed(station.slug) }
        }
        RadioActions(
            onBack = onBack,
            onStation = ::play,
            onPlayPause = {
                if (audio.radioSnapshot() == null) play(chosen) else audio.toggle()
                snapshot = audio.radioSnapshot()
            },
            onPrevious = { play(previousIn(cycle(), chosen.slug)) },
            onNext = { play(nextIn(cycle(), chosen.slug)) },
            onAddStation = { key -> scope.launch { graph.customStations.add(key) } },
            onRemoveStation = { station ->
                if (chosen.slug == station.slug) chosen = RadioStations.all.first()
                scope.launch {
                    graph.customStations.remove(station.slug)
                    graph.radioLists.forget(station.slug)
                }
            },
            onTab = { tab = it },
            onToggleFavorite = { station -> scope.launch { graph.radioLists.toggleFavorite(station.slug) } },
            onClip = { track ->
                val pkg = currentClipPackage
                if (pkg != null && ClipLogic.isValidId(track.video)) {
                    // Тиша перед кліпом: радіо на паузу, щоб звук не накладався.
                    val phase = audio.radioSnapshot()?.phase
                    if (phase == RadioPhase.Playing || phase == RadioPhase.Loading) audio.toggle()
                    snapshot = audio.radioSnapshot()
                    currentOnClip(ClipLogic.intent(track.video, pkg))
                }
            },
            onSleepTimer = {
                val timer = graph.sleepTimer
                when (val minutes = SleepTimerLogic.cycle(timer.remaining.value)) {
                    null -> timer.cancel()
                    else -> timer.start(minutes)
                }
            },
        )
    }
    // Залишок таймера сну (LN-27.7) оновлюється раз на хвилину, лише поки сторінка видима.
    val sleepLeft by graph.sleepTimer.remaining.collectAsStateWithLifecycle()
    LaunchedEffect(lifecycle) { lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { graph.sleepTimer.trackWhileVisible() } }
    RadioScreen(
        selected = chosen,
        snapshot = snapshot,
        actions = actions,
        stations = stations,
        tab = tab,
        shown = shown,
        favorites = favorites.toSet(),
        onAir = onAir,
        elapsed = elapsed,
        sleepTimerText = sleepLeft?.let { SleepTimerLogic.label(it).asString() },
        clipTrack = clipTrack,
    )
}
