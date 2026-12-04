package com.tvshot.launcher.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tvshot.launcher.core.system.InputActivity
import com.tvshot.launcher.core.system.SystemMonitor
import com.tvshot.launcher.core.system.SystemSnapshot
import com.tvshot.launcher.core.system.deferWhileActive
import kotlinx.coroutines.flow.Flow

/**
 * Збирає `monitor.samples()` лише коли життєвий цикл не нижче STARTED: поза екраном (HOME закрито
 * іншим застосунком) опитування `/proc` зупиняється. Поки користувач натискає кнопки, нові знімки
 * відкладаються ([deferWhileActive]), щоб оновлення на низькій частоті CPU не збігалося з рухом
 * фокуса. До першого знімка значення `null`.
 */
@Composable
fun rememberSystemSnapshot(monitor: SystemMonitor, input: InputActivity): State<SystemSnapshot?> {
    val flow: Flow<SystemSnapshot?> = remember(monitor, input) { monitor.samples().deferWhileActive(input) }
    return flow.collectAsStateWithLifecycle(
        initialValue = null,
        minActiveState = Lifecycle.State.STARTED,
    )
}
