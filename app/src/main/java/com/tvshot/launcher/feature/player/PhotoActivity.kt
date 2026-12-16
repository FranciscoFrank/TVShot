package com.tvshot.launcher.feature.player

import com.tvshot.launcher.R
import androidx.annotation.StringRes
import android.content.Intent
import android.net.Uri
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
import androidx.lifecycle.lifecycleScope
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
import java.io.File
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Наш переглядач фото як обробник `ACTION_VIEW` для зображень з інших застосунків (LN-10.10),
 * замість стокового `com.droidlogic.imageplayer`. Окремий task, як [PlayerActivity]; Back повертає
 * у викликаючий застосунок. `file://` відкриває [PhotoViewerRoute] з гортанням фото папки;
 * `content://` копіюється в кеш (ліміт [MaxContentBytes]) і відкривається як одне фото.
 */
class PhotoActivity : ComponentActivity() {
    private val graph get() = (application as TvShotApp).graph
    private val hintSink = HintSink()
    private val input = InputController(
        onBack = { onBackPressedDispatcher.onBackPressed() },
        replay = { e -> window.decorView.post { window.decorView.dispatchKeyEvent(e) } },
    )

    private var path by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                        path?.let { p ->
                            // Новий intent з іншим фото перестворює переглядач.
                            key(p) { PhotoViewerRoute(p, EntrySort.NameAsc, graph, ::finish) }
                        }
                        InputOverlay(input, hintSink, settings.uiMode, settings.showHints, canGoBack = true)
                    }
                }
            }
        }
        accept(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        accept(intent)
    }

    /** Розбирає `VIEW`: відкриває фото або показує повідомлення й закриває Activity. */
    private fun accept(intent: Intent) {
        val uri = intent.data
        when (val r = ExternalPhotos.resolve(uri?.scheme, uri?.path, uri?.toString(), intent.type)) {
            is ExternalPhoto.File -> path = r.path
            is ExternalPhoto.Content -> lifecycleScope.launch {
                val copy = withContext(Dispatchers.IO) { copyToCache(Uri.parse(r.uri)) }
                if (copy == null) fail(R.string.player_open_failed) else path = copy.absolutePath
            }
            ExternalPhoto.Unsupported -> fail(R.string.player_photo_heic)
            null -> fail(R.string.player_open_failed)
        }
    }

    private fun fail(@StringRes message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        finish()
    }

    /** Блокує потік: викликати з IO. Кеш тримає лише одну копію. */
    private fun copyToCache(uri: Uri): File? = runCatching {
        val dir = File(cacheDir, "view").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val out = File(dir, "photo.img")
        contentResolver.openInputStream(uri)?.use { src ->
            out.outputStream().use { dst ->
                val buf = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val n = src.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > MaxContentBytes) { out.delete(); return@runCatching null }
                    dst.write(buf, 0, n)
                }
            }
            out
        }
    }.getOrNull()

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

    private companion object {
        const val MaxContentBytes = 64L * 1024 * 1024
    }
}
