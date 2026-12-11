package com.tvshot.launcher.feature.cast

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * «Трансляція» на справжніх даних (LN-11): який приймач є і під якою назвою приставку видно.
 * Перечитується при кожному поверненні на екран (наприклад, після встановлення AirScreen).
 */
@Composable
internal fun CastRoute(onBack: () -> Unit, onOpenReceiver: (CastReceiver) -> Unit) {
    val context = LocalContext.current.applicationContext
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumes++ }
    val state by produceState<CastUiState?>(null, resumes) {
        value = withContext(Dispatchers.IO) { CastEnvironment.read(context) }
    }
    val s = state
    if (s == null) {
        BackHandler(onBack = onBack)
        return
    }
    CastScreen(s, onBack = onBack, onOpenReceiver = { onOpenReceiver(s.receiver) })
}
