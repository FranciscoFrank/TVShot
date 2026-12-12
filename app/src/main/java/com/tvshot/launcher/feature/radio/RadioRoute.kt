package com.tvshot.launcher.feature.radio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.tvshot.launcher.core.data.AppGraph
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val PollMs = 500L

/**
 * «Радіо» на спільному аудіоплеєрі ([AppGraph.audio], LN-27.2): сторінка лише показує й керує,
 * вихід (Back) не зупиняє звук, як і в музичному плеєрі; міні-плеєр у Медіа лишається. Стан
 * опитується раз на 0,5 с лише на STARTED. Станція не вмикається, доки не натиснуто OK.
 */
@Composable
internal fun RadioRoute(graph: AppGraph, onBack: () -> Unit) {
    val audio = graph.audio
    var snapshot by remember { mutableStateOf(audio.radioSnapshot()) }
    val custom by graph.customStations.stations.collectAsStateWithLifecycle(initialValue = emptyList())
    val stations = remember(custom) { RadioStations.all + custom }
    val currentStations by rememberUpdatedState(stations)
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
    val actions = remember(audio, onBack) {
        fun play(station: RadioStation) {
            chosen = station
            audio.openRadio(station)
            snapshot = audio.radioSnapshot()
        }
        RadioActions(
            onBack = onBack,
            onStation = ::play,
            onPlayPause = {
                if (audio.radioSnapshot() == null) play(chosen) else audio.toggle()
                snapshot = audio.radioSnapshot()
            },
            onPrevious = { play(previousIn(currentStations, chosen.slug)) },
            onNext = { play(nextIn(currentStations, chosen.slug)) },
            onAddStation = { key -> scope.launch { graph.customStations.add(key) } },
            onRemoveStation = { station ->
                if (chosen.slug == station.slug) chosen = RadioStations.all.first()
                scope.launch { graph.customStations.remove(station.slug) }
            },
        )
    }
    RadioScreen(selected = chosen, snapshot = snapshot, actions = actions, stations = stations)
}
