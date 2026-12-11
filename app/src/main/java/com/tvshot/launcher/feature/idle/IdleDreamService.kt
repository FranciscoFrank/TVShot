package com.tvshot.launcher.feature.idle

import android.service.dreams.DreamService
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.tvshot.launcher.TvShotApp
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.settings.LauncherSettingsState
import com.tvshot.launcher.core.data.settings.resolve
import com.tvshot.launcher.core.design.TvShotTheme

/**
 * Системна заставка (LN-12.1): те саме, що `Screen.Idle`, але в `DreamService`, тож вмикається
 * за тайм-аутом Android. Годинник береться за `ACTION_TIME_TICK`, зсув проти вигорання статичний;
 * жодних безперервних анімацій. Заставка неінтерактивна: будь-яка кнопка її закриває.
 * Compose у вікні заставки тримає мінімальний [DreamViewOwner].
 */
class IdleDreamService : DreamService() {
    private val owner = DreamViewOwner()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        owner.install(window.decorView)
        val graph = (application as TvShotApp).graph
        setContentView(ComposeView(this).apply { setContent { IdleDreamContent(graph, ::finish) } })
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        owner.moveTo(Lifecycle.State.RESUMED)
    }

    override fun onDreamingStopped() {
        owner.moveTo(Lifecycle.State.CREATED)
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        owner.moveTo(Lifecycle.State.DESTROYED)
    }
}

/** Тема лаунчера (світла/темна за налаштуванням чи часом доби, акцент) навколо спільної сцени. */
@Composable
private fun IdleDreamContent(graph: AppGraph, onDismiss: () -> Unit) {
    val settings by graph.launcherSettings.settings
        .collectAsStateWithLifecycle(initialValue = LauncherSettingsState())
    val now by rememberIdleNow(seconds = false)
    val mode = remember(settings.theme, now) { settings.theme.resolve(now.toLocalTime()) }
    TvShotTheme(mode = mode, accent = settings.accent, animationMode = settings.animationMode) {
        IdleSceneHost(graph, onDismiss)
    }
}

/**
 * Мінімальний власник життєвого циклу й збереженого стану для вікна заставки: ComposeView
 * шукає їх у дереві `View`, а `DreamService` їх не надає.
 */
internal class DreamViewOwner : LifecycleOwner, SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val controller = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = controller.savedStateRegistry

    init {
        controller.performAttach()
        controller.performRestore(null)
        registry.currentState = Lifecycle.State.CREATED
    }

    fun install(root: View) {
        root.setViewTreeLifecycleOwner(this)
        root.setViewTreeSavedStateRegistryOwner(this)
    }

    fun moveTo(state: Lifecycle.State) {
        registry.currentState = state
    }
}
