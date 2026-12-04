package com.tvshot.launcher

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.core.net.toUri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.tvshot.launcher.core.data.settings.LauncherSettingsState
import com.tvshot.launcher.core.data.settings.resolve
import com.tvshot.launcher.core.design.TvShotTheme
import java.time.LocalTime
import com.tvshot.launcher.feature.home.HomeBackground
import com.tvshot.launcher.feature.home.HomeActions
import com.tvshot.launcher.feature.home.HomeScreen
import com.tvshot.launcher.feature.home.HomeViewModel
import com.tvshot.launcher.feature.home.StatusBar
import com.tvshot.launcher.feature.home.rememberSystemSnapshot
import com.tvshot.launcher.feature.settings.HiddenAppsScreen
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
            val settings by graph.launcherSettings.settings
                .collectAsStateWithLifecycle(initialValue = LauncherSettingsState())
            // Хвилинний тик годинника перераховує автотему (світла/темна за часом доби).
            val clockTick by graph.clockMonitor.text.collectAsStateWithLifecycle()
            val themeMode = remember(settings.theme, clockTick) { settings.theme.resolve(LocalTime.now()) }
            // Тимчасово (до LN-7) шестерня відкриває «Приховані застосунки»; Back повертає на шестерню.
            var showHidden by remember { mutableStateOf(false) }
            var focusGear by remember { mutableStateOf(false) }
            val actions = remember {
                HomeActions(
                    onTile = { tile -> vm.intentFor(tile)?.let(::launch) },
                    onApp = { entry -> launch(com.tvshot.launcher.core.data.apps.launchIntent(entry)) },
                    onPinHint = ::showPinHint,
                    onPin = vm::pin,
                    onUnpin = vm::unpin,
                    onMove = vm::movePinned,
                    onHide = { vm.hide(it.packageName) },
                    onInfo = ::openAppInfo,
                    onUninstall = ::uninstall,
                    onNetwork = { openSettings(Settings.ACTION_WIFI_SETTINGS) },
                    onUsb = { openSettings(Settings.ACTION_INTERNAL_STORAGE_SETTINGS) },
                    onSettings = { showHidden = true },
                    onFocusKey = { vm.focusedKey = it },
                )
            }
            TvShotTheme(mode = themeMode, accent = settings.accent, animationMode = settings.animationMode) {
                if (showHidden) {
                    HiddenAppsScreen(
                        hidden = state.hiddenApps,
                        totalApps = state.totalApps,
                        loader = graph.imageLoader,
                        onShow = vm::unhide,
                        onBack = { showHidden = false; focusGear = true },
                    )
                } else HomeScreen(
                    state = state,
                    topBar = topBar,
                    loader = graph.imageLoader,
                    actions = actions,
                    focusSettingsFirst = focusGear,
                    // Кожна кнопка пульта відкладає фонові оновлення UI (InputActivity).
                    modifier = Modifier.onPreviewKeyEvent { graph.inputActivity.onInput(); false },
                    background = { HomeBackground(enabled = settings.backgroundPattern) },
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

    /** «Закріпити» в сітці лише підказує, як закріпити (повний потік: меню дій на довге OK). */
    private fun showPinHint() {
        Toast.makeText(this, "Утримуйте OK на застосунку, щоб закріпити його", Toast.LENGTH_LONG).show()
    }

    /** Екран «Про застосунок»; фолбек — загальні налаштування (CLAUDE.md §7). */
    private fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri())
        launch(resolvable(intent) ?: Intent(Settings.ACTION_SETTINGS))
    }

    /** Системний діалог видалення; у меню пункт прихований для системних застосунків. */
    private fun uninstall(packageName: String) {
        val uri = "package:$packageName".toUri()
        resolvable(Intent(Intent.ACTION_DELETE, uri))?.let(::launch)
    }

    private fun resolvable(intent: Intent): Intent? =
        intent.takeIf { it.resolveActivity(packageManager) != null }

    private companion object {
        const val TAG = "TvShotHome"
    }
}
