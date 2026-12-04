package com.tvshot.launcher.feature.home

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.apps.AppEntry
import com.tvshot.launcher.core.data.apps.launchIntent
import com.tvshot.launcher.core.data.pins.BuiltinId
import com.tvshot.launcher.core.data.pins.DefaultPins
import com.tvshot.launcher.core.data.pins.PinRef
import com.tvshot.launcher.core.system.formatVolumeSize
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(private val graph: AppGraph) : ViewModel() {
    private val repo = graph.appRepository
    private val store = graph.pinnedStore

    // Eagerly безпечно: джерела (репозиторій, монітори) не працюють, доки не викликано start().
    val state: StateFlow<HomeUiState> = combine(store.pins, repo.apps, repo.loaded) { pins, apps, loaded ->
        HomeUiState(
            pinned = if (pins == null) emptyList() else resolveTiles(pins, apps),
            apps = apps,
            loaded = loaded,
            pinsReady = pins != null,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HomeUiState())

    val topBar: StateFlow<TopBarState> = combine(
        graph.networkMonitor.kind,
        graph.usbMonitor.volume,
        graph.clockMonitor.text,
    ) { net, usb, clock ->
        TopBarState(net, usb?.let { UsbChipState(formatVolumeSize(it.totalBytes)) }, clock)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, TopBarState())

    /** Ключ елемента, який мав фокус (для відновлення після повернення із застосунку). */
    var focusedKey: String? = null

    private var lastGridPackage: String? = null
    private var knownApps: Map<String, AppEntry> = emptyMap()

    init {
        viewModelScope.launch {
            // Перший запуск: набір за замовчуванням, коли список застосунків уже завантажено.
            combine(store.pins, repo.apps, repo.loaded) { pins, apps, loaded -> Triple(pins, apps, loaded) }
                .collect { (pins, apps, loaded) ->
                    if (pins == null && loaded) {
                        store.save(DefaultPins.resolve(apps.mapTo(HashSet()) { it.packageName }))
                    }
                    invalidateChanged(apps)
                }
        }
    }

    /** Прибирає з кешу зображень пакети, що зникли або змінилися (мітка, банер). */
    private fun invalidateChanged(apps: List<AppEntry>) {
        val now = apps.associateBy { it.packageName }
        for ((pkg, old) in knownApps) if (now[pkg] != old) graph.imageLoader.invalidate(pkg)
        // TODO: оновлення іконки без зміни полів AppEntry (той самий пакет, нова іконка) не ловиться.
        knownApps = now
    }

    /** На `STARTED`. */
    fun start() {
        repo.start()
        graph.networkMonitor.start()
        graph.usbMonitor.start()
        graph.clockMonitor.start()
    }

    /** На `STOPPED`. */
    fun stop() {
        repo.stop()
        graph.networkMonitor.stop()
        graph.usbMonitor.stop()
        graph.clockMonitor.stop()
    }

    fun onGridFocused(entry: AppEntry) {
        lastGridPackage = entry.packageName
    }

    /**
     * Спрощений «Закріпити» (повний потік у LN-2.6): закріплює застосунок сітки, що востаннє мав
     * фокус, якщо він ще не закріплений. Повертає `false`, якщо нічого закріплювати.
     */
    fun pinLastFocused(): Boolean {
        val pkg = lastGridPackage ?: return false
        val pinned = state.value.pinned.any { it is HomeTile.App && it.entry.packageName == pkg }
        if (pinned) return false
        viewModelScope.launch { store.add(PinRef.Package(pkg)) }
        return true
    }

    /** Intent для плитки або `null`, якщо дії поки немає (заглушки Медіа й Трансляції). */
    fun intentFor(tile: HomeTile): Intent? = when (tile) {
        is HomeTile.App -> launchIntent(tile.entry)
        is HomeTile.Builtin -> when (tile.id) {
            // Тимчасово до LN-11: Трансляція відкриває AirScreen, якщо він встановлений.
            BuiltinId.Cast -> repo.apps.value.firstOrNull { it.packageName == DefaultPins.AIRSCREEN }
                ?.let(::launchIntent)
            // Заглушка до LN-9.
            BuiltinId.Media -> null
        }
    }

    companion object {
        fun factory(graph: AppGraph): ViewModelProvider.Factory = viewModelFactory {
            initializer { HomeViewModel(graph) }
        }
    }
}
