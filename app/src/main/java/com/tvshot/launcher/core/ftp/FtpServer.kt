package com.tvshot.launcher.core.ftp

import java.io.File
import java.io.IOException
import java.net.BindException
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.Collections
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.ThreadFactory
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/** Поточна конфігурація; читається на кожну команду, тож «Лише читання» діє одразу. */
data class FtpServerConfig(
    val user: String,
    val password: String,
    /** `null`, якщо папка недоступна (немає флешки). */
    val root: File?,
    val readOnly: Boolean,
    /** Не `null` — FTPS увімкнено: вхід і дані лише через TLS (LN-18.5). */
    val tls: javax.net.ssl.SSLSocketFactory? = null,
)

/**
 * Мінімальний FTP-сервер на блокуючих сокетах (LN-18.1: без залежностей, Apache FtpServer тягне
 * MINA + slf4j). Керуючий порт [port], пасивні порти [passivePorts], не більше [maxSessions] сесій.
 */
class FtpServer(
    private val config: () -> FtpServerConfig,
    private val events: FtpEvents = FtpEvents.None,
    val port: Int = DEFAULT_PORT,
    private val passivePorts: IntRange = DEFAULT_PASSIVE,
    private val maxSessions: Int = MAX_SESSIONS,
) {
    private var listener: ServerSocket? = null
    private var acceptThread: Thread? = null
    private var pool: ExecutorService? = null
    private val active = AtomicInteger()
    private val ids = AtomicLong()
    private val sessions: MutableSet<FtpSession> = Collections.synchronizedSet(HashSet())
    private val passiveLock = Any()
    private var passiveNext = 0

    @Volatile private var stopping = false

    /** Займає порт; кидає [IOException], якщо він зайнятий. */
    @Synchronized
    fun start() {
        check(listener == null) { "already started" }
        val ss = ServerSocket()
        try {
            ss.reuseAddress = true
            ss.bind(InetSocketAddress(port))
        } catch (e: IOException) {
            runCatching { ss.close() }
            throw e
        }
        stopping = false
        listener = ss
        pool = Executors.newCachedThreadPool(ThreadFactory { r -> Thread(r, "ftp-session").apply { isDaemon = true } })
        acceptThread = Thread({ acceptLoop(ss) }, "ftp-accept").apply { isDaemon = true; start() }
    }

    /** Фактичний порт (корисно в тестах з `port = 0`). */
    val localPort: Int get() = listener?.localPort ?: -1

    @Synchronized
    fun stop() {
        stopping = true
        runCatching { listener?.close() }
        listener = null
        synchronized(sessions) { sessions.toList() }.forEach { it.abort() }
        pool?.shutdownNow()
        pool = null
        acceptThread = null
    }

    private fun acceptLoop(ss: ServerSocket) {
        while (!stopping) {
            val s = try { ss.accept() } catch (_: IOException) { break }
            if (active.get() >= maxSessions) {
                rejectBusy(s)
                continue
            }
            active.incrementAndGet()
            val session = FtpSession(ids.incrementAndGet(), s, config, events, this)
            sessions += session
            try {
                pool?.execute {
                    try { session.run() } finally {
                        sessions -= session
                        active.decrementAndGet()
                    }
                } ?: throw IllegalStateException()
            } catch (_: Exception) {
                sessions -= session
                active.decrementAndGet()
                session.abort()
            }
        }
    }

    private fun rejectBusy(s: Socket) {
        runCatching {
            s.getOutputStream().write(FtpReplies.single(421, "Too many connections").toByteArray(Charsets.UTF_8))
        }
        runCatching { s.close() }
    }

    /** Відкриває слухача на вільному пасивному порті або `null`. */
    internal fun openPassive(): ServerSocket? = synchronized(passiveLock) {
        val count = passivePorts.last - passivePorts.first + 1
        repeat(count) { i ->
            val p = passivePorts.first + (passiveNext + i) % count
            try {
                val ss = ServerSocket()
                ss.reuseAddress = true
                try {
                    ss.bind(InetSocketAddress(p), 1)
                } catch (e: BindException) {
                    ss.close()
                    return@repeat
                }
                passiveNext = (p - passivePorts.first + 1) % count
                return ss
            } catch (_: IOException) {
                // наступний порт
            }
        }
        null
    }

    companion object {
        const val DEFAULT_PORT = 2121
        val DEFAULT_PASSIVE = 2122..2131
        const val MAX_SESSIONS = 4
        const val USER = "tvshot"
    }
}
