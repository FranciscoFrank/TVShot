package com.tvshot.launcher

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.feature.home.HomeBackground
import com.tvshot.launcher.feature.home.HomeActions
import com.tvshot.launcher.feature.home.HomeScreen
import com.tvshot.launcher.feature.home.HomeViewModel
import com.tvshot.launcher.feature.home.StatusBar
import com.tvshot.launcher.feature.home.rememberSystemSnapshot
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch

/**
 * Єдина Activity лаунчера (HOME). Back на головному екрані нічого не робить (CLAUDE.md §5).
 */
class MainActivity : ComponentActivity() {
    private val graph get() = (application as TvShotApp).graph
    private val vm: HomeViewModel by viewModels { HomeViewModel.factory(graph) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Репозиторій і монітори працюють лише поки екран видимий (STARTED).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.start()
                try {
                    awaitCancellation()
                } finally {
                    vm.stop()
                }
            }
        }
        setContent {
            BackHandler(enabled = true) { /* HOME: нікуди повертатися */ }
            val state by vm.state.collectAsStateWithLifecycle()
            val topBar by vm.topBar.collectAsStateWithLifecycle()
            val actions = remember {
                HomeActions(
                    onTile = { tile -> vm.intentFor(tile)?.let(::launch) },
                    onApp = { entry -> launch(com.tvshot.launcher.core.data.apps.launchIntent(entry)) },
                    onGridFocused = vm::onGridFocused,
                    onPinLast = { vm.pinLastFocused() },
                    onNetwork = { openSettings(Settings.ACTION_WIFI_SETTINGS) },
                    onUsb = { openSettings(Settings.ACTION_INTERNAL_STORAGE_SETTINGS) },
                    onSettings = { /* LN-7: налаштування лаунчера */ },
                    onFocusKey = { vm.focusedKey = it },
                )
            }
            TvShotTheme {
                HomeScreen(
                    state = state,
                    topBar = topBar,
                    loader = graph.imageLoader,
                    actions = actions,
                    // Кожна кнопка пульта відкладає фонові оновлення UI (InputActivity).
                    modifier = Modifier.onPreviewKeyEvent { graph.inputActivity.onInput(); false },
                    background = { HomeBackground(enabled = true) },
                    statusRow = {
                        val snapshot by rememberSystemSnapshot(graph.systemMonitor, graph.inputActivity)
                        StatusBar(snapshot)
                    },
                )
            }
        }
    }

    private fun launch(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "Немає активності для $intent", e)
        } catch (e: SecurityException) {
            Log.w(TAG, "Заборонено запуск $intent", e)
        }
    }

    /** Відкриває екран налаштувань Android; фолбек — загальні налаштування (CLAUDE.md §7). */
    private fun openSettings(action: String) {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val target = if (intent.resolveActivity(packageManager) != null) intent
        else Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        launch(target)
    }

    private companion object {
        const val TAG = "TvShotHome"
    }
}
