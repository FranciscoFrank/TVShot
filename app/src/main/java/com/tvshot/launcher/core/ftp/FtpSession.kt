package com.tvshot.launcher.core.ftp

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.io.RandomAccessFile
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.security.MessageDigest
import javax.net.ssl.SSLSocket

/** Одна керуюча сесія: читає команди, відповідає, відкриває канали даних (пасивні й активні). */
internal class FtpSession(
    private val id: Long,
    private val control: Socket,
    private val configProvider: () -> FtpServerConfig,
    private val events: FtpEvents,
    private val server: FtpServer,
) {
    private var input = BufferedInputStream(control.getInputStream())
    private var output = control.getOutputStream()
    private val security = FtpSecurity()
    @Volatile private var tlsControl: Socket? = null
    private var cwd = "/"
    private var userOk = false
    private var authed = false
    private var failures = 0
    private var passive: ServerSocket? = null
    /** Адреса клієнта для активного режиму (`PORT`/`EPRT`); взаємовиключна з [passive]. */
    private var active: InetSocketAddress? = null
    private var renameFrom: File? = null
    private var restOffset = 0L
    @Volatile private var dataSocket: Socket? = null

    fun abort() {
        runCatching { tlsControl?.close() }
        runCatching { control.close() }
        runCatching { passive?.close() }
        runCatching { dataSocket?.close() }
    }

    fun run() {
        events.sessionOpened(id, control.inetAddress?.hostAddress ?: "?")
        try {
            control.soTimeout = IDLE_TIMEOUT_MS
            send(220, "TV-Shot FTP ready")
            while (true) {
                val line = readLine() ?: break
                val cmd = FtpCommand.parse(line) ?: continue
                if (!dispatch(cmd)) break
            }
        } catch (_: SocketTimeoutException) {
            runCatching { send(421, "Idle timeout") }
        } catch (_: IOException) {
            // клієнт пішов
        } finally {
            abort()
            events.sessionClosed(id)
        }
    }

    private fun readLine(): String? {
        val buf = ByteArrayOutputStream()
        while (true) {
            val b = input.read()
            if (b < 0) return if (buf.size() == 0) null else buf.toString("UTF-8")
            if (b == '\n'.code) return buf.toString("UTF-8").trimEnd('\r')
            if (buf.size() >= MAX_LINE) throw IOException("line too long")
            buf.write(b)
        }
    }

    private fun send(code: Int, text: String) = sendRaw(FtpReplies.single(code, text))

    private fun sendRaw(s: String) {
        output.write(s.toByteArray(Charsets.UTF_8))
        output.flush()
    }

    /** `false` завершує сесію. */
    private fun dispatch(c: FtpCommand): Boolean {
        val v = c.verb
        when (v) {
            "QUIT" -> { send(221, "Bye"); return false }
            "NOOP" -> { send(200, "OK"); return true }
            "SYST" -> { send(215, "UNIX Type: L8"); return true }
            "FEAT" -> { sendRaw(FtpReplies.multi(211, "Features:", FtpReplies.features(configProvider().tls != null), "End")); return true }
            "AUTH" -> { auth(c.arg); return true }
            "PBSZ" -> { sendRaw(security.pbsz(c.arg)); return true }
            "PROT" -> { sendRaw(security.prot(c.arg)); return true }
            "OPTS" -> { opts(c.arg); return true }
            "USER" -> { user(c.arg); return true }
            "PASS" -> return pass(c.arg)
        }
        if (!authed) { send(530, "Please login with USER and PASS"); return true }
        if (v != "RNTO" && v != "RNFR") renameFrom = null
        if (v == "LIST" || v == "NLST" || v == "MLSD" || v == "RETR" || v == "STOR") {
            security.dataBlock(configProvider().tls != null)?.let { sendRaw(it); return true }
        }
        when (v) {
            "PWD", "XPWD" -> sendRaw(FtpReplies.pwd(cwd))
            "CWD", "XCWD" -> cwd(c.arg)
            "CDUP", "XCUP" -> cwd("..")
            "TYPE" -> if (c.arg.uppercase().let { it.startsWith("A") || it.startsWith("I") || it.startsWith("L") }) send(200, "Type set") else send(504, "Unsupported type")
            "MODE" -> if (c.arg.equals("S", true)) send(200, "Mode S") else send(504, "Only stream mode")
            "STRU" -> if (c.arg.equals("F", true)) send(200, "Structure F") else send(504, "Only file structure")
            "ALLO" -> send(200, "OK")
            "PASV" -> pasv(extended = false)
            "EPSV" -> epsv(c.arg)
            "PORT" -> port(FtpActive.parsePort(c.arg))
            "EPRT" -> port(FtpActive.parseEprt(c.arg))
            "REST" -> rest(c.arg)
            "LIST" -> list(c.arg, names = false, facts = false)
            "NLST" -> list(c.arg, names = true, facts = false)
            "MLSD" -> list(c.arg, names = false, facts = true)
            "SIZE" -> size(c.arg)
            "MDTM" -> mdtm(c.arg)
            "RETR" -> retr(c.arg)
            "STOR" -> stor(c.arg)
            "DELE" -> write { dele(c.arg) }
            "MKD", "XMKD" -> write { mkd(c.arg) }
            "RMD", "XRMD" -> write { rmd(c.arg) }
            "RNFR" -> write { rnfr(c.arg) }
            "RNTO" -> write { rnto(c.arg) }
            "ABOR" -> send(226, "Nothing to abort")
            else -> send(502, "Command not implemented")
        }
        if (v != "REST" && v != "RETR" && v != "STOR" && v != "NOOP") restOffset = 0
        return true
    }

    // ---- вхід ----

    /** Переводить керуючий канал у TLS одразу після відповіді 234. */
    private fun auth(arg: String) {
        val factory = configProvider().tls
        val r = security.auth(arg, factory != null)
        sendRaw(r.reply)
        if (!r.startTls || factory == null) return
        val ssl = factory.createSocket(control, control.inetAddress?.hostAddress, control.port, false) as SSLSocket
        tlsControl = ssl
        ssl.useClientMode = false
        ssl.enabledProtocols = modernProtocols(ssl)
        ssl.startHandshake()
        input = BufferedInputStream(ssl.inputStream)
        output = ssl.outputStream
        security.onTlsStarted()
    }

    private fun user(name: String) {
        security.loginBlock(configProvider().tls != null)?.let { sendRaw(it); return }
        authed = false
        userOk = name == configProvider().user
        send(331, "Password required")
    }

    private fun pass(pw: String): Boolean {
        val cfg = configProvider()
        security.loginBlock(cfg.tls != null)?.let { sendRaw(it); return true }
        val ok = userOk && cfg.password.isNotEmpty() &&
            MessageDigest.isEqual(pw.toByteArray(Charsets.UTF_8), cfg.password.toByteArray(Charsets.UTF_8))
        if (ok) {
            authed = true
            send(230, "Logged in")
            return true
        }
        failures++
        userOk = false
        try { Thread.sleep(FAIL_DELAY_MS) } catch (_: InterruptedException) { return false }
        send(530, "Login incorrect")
        return failures < MAX_FAILURES
    }

    private fun opts(arg: String) {
        val u = arg.uppercase()
        when {
            u == "UTF8 ON" || u == "UTF-8 ON" || u == "UTF8" -> send(200, "UTF8 is on")
            u.startsWith("MLST") -> send(200, "MLST OPTS")
            else -> send(501, "Option not understood")
        }
    }

    // ---- шляхи ----

    private fun root(): File? = configProvider().root

    /** Файл для аргументу або відповідь 550 і `null`. */
    private fun target(arg: String): File? {
        val root = root() ?: run { send(550, "Folder unavailable"); return null }
        val virtual = FtpPaths.resolve(cwd, arg) ?: run { send(550, "Path outside root"); return null }
        return FtpPaths.toFile(root, virtual) ?: run { send(550, "Path outside root"); null }
    }

    private fun isRoot(f: File): Boolean = root()?.canonicalPath == f.canonicalPath

    private fun cwd(arg: String) {
        val root = root() ?: return send(550, "Folder unavailable")
        val virtual = FtpPaths.resolve(cwd, arg) ?: return send(550, "Path outside root")
        val f = FtpPaths.toFile(root, virtual)
        if (f == null || !f.isDirectory) return send(550, "Not a directory")
        cwd = virtual
        send(250, "Directory changed")
    }

    private inline fun write(block: () -> Unit) {
        if (configProvider().readOnly) send(550, "Read-only mode") else block()
    }

    // ---- команди з файлами ----

    private fun size(arg: String) {
        val f = target(arg) ?: return
        if (f.isFile) send(213, f.length().toString()) else send(550, "Not a file")
    }

    private fun mdtm(arg: String) {
        val f = target(arg) ?: return
        if (f.isFile) send(213, FtpListing.timestamp(f.lastModified())) else send(550, "Not a file")
    }

    private fun dele(arg: String) {
        val f = target(arg) ?: return
        if (f.isFile && f.delete()) send(250, "Deleted") else send(550, "Delete failed")
    }

    private fun mkd(arg: String) {
        val f = target(arg) ?: return
        if (f.exists()) return send(550, "Already exists")
        if (f.mkdir()) sendRaw(FtpReplies.created(FtpPaths.resolve(cwd, arg) ?: "/")) else send(550, "Create failed")
    }

    private fun rmd(arg: String) {
        val f = target(arg) ?: return
        if (isRoot(f)) return send(550, "Cannot remove root")
        if (f.isDirectory && f.delete()) send(250, "Removed") else send(550, "Remove failed")
    }

    private fun rnfr(arg: String) {
        val f = target(arg) ?: return
        if (!f.exists() || isRoot(f)) return send(550, "Not found")
        renameFrom = f
        send(350, "Ready for RNTO")
    }

    private fun rnto(arg: String) {
        val from = renameFrom ?: return send(503, "RNFR required first")
        renameFrom = null
        val to = target(arg) ?: return
        if (to.exists()) return send(553, "Target exists")
        if (from.renameTo(to)) send(250, "Renamed") else send(550, "Rename failed")
    }

    private fun rest(arg: String) {
        val n = arg.trim().toLongOrNull()
        if (n == null || n < 0) return send(501, "Bad offset")
        restOffset = n
        send(350, "Restarting at $n")
    }

    // ---- пасивний режим і дані ----

    private fun closePassive() {
        runCatching { passive?.close() }
        passive = null
    }

    private fun port(target: Pair<ByteArray, Int>?) {
        closePassive()
        active = null
        if (target == null) return send(501, "Bad address")
        val (ip, p) = target
        if (!FtpActive.allowed(ip, p, control.inetAddress?.address)) return send(504, "Only your own address and port >= 1024")
        active = InetSocketAddress(InetAddress.getByAddress(ip), p)
        send(200, "Active mode OK")
    }

    private fun pasv(extended: Boolean) {
        closePassive()
        active = null
        val addr = control.localAddress as? Inet4Address
        if (addr == null && !extended) return send(425, "Use EPSV")
        val ss = server.openPassive() ?: return send(425, "No free passive port")
        passive = ss
        if (extended) sendRaw(FtpReplies.epsv(ss.localPort)) else sendRaw(FtpReplies.pasv(addr!!.address, ss.localPort))
    }

    private fun epsv(arg: String) {
        when (arg.trim().uppercase()) {
            "", "1" -> pasv(extended = true)
            "ALL" -> send(200, "OK")
            else -> send(522, "Only protocol 1 (IPv4) supported")
        }
    }

    /**
     * Канал даних: пасивний приймає з'єднання лише від того ж IP, що й керуюче; активний
     * підключається до адреси з `PORT`/`EPRT` (уже перевіреної в [port]).
     */
    private fun openData(): Socket? {
        val target = active
        if (target != null) {
            active = null
            return try {
                val s = Socket()
                s.connect(target, DATA_ACCEPT_TIMEOUT_MS)
                secureData(s)
            } catch (_: IOException) {
                runCatching { dataSocket?.close() }
                dataSocket = null
                send(425, "Cannot open data connection")
                null
            }
        }
        val ss = passive ?: run { send(425, "Use PASV, EPSV or PORT first"); return null }
        passive = null
        return try {
            ss.soTimeout = DATA_ACCEPT_TIMEOUT_MS
            val s = ss.accept()
            if (s.inetAddress != control.inetAddress) {
                runCatching { s.close() }
                send(425, "Data connection refused")
                null
            } else secureData(s)
        } catch (_: IOException) {
            runCatching { dataSocket?.close() }
            dataSocket = null
            send(425, "Cannot open data connection")
            null
        } finally {
            runCatching { ss.close() }
        }
    }

    /** Таймаут і, якщо `PROT P`, TLS поверх каналу даних (сервер завжди в ролі TLS-сервера). */
    private fun secureData(s: Socket): Socket {
        s.soTimeout = IDLE_TIMEOUT_MS
        dataSocket = s
        val factory = configProvider().tls
        if (!security.dataProtected || factory == null) return s
        val ssl = factory.createSocket(s, s.inetAddress.hostAddress, s.port, true) as SSLSocket
        dataSocket = ssl
        ssl.useClientMode = false
        ssl.enabledProtocols = modernProtocols(ssl)
        ssl.startHandshake()
        return ssl
    }

    private fun closeData(s: Socket) {
        dataSocket = null
        runCatching { s.close() }
    }

    private fun list(rawArg: String, names: Boolean, facts: Boolean) {
        val arg = FtpPaths.stripListOptions(rawArg)
        val f = target(arg) ?: return
        if (!f.exists()) return send(550, "Not found")
        if (facts && !f.isDirectory) return send(501, "Not a directory")
        val entries: List<File> = if (f.isDirectory) {
            (f.listFiles() ?: return send(550, "Cannot read directory")).sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
        } else listOf(f)
        val now = System.currentTimeMillis()
        val text = buildString {
            for (e in entries) {
                val line = when {
                    names -> if (f.isDirectory) e.name else (FtpPaths.resolve(cwd, arg) ?: e.name)
                    facts -> FtpListing.mlsdLine(e.name, e.isDirectory, e.length(), e.lastModified())
                    else -> FtpListing.unixLine(e.name, e.isDirectory, e.length(), e.lastModified(), now)
                }
                append(line).append("\r\n")
            }
        }
        send(150, "Opening data connection")
        val data = openData() ?: return
        try {
            data.getOutputStream().apply { write(text.toByteArray(Charsets.UTF_8)); flush() }
            send(226, "Transfer complete")
        } catch (_: IOException) {
            send(426, "Transfer aborted")
        } finally {
            closeData(data)
        }
    }

    private fun retr(arg: String) {
        val f = target(arg) ?: return
        if (!f.isFile || !f.canRead()) return send(550, "File unavailable")
        val offset = restOffset
        restOffset = 0
        if (offset > f.length()) return send(551, "Offset beyond end of file")
        send(150, "Opening data connection")
        val data = openData() ?: return
        events.transferStarted(id, f.name, upload = false, total = f.length())
        try {
            RandomAccessFile(f, "r").use { raf ->
                raf.seek(offset)
                val out = data.getOutputStream()
                pump({ b -> raf.read(b) }, out, offset)
                out.flush()
            }
            send(226, "Transfer complete")
        } catch (_: IOException) {
            send(426, "Transfer aborted")
        } finally {
            events.transferFinished(id)
            closeData(data)
        }
    }

    private fun stor(arg: String) {
        if (configProvider().readOnly) return send(550, "Read-only mode")
        val f = target(arg) ?: return
        val parent = f.parentFile
        if (f.isDirectory || parent == null || !parent.isDirectory) return send(550, "Cannot store file")
        val offset = restOffset
        restOffset = 0
        send(150, "Opening data connection")
        val data = openData() ?: return
        events.transferStarted(id, f.name, upload = true, total = -1)
        try {
            val sink: OutputStream = if (offset > 0) {
                val raf = RandomAccessFile(f, "rw")
                raf.seek(offset)
                java.nio.channels.Channels.newOutputStream(raf.channel)
            } else java.io.FileOutputStream(f)
            val ins = data.getInputStream()
            sink.use { out -> pump({ b -> ins.read(b) }, out, 0) }
            send(226, "Transfer complete")
        } catch (_: IOException) {
            send(550, "Write failed")
        } finally {
            events.transferFinished(id)
            closeData(data)
        }
    }

    /** Копіює порціями, повідомляє прогрес не частіше ніж раз на 500 мс. */
    private fun pump(read: (ByteArray) -> Int, out: OutputStream, start: Long) {
        val buf = ByteArray(BUFFER)
        var done = start
        var lastReport = 0L
        while (true) {
            val n = read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
            done += n
            val t = System.nanoTime()
            if (t - lastReport > 500_000_000L) {
                lastReport = t
                events.transferProgress(id, done)
            }
        }
        events.transferProgress(id, done)
    }

    private companion object {
        /** Лише TLS 1.2+ (TLS 1.0/1.1 застарілі), якщо платформа їх підтримує. */
        fun modernProtocols(s: SSLSocket): Array<String> =
            s.supportedProtocols.filter { it == "TLSv1.2" || it == "TLSv1.3" }.toTypedArray().ifEmpty { s.enabledProtocols }

        const val IDLE_TIMEOUT_MS = 5 * 60_000
        const val DATA_ACCEPT_TIMEOUT_MS = 15_000
        const val MAX_LINE = 4096
        const val MAX_FAILURES = 5
        const val FAIL_DELAY_MS = 1000L
        const val BUFFER = 32 * 1024
    }
}
