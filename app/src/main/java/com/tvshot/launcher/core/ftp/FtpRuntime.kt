package com.tvshot.launcher.core.ftp

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.i18n.UiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** Події сервера для інтерфейсу; викликаються з потоків сесій. */
interface FtpEvents {
    fun sessionOpened(id: Long, ip: String)
    fun sessionClosed(id: Long)
    /** [total] = -1, якщо розмір невідомий (завантаження на приставку). */
    fun transferStarted(id: Long, name: String, upload: Boolean, total: Long)
    fun transferProgress(id: Long, done: Long)
    fun transferFinished(id: Long)

    object None : FtpEvents {
        override fun sessionOpened(id: Long, ip: String) = Unit
        override fun sessionClosed(id: Long) = Unit
        override fun transferStarted(id: Long, name: String, upload: Boolean, total: Long) = Unit
        override fun transferProgress(id: Long, done: Long) = Unit
        override fun transferFinished(id: Long) = Unit
    }
}

@Immutable
data class FtpConnectionInfo(
    val id: Long,
    val ip: String,
    val openedAt: Long,
    val transferName: String? = null,
    val upload: Boolean = false,
    val done: Long = 0,
    val total: Long = -1,
) {
    val progress: Float? get() = if (transferName != null && total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else null
}

@Immutable
data class FtpRuntimeState(
    val running: Boolean = false,
    /** Коли сервер запущено (мс, wall clock); для підпису автовимкнення. */
    val startedAt: Long = 0,
    val error: UiText? = null,
    val connections: List<FtpConnectionInfo> = emptyList(),
)

/** Спільний стан сервера: пише сервіс і сесії, читає екран налаштувань. */
class FtpRuntime(private val now: () -> Long = System::currentTimeMillis) : FtpEvents {
    private val _state = MutableStateFlow(FtpRuntimeState())
    val state: StateFlow<FtpRuntimeState> = _state

    fun started() = _state.update { FtpRuntimeState(running = true, startedAt = now()) }
    fun failed(message: UiText) = _state.update { FtpRuntimeState(error = message) }
    fun stopped() = _state.update { FtpRuntimeState() }

    override fun sessionOpened(id: Long, ip: String) =
        _state.update { it.copy(connections = it.connections + FtpConnectionInfo(id, ip, now())) }

    override fun sessionClosed(id: Long) =
        _state.update { s -> s.copy(connections = s.connections.filterNot { it.id == id }) }

    override fun transferStarted(id: Long, name: String, upload: Boolean, total: Long) = change(id) {
        it.copy(transferName = name, upload = upload, done = 0, total = total)
    }

    override fun transferProgress(id: Long, done: Long) = change(id) { it.copy(done = done) }

    override fun transferFinished(id: Long) = change(id) { it.copy(transferName = null, done = 0, total = -1) }

    private fun change(id: Long, f: (FtpConnectionInfo) -> FtpConnectionInfo) =
        _state.update { s -> s.copy(connections = s.connections.map { if (it.id == id) f(it) else it }) }
}
