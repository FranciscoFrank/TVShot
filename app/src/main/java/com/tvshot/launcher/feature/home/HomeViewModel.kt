package com.tvshot.launcher.feature.home

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.apps.AppEntry
import com.tvshot.launcher.core.data.apps.hiddenApps
import com.tvshot.launcher.core.data.apps.launchIntent
import com.tvshot.launcher.core.data.apps.visibleApps
import com.tvshot.launcher.core.data.pins.BuiltinId
import com.tvshot.launcher.core.data.settings.LauncherSettingsState
import com.tvshot.launcher.core.data.pins.DefaultPins
import com.tvshot.launcher.core.data.pins.PinOps
import com.tvshot.launcher.core.data.pins.PinRef
import com.tvshot.launcher.core.system.formatVolumeSize
import com.tvshot.launcher.core.system.ClockText
import com.tvshot.launcher.core.system.NetworkState
import com.tvshot.launcher.core.data.media.ContinueWatching
import com.tvshot.launcher.feature.player.titleFromFileName
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(private val graph: AppGraph) : ViewModel() {
    private val repo = graph.appRepository
    private val store = graph.pinnedStore
    private val hiddenStore = graph.hiddenAppsStore

    /**
     * Останнє недодивлене відео, файл якого на місці (LN-10.4). Перераховується, коли змінились
     * позиції чи флешка; диск читається з IO.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val continueTile: Flow<ContinueTile?> = combine(graph.playbackPositions.book, graph.usbMonitor.volume) { book, _ -> book }
        .mapLatest { book ->
            withContext(Dispatchers.IO) {
                ContinueWatching.pick(book.all(), limit = 1) { path ->
                    File(path).takeIf { it.isFile }?.let { ContinueWatching.FileStat(it.length(), it.lastModified()) }
                }
            }.firstOrNull()?.let { ContinueTile(it.path, titleFromFileName(File(it.path).name)) }
        }
        // Перший стан головного не чекає на диск: плитка з'явиться трохи згодом.
        .onStart { emit(null) }
        .distinctUntilChanged()

    // Eagerly безпечно: джерела (репозиторій, монітори) не працюють, доки не викликано start().
    val state: StateFlow<HomeUiState> = combine(
        store.pins,
        repo.apps,
        repo.loaded,
        hiddenStore.hidden,
    ) { pins, all, loaded, hidden ->
        HomeUiState(
            pinned = if (pins == null) emptyList() else resolveTiles(pins, all),
            apps = visibleApps(all, hidden),
            hiddenApps = hiddenApps(all, hidden),
            totalApps = all.size,
            loaded = loaded,
            pinsReady = pins != null,
        )
    }.combine(continueTile) { s, tile -> s.copy(continueTile = tile) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, HomeUiState())

    val topBar: StateFlow<TopBarState> = combine(
        graph.networkMonitor.state,
        graph.usbMonitor.volume,
        graph.ps3Monitor.state,
    ) { net, usb, ps3 ->
        TopBarState(
            net,
            usb?.let { UsbChipState(formatVolumeSize(it.totalBytes)) },
            ps3Chip(graph.ps3Monitor.available, ps3.power),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, TopBarState())

    /** Текст годинника окремо від [topBar]: з секундами він змінюється щосекунди (LN-17.5). */
    val clock: StateFlow<ClockText> = graph.clockMonitor.text

    /** Стан мережі, що лишається без інтернету довше за пільговий час; `null` = банер не потрібен. */
    val noInternet: Flow<NetworkState?> = graph.networkMonitor.state.noInternetAfterGrace()

    /** Ключ елемента, який мав фокус (для відновлення після повернення із застосунку). */
    var focusedKey: String? = null

    private var knownApps: Map<String, AppEntry> = emptyMap()

    /** Налаштування, що впливають на головний екран: розмір плиток, рядок стану, годинник. */
    val settings: StateFlow<LauncherSettingsState> = graph.launcherSettings.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettingsState())

    init {
        viewModelScope.launch {
            // Формат годинника береться з налаштувань (LN-7.6).
            settings.map { it.clockOptions }.distinctUntilChanged().collect(graph.clockMonitor::setOptions)
        }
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

    fun pin(tile: HomeTile) = editPins { PinOps.pin(it, tile.toRef()) }

    fun unpin(tile: HomeTile) = editPins { PinOps.unpin(it, tile.toRef()) }

    /** Зсуває плитку рядка «Головне» на одну позицію ([delta] -1 вліво, +1 вправо). */
    fun movePinned(tile: HomeTile, delta: Int) {
        val installed = repo.apps.value.mapTo(HashSet()) { it.packageName }
        val ref = tile.toRef()
        editPins {
            PinOps.move(it, ref, delta) { r -> r !is PinRef.Package || r.packageName in installed }
        }
    }

    /** Ховає застосунок із сітки й знімає закріплення. Застосунок не видаляється. */
    fun hide(packageName: String) {
        viewModelScope.launch {
            hiddenStore.hide(packageName)
            store.update { PinOps.unpin(it, PinRef.Package(packageName)) }
        }
    }

    fun unhide(packageName: String) {
        viewModelScope.launch { hiddenStore.unhide(packageName) }
    }

    private fun editPins(transform: (List<PinRef>) -> List<PinRef>) {
        viewModelScope.launch { store.update(transform) }
    }

    /** Intent для плитки або `null`, якщо дії поки немає (заглушки Медіа й Трансляції). */
    fun intentFor(tile: HomeTile): Intent? = when (tile) {
        is HomeTile.App -> launchIntent(tile.entry)
        is HomeTile.Builtin -> when (tile.id) {
            // Відкриває власний екран «Трансляція» (LN-11), а не застосунок.
            BuiltinId.Cast -> null
            // Заглушка до LN-9.
            BuiltinId.Media -> null
            BuiltinId.Radio -> null
        }
    }

    companion object {
        fun factory(graph: AppGraph): ViewModelProvider.Factory = viewModelFactory {
            initializer { HomeViewModel(graph) }
        }
    }
}
