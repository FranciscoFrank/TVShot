package com.tvshot.launcher.feature.cast.miracast

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.SurfaceView
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tvshot.launcher.R
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.feature.cast.CastLogic
import kotlinx.coroutines.delay

/**
 * Власний приймач Miracast (LN-11.7, лише збірка `system`): екран очікування за макетом і
 * трансляція поверх апаратного шару `amvideo`. Окремий процес `:miracast`: збій нативного
 * приймача не валить лаунчер. Приймач живе, поки відкрито цей екран (як стоковий).
 */
class MiracastActivity : ComponentActivity() {
    private val vm: MiracastViewModel by viewModels()

    /** Скільки разів показати плашку трансляції (Back чи OK під час трансляції). */
    private var plateRequests by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val theme = MiracastSupport.theme(intent)
        MiracastSession.theme = theme
        setContent {
            TvShotTheme(mode = theme.mode, accent = theme.accent, animationMode = theme.animation) {
                val phase by vm.phase.collectAsStateWithLifecycle()
                val prefs by vm.prefs.collectAsStateWithLifecycle()
                val ended by vm.ended.collectAsStateWithLifecycle()
                KeepScreenOn(prefs.keepScreenOn || phase != MiracastPhase.Waiting)
                LaunchedEffect(ended) {
                    if (ended == null) return@LaunchedEffect
                    vm.consumeEnded()
                    if (prefs.after == MiracastAfter.Home) goHome()
                }
                when (val p = phase) {
                    MiracastPhase.Waiting -> {
                        val state by vm.waiting.collectAsStateWithLifecycle()
                        MiracastWaitingScreen(state, remember { actions() })
                    }
                    is MiracastPhase.Connecting -> MiracastConnectingScreen(p.source.name, p.step)
                    is MiracastPhase.Casting -> CastingLayer(p.source.name, stringResource(R.string.cast_casting_hint), plateRequests)
                    is MiracastPhase.Lost -> {
                        LaunchedEffect(p) {
                            delay(MiracastRequestLogic.LOST_AUTO_RETURN_S * 1000L)
                            if (prefs.after == MiracastAfter.Home) goHome() else vm.dismissLost()
                        }
                        MiracastLostScreen(
                            title = MiracastRequestLogic.lostTitle(p.source?.name, p.reason),
                            reason = MiracastRequestLogic.lostReason(p.reason),
                            onRetry = vm::dismissLost,
                            onHome = ::goHome,
                        )
                    }
                }
            }
        }
    }

    private fun actions() = MiracastWaitingActions(
        onBack = ::finish,
        onRename = vm::rename,
        onToggleConfirm = vm::toggleConfirm,
        onRemoveTrusted = vm::removeTrusted,
        onToggleAfter = vm::toggleAfter,
        onToggleKeepScreenOn = vm::toggleKeepScreenOn,
        onEnableWifi = vm::enableWifi,
        onToggleReceive = vm::toggleReceive,
        onOpenAirScreen = {
            packageManager.getLaunchIntentForPackage(CastLogic.AIRSCREEN)?.let { runCatching { startActivity(it) } }
        },
    )

    /**
     * Під час трансляції Back не закриває екран одразу (випадкове натискання не обриває її, макет
     * MiracastStates): перше натискання показує плашку, друге поки вона видна чи утримання —
     * завершує. Під час підключення Back одразу скасовує спробу.
     */
    // Жестів «назад» на API 23 немає, а утримання Back колбеки OnBackPressed не бачать.
    // RestrictedApi: перевизначення dispatchKeyEvent позначене в androidx.core як внутрішнє, хоча це метод Activity.
    @SuppressLint("GestureBackNavigation", "RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val phase = vm.phase.value
        if (phase == MiracastPhase.Waiting || phase is MiracastPhase.Lost) return super.dispatchKeyEvent(event)
        when (event.keyCode) {
            KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> {
                val held = event.action == KeyEvent.ACTION_DOWN && event.repeatCount > 0 &&
                    event.eventTime - event.downTime >= HOLD_TO_STOP_MS
                if (held) {
                    stop()
                } else if (event.action == KeyEvent.ACTION_UP) {
                    val again = event.eventTime - lastBackUp < PLATE_MS
                    lastBackUp = event.eventTime
                    when {
                        stopping -> Unit
                        phase is MiracastPhase.Connecting || again -> stop()
                        else -> plateRequests++
                    }
                    stopping = false
                }
                return true
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                if (event.action == KeyEvent.ACTION_UP) plateRequests++
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private var stopping = false
    private var lastBackUp = 0L

    private fun stop() {
        if (stopping) return
        stopping = true
        lastBackUp = 0L
        vm.disconnect()
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    @Composable
    private fun KeepScreenOn(on: Boolean) {
        LaunchedEffect(on) {
            if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private companion object {
        const val HOLD_TO_STOP_MS = 800L
    }
}

/**
 * Трансляція: `SurfaceView` пробиває у вікні «дірку» до апаратного шару `amvideo`, де нативний
 * приймач малює картинку. Плашка з назвою джерела — 4 с на старті й після OK/Back. Повні стани
 * (кроки підключення, «Зв'язок втрачено») — LN-11.8.
 */
@Composable
private fun CastingLayer(source: String, hint: String, plateRequests: Int) {
    var shown by remember { mutableIntStateOf(0) }
    LaunchedEffect(plateRequests) {
        shown++
        delay(PLATE_MS)
        shown--
    }
    Box(Modifier.fillMaxSize()) {
        AndroidView(factory = { SurfaceView(it) }, modifier = Modifier.fillMaxSize())
        if (shown > 0) {
            val c = TvShotTheme.colors
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 72.dp, vertical = 56.dp)
                    .background(c.surface, RoundedCornerShape(22.dp))
                    .padding(horizontal = 26.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TvText(source, style = TvShotTheme.typography.title, color = c.text)
                TvText(hint, style = TvShotTheme.typography.meta, color = c.textMuted)
            }
        }
    }
}

private const val PLATE_MS = 4_000L
