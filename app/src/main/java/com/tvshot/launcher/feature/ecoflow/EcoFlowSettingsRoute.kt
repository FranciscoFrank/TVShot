package com.tvshot.launcher.feature.ecoflow

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.ecoflow.SignInResult
import com.tvshot.launcher.core.data.ecoflow.StationProblem
import com.tvshot.launcher.core.data.ecoflow.StationState
import com.tvshot.launcher.feature.island.EcoFlowIsland
import kotlinx.coroutines.launch
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText

/** Екран станції на справжніх даних; поки він відкритий, з'єднання теж живе — видно стан. */
@Composable
fun EcoFlowSettingsRoute(graph: AppGraph, clockText: String, onBack: () -> Unit) {
    val repo = graph.ecoflowRepository
    val account by graph.ecoflowStore.account.collectAsStateWithLifecycle(initialValue = null)
    val station by repo.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(account, lifecycle) {
        val acc = account ?: return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { repo.watch(acc) }
    }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<UiText?>(null) }
    EcoFlowSettingsScreen(
        state = EcoFlowSettingsState(
            email = account?.email,
            serialNumber = account?.serialNumber,
            status = account?.let { statusText(station) },
            busy = busy,
            error = error,
        ),
        clockText = clockText,
        onSignIn = { email, password, serial ->
            busy = true
            error = null
            scope.launch {
                error = when (val r = repo.signIn(email, password, serial)) {
                    SignInResult.Ok -> null
                    SignInResult.BadCredentials -> UiText.res(R.string.ecoflow_error_bad_credentials)
                    is SignInResult.Failed -> UiText.res(R.string.ecoflow_error_connect, r.message)
                }
                busy = false
            }
        },
        onSignOut = { scope.launch { repo.signOut() } },
        onBack = onBack,
    )
}

/** Рядок стану під формою. */
internal fun statusText(s: StationState): UiText = when {
    s.problem == StationProblem.Auth -> UiText.res(R.string.ecoflow_status_auth)
    s.link.down -> UiText.res(R.string.ecoflow_status_down)
    s.snapshot?.socPercent != null -> UiText.res(R.string.ecoflow_status_connected, s.snapshot.socPercent, EcoFlowIsland.subtitle(s.snapshot))
    s.problem == StationProblem.Network -> UiText.res(R.string.ecoflow_status_network)
    else -> UiText.res(R.string.ecoflow_status_waiting)
}
