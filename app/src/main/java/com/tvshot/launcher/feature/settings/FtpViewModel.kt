package com.tvshot.launcher.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.ftp.FtpAddress
import com.tvshot.launcher.core.ftp.FtpRootInfo
import com.tvshot.launcher.core.ftp.FtpRuntimeState
import com.tvshot.launcher.core.ftp.FtpSettings
import com.tvshot.launcher.core.system.StorageReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Усе, що екран «FTP-сервер» бере з системи; дані мережі й папки оновлюються раз на 5 с. */
data class FtpContent(
    val settings: FtpSettings = FtpSettings(),
    val runtime: FtpRuntimeState = FtpRuntimeState(),
    val ip: String? = null,
    val root: FtpRootInfo = FtpRootInfo(null, false),
    val freeBytes: Long? = null,
    val nowMs: Long = 0,
)

class FtpViewModel(private val graph: AppGraph) : ViewModel() {
    private val store = graph.ftpStore

    private data class Env(val ip: String?, val root: FtpRootInfo, val free: Long?, val now: Long)

    private val environment = combine(
        store.settings.map { it.root }.distinctUntilChanged(),
        flow { while (true) { emit(Unit); delay(REFRESH_MS) } },
    ) { root, _ ->
        val info = graph.ftpRoots.resolve(root)
        Env(FtpAddress.current(), info, info.dir?.let { StorageReader.read(it)?.freeBytes }, System.currentTimeMillis())
    }.flowOn(Dispatchers.IO)

    val content: StateFlow<FtpContent> = combine(store.settings, graph.ftpRuntime.state, environment) { s, r, e ->
        FtpContent(s, r, e.ip, e.root, e.free, e.now)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FtpContent())

    init {
        viewModelScope.launch { store.ensurePassword() }
    }

    fun onEnabled(on: Boolean) {
        if (on) graph.ftpController.start() else graph.ftpController.stop()
    }

    fun onNewPassword() { viewModelScope.launch { store.newPassword() } }
    fun onRoot(root: FtpRoot) { viewModelScope.launch { store.setRoot(root) } }
    fun onReadOnly(on: Boolean) { viewModelScope.launch { store.setReadOnly(on) } }
    fun onTls(on: Boolean) { viewModelScope.launch { store.setTls(on) } }
    fun onAutoOff(autoOff: FtpAutoOff) { viewModelScope.launch { store.setAutoOff(autoOff) } }

    companion object {
        private const val REFRESH_MS = 5_000L

        fun factory(graph: AppGraph): ViewModelProvider.Factory = viewModelFactory {
            initializer { FtpViewModel(graph) }
        }
    }
}
