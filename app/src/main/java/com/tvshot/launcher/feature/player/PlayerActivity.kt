package com.tvshot.launcher.feature.player

import com.tvshot.launcher.R
import android.content.Intent
import android.os.Bundle
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tvshot.launcher.TvShotApp
import com.tvshot.launcher.core.data.media.EntrySort
import com.tvshot.launcher.core.data.settings.LauncherSettingsState
import com.tvshot.launcher.core.data.settings.resolve
import com.tvshot.launcher.core.design.HintSink
import com.tvshot.launcher.core.design.LocalHintSink
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.feature.input.InputController
import com.tvshot.launcher.feature.input.InputOverlay
import com.tvshot.launcher.feature.input.LocalCursorBusy
import com.tvshot.launcher.feature.input.LocalTypeTargets
import java.time.LocalTime

/**
 * Власний плеєр як обробник `ACTION_VIEW` для відео й аудіо з інших застосунків
 * (файловий менеджер, Медіацентр/DLNA; LN-10.8). Окремий task (`taskAffinity`), тож лаунчер
 * (HOME) не зачіпається; Back закриває Activity й повертає у викликаючий застосунок.
 */
class PlayerActivity : ComponentActivity() {
    private val graph get() = (application as TvShotApp).graph
    private val hintSink = HintSink()
    private val input = InputController(
        onBack = { onBackPressedDispatcher.onBackPressed() },
        replay = { e -> window.decorView.post { window.decorView.dispatchKeyEvent(e) } },
    )

    private var target by mutableStateOf<ExternalTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!accept(intent)) return
        setContent {
            val settings by graph.launcherSettings.settings
                .collectAsStateWithLifecycle(initialValue = LauncherSettingsState())
            val clockTick by graph.clockMonitor.text.collectAsStateWithLifecycle()
            val themeMode = remember(settings.theme, clockTick) { settings.theme.resolve(LocalTime.now()) }
            TvShotTheme(mode = themeMode, accent = settings.accent, animationMode = settings.animationMode) {
                CompositionLocalProvider(
                    LocalHintSink provides hintSink,
                    LocalTypeTargets provides input.typeTargets,
                    LocalCursorBusy provides input.busy,
                ) {
                    Box(Modifier.onPreviewKeyEvent { input.onKey(it.nativeKeyEvent) }) {
                        target?.let { t ->
                            // Новий intent з іншим файлом перестворює плеєр з нуля.
                            key(t) {
                                when (t) {
                                    is ExternalTarget.Video -> VideoPlayerRoute(t.source, EntrySort.NameAsc, graph, ::finish)
                                    is ExternalTarget.Audio -> MusicPlayerRoute(t.source, EntrySort.NameAsc, graph, ::finish)
                                }
                            }
                        }
                        InputOverlay(input, hintSink, settings.uiMode, settings.showHints, canGoBack = true)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        accept(intent)
    }

    /** Розбирає `VIEW`: `true`, якщо плеєр відкрито; інакше показує повідомлення й закриває Activity. */
    private fun accept(intent: Intent): Boolean {
        val uri = intent.data
        val resolved = ExternalMedia.resolve(uri?.scheme, uri?.path, uri?.toString(), intent.type)
        if (resolved == null) {
            Toast.makeText(this, R.string.player_open_failed, Toast.LENGTH_LONG).show()
            finish()
            return false
        }
        target = resolved
        return true
    }

    override fun onStart() {
        super.onStart()
        input.start(this)
    }

    override fun onStop() {
        input.stop()
        super.onStop()
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        input.onMotion(ev)
        return super.dispatchGenericMotionEvent(ev)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        input.onMotion(ev)
        return super.dispatchTouchEvent(ev)
    }
}
