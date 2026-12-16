package com.tvshot.launcher.feature.cast.miracast

import android.accessibilityservice.AccessibilityService
import android.content.res.Resources
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.tvshot.launcher.R
import com.tvshot.launcher.core.design.TvShotTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Запит на підключення Miracast (LN-11.8, стан 1). Вхідне з'єднання Wi-Fi Direct система показує
 * власним діалогом «Запрошення на з'єднання» (`WifiP2pServiceImpl`), і API, щоб його замінити, немає.
 * Ця служба спеціальних можливостей знаходить той діалог, кладе поверх нього наш запит (вікно
 * `TYPE_ACCESSIBILITY_OVERLAY`, вище за системні) і натискає в ньому «Прийняти» чи «Відхилити».
 * Довірені пристрої й режим «Не питати» приймаються одразу, без нашого вікна.
 *
 * Увімкнена лише поки працює наш приймач ([MiracastAccess]); живе в процесі `:miracast`.
 */
class MiracastRequestService : AccessibilityService() {
    private val main = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var overlay: Overlay? = null

    /** Пристрій, на чий діалог ми вже відповіли чи показали запит: не реагувати двічі. */
    private var handling = false

    override fun onServiceConnected() {
        Log.i(TAG, "request service on")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOWS_CHANGED,
            -> main.post(::check)
        }
    }

    override fun onInterrupt() = Unit

    /** Чи видно системний діалог запрошення: з'явився — відповідаємо, зник — прибираємо наш запит. */
    private fun check() {
        val dialog = findInvitation()
        if (dialog == null) {
            if (handling) {
                handling = false
                hideOverlay()
            }
            return
        }
        if (handling) return
        handling = true
        val shownName = dialog.findAccessibilityNodeInfosByViewId("android:id/value").firstOrNull()?.text?.toString()
        val peer = MiracastSession.invited
        val name = peer?.name?.takeIf { it.isNotBlank() } ?: shownName?.takeIf { it.isNotBlank() } ?: getString(R.string.cast_device_unknown)
        scope.launch {
            val prefs = MiracastPrefsStore(applicationContext).prefs.first()
            when (MiracastRequestLogic.decide(prefs.confirm, prefs.trusted, peer?.address)) {
                MiracastRequestLogic.Decision.Accept -> press(accept = true)
                MiracastRequestLogic.Decision.Ask -> showOverlay(name, peer)
            }
        }
    }

    /**
     * Корінь діалогу запрошення: вікно системи (`android`) з рядками `android:id/info` і заголовком
     * `wifi_p2p_invitation_to_connect_title` мовою системи. Шукаємо в усіх вікнах: поки видно наш
     * запит, активне — воно, а не системний діалог.
     */
    private fun findInvitation(): AccessibilityNodeInfo? {
        val title = invitationTitle
        for (w in windows) {
            val root = w.root ?: continue
            if (root.packageName?.toString() != "android") continue
            val hasInfo = root.findAccessibilityNodeInfosByViewId("android:id/info").isNotEmpty()
            val hasButton = root.findAccessibilityNodeInfosByViewId("android:id/button1").isNotEmpty()
            val titled = title != null && root.findAccessibilityNodeInfosByText(title).isNotEmpty()
            if (hasButton && (hasInfo || titled)) return root
        }
        return null
    }

    private val invitationTitle: String? by lazy {
        val r = Resources.getSystem()
        val id = r.getIdentifier("wifi_p2p_invitation_to_connect_title", "string", "android")
        if (id != 0) r.getString(id) else null
    }

    /** Натиснути кнопку системного діалогу: `button1` — «Прийняти», `button2` — «Відхилити». */
    private fun press(accept: Boolean) {
        val button = findInvitation()
            ?.findAccessibilityNodeInfosByViewId(if (accept) "android:id/button1" else "android:id/button2")
            ?.firstOrNull()
        val ok = button?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
        Log.i(TAG, "invitation ${if (accept) "accept" else "decline"}: $ok")
    }

    private fun showOverlay(name: String, peer: TrustedDevice?) {
        if (overlay != null) return
        val o = Overlay(name) { accept, trust ->
            if (accept && trust && peer != null && peer.address.isNotBlank()) {
                scope.launch {
                    MiracastPrefsStore(applicationContext).update { it.copy(trusted = MiracastTrust.add(it.trusted, peer)) }
                }
            }
            hideOverlay()
            press(accept)
        }
        overlay = o
        o.show()
    }

    private fun hideOverlay() {
        overlay?.dismiss()
        overlay = null
    }

    override fun onDestroy() {
        hideOverlay()
        scope.cancel()
        super.onDestroy()
    }

    /**
     * Вікно запиту поверх усього. ComposeView поза Activity потребує власників життєвого циклу й
     * збереженого стану: даємо мінімальних.
     */
    private inner class Overlay(private val name: String, private val answer: (accept: Boolean, trust: Boolean) -> Unit) :
        LifecycleOwner, SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val saved = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry

        private val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        private var view: View? = null
        private var secondsLeft by mutableIntStateOf(MiracastRequestLogic.AUTO_DECLINE_S)
        private var trust by mutableStateOf(false)
        private var answered = false

        private val tick = object : Runnable {
            override fun run() {
                secondsLeft--
                if (secondsLeft <= 0) reply(false) else main.postDelayed(this, 1_000L)
            }
        }

        fun show() {
            saved.performRestore(null)
            registry.currentState = Lifecycle.State.RESUMED
            val theme = MiracastSession.theme
            val root = object : FrameLayout(this@MiracastRequestService) {
                // Back на пульті — «Відхилити», як скасування системного діалогу.
                override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                    if (event.keyCode == KeyEvent.KEYCODE_BACK || event.keyCode == KeyEvent.KEYCODE_ESCAPE) {
                        if (event.action == KeyEvent.ACTION_UP) reply(false)
                        return true
                    }
                    return super.dispatchKeyEvent(event)
                }
            }
            root.setViewTreeLifecycleOwner(this@Overlay)
            root.setViewTreeSavedStateRegistryOwner(this@Overlay)
            val compose = ComposeView(this@MiracastRequestService).apply {
                setContent {
                    TvShotTheme(
                        mode = theme?.mode ?: com.tvshot.launcher.core.design.ThemeMode.Light,
                        accent = theme?.accent ?: com.tvshot.launcher.core.design.Accent.Olive,
                        animationMode = theme?.animation ?: com.tvshot.launcher.core.design.AnimationMode.Light,
                    ) {
                        MiracastRequestCard(
                            name = name,
                            secondsLeft = secondsLeft,
                            trust = trust,
                            onTrust = { trust = !trust },
                            onAccept = { reply(true) },
                            onDecline = { reply(false) },
                        )
                    }
                }
            }
            root.addView(compose)
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply { gravity = Gravity.CENTER }
            runCatching { wm.addView(root, params) }
                .onSuccess { view = root }
                .onFailure { Log.w(TAG, "overlay", it) }
            main.postDelayed(tick, 1_000L)
        }

        private fun reply(accept: Boolean) {
            if (answered) return
            answered = true
            main.removeCallbacks(tick)
            answer(accept, trust)
        }

        fun dismiss() {
            main.removeCallbacks(tick)
            view?.let { runCatching { wm.removeView(it) } }
            view = null
            registry.currentState = Lifecycle.State.DESTROYED
        }
    }

    private companion object {
        const val TAG = "TvShotWfd"
    }
}
