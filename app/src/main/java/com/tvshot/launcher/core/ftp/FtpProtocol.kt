package com.tvshot.launcher.core.ftp

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Команда FTP: дієслово у верхньому регістрі й решта рядка як є (імена файлів можуть мати пробіли). */
data class FtpCommand(val verb: String, val arg: String) {
    companion object {
        fun parse(line: String): FtpCommand? {
            val clean = line.trimEnd('\r', '\n')
            if (clean.isBlank()) return null
            val sp = clean.indexOf(' ')
            return if (sp < 0) FtpCommand(clean.uppercase(Locale.ROOT), "")
            else FtpCommand(clean.substring(0, sp).uppercase(Locale.ROOT), clean.substring(sp + 1))
        }
    }
}

/** Відповіді сервера: `код текст` чи багаторядкові (RFC 959), завжди з CRLF. */
object FtpReplies {
    private fun clean(text: String) = text.replace('\r', ' ').replace('\n', ' ')

    fun single(code: Int, text: String): String = "$code ${clean(text)}\r\n"

    fun multi(code: Int, header: String, lines: List<String>, footer: String): String = buildString {
        append(code).append('-').append(clean(header)).append("\r\n")
        for (l in lines) append(' ').append(clean(l)).append("\r\n")
        append(code).append(' ').append(clean(footer)).append("\r\n")
    }

    fun pwd(path: String): String = single(257, "\"" + path.replace("\"", "\"\"") + "\" is current directory")

    fun created(path: String): String = single(257, "\"" + path.replace("\"", "\"\"") + "\" created")

    fun pasv(ip4: ByteArray, port: Int): String =
        single(227, "Entering Passive Mode (${ip4.joinToString(",") { (it.toInt() and 0xFF).toString() }},${port shr 8},${port and 0xFF})")

    fun epsv(port: Int): String = single(229, "Entering Extended Passive Mode (|||$port|)")

    val FEATURES = listOf("UTF8", "MLST type*;size*;modify*;", "MDTM", "SIZE", "REST STREAM", "EPSV")

    /** Список для FEAT; `AUTH TLS`/`PBSZ`/`PROT` лише коли FTPS увімкнено (RFC 4217). */
    fun features(tls: Boolean): List<String> = if (tls) FEATURES + listOf("AUTH TLS", "PBSZ", "PROT") else FEATURES
}

/**
 * Активний режим (RFC 959 `PORT`, RFC 2428 `EPRT`): клієнт називає адресу, куди сервер
 * підключається для даних. Потрібен для `ftp.exe` у Windows (він уміє лише активний режим) і
 * для Провідника з вимкненим «Пасивним FTP». Захист від FTP bounce: лише IP керуючого з'єднання
 * і порт ≥ 1024.
 */
object FtpActive {
    /** `h1,h2,h3,h4,p1,p2` → (IPv4, порт) або `null`. */
    fun parsePort(arg: String): Pair<ByteArray, Int>? {
        val n = arg.trim().split(',').map { it.trim().toIntOrNull() ?: return null }
        if (n.size != 6 || n.any { it !in 0..255 }) return null
        return ByteArray(4) { n[it].toByte() } to (n[4] shl 8 or n[5])
    }

    /** `|1|192.168.0.5|50123|` (лише IPv4) → (IPv4, порт) або `null`. */
    fun parseEprt(arg: String): Pair<ByteArray, Int>? {
        val a = arg.trim()
        if (a.length < 7) return null
        val parts = a.substring(1).split(a[0])
        if (parts.size < 3 || parts[0] != "1") return null
        val ip = parts[1].split('.').map { it.toIntOrNull() ?: return null }
        if (ip.size != 4 || ip.any { it !in 0..255 }) return null
        val port = parts[2].toIntOrNull() ?: return null
        return ByteArray(4) { ip[it].toByte() } to port
    }

    /** Чи можна підключатися: той самий IP, що й у клієнта керуючого з'єднання, і не системний порт. */
    fun allowed(target: ByteArray, port: Int, peer: ByteArray?): Boolean =
        peer != null && target.contentEquals(peer) && port in 1024..65535
}

/**
 * Стан захисту сесії за RFC 4217 (explicit FTPS): `AUTH TLS` → `PBSZ 0` → `PROT P|C`.
 * Чиста логіка без сокетів, щоб покрити її юніт-тестами; сесія лише виконує [Result.startTls].
 */
class FtpSecurity {
    class Result(val reply: String, val startTls: Boolean = false)

    var secured = false
        private set
    private var pbszDone = false
    var dataProtected = false
        private set

    /** Викликати після успішного рукостискання на керуючому каналі. */
    fun onTlsStarted() {
        secured = true
        pbszDone = false
        dataProtected = false
    }

    fun auth(arg: String, available: Boolean): Result = when {
        !available -> Result(FtpReplies.single(502, "TLS is not enabled"))
        secured -> Result(FtpReplies.single(503, "Already using TLS"))
        arg.trim().uppercase(Locale.ROOT).let { it == "TLS" || it == "TLS-C" } ->
            Result(FtpReplies.single(234, "Proceed with negotiation"), startTls = true)
        else -> Result(FtpReplies.single(504, "Unsupported security mechanism"))
    }

    fun pbsz(arg: String): String {
        if (!secured) return FtpReplies.single(503, "AUTH TLS first")
        if (arg.trim().toLongOrNull()?.let { it >= 0 } != true) return FtpReplies.single(501, "Bad buffer size")
        pbszDone = true
        return FtpReplies.single(200, "PBSZ=0")
    }

    fun prot(arg: String): String {
        if (!secured) return FtpReplies.single(503, "AUTH TLS first")
        if (!pbszDone) return FtpReplies.single(503, "PBSZ first")
        return when (arg.trim().uppercase(Locale.ROOT)) {
            "P" -> { dataProtected = true; FtpReplies.single(200, "Data channel protected") }
            "C" -> { dataProtected = false; FtpReplies.single(200, "Data channel clear") }
            "S", "E" -> FtpReplies.single(536, "Protection level not supported")
            else -> FtpReplies.single(504, "Unknown protection level")
        }
    }

    /** Відмова на USER/PASS, якщо FTPS увімкнено, а канал ще відкритий; інакше `null`. */
    fun loginBlock(tlsEnabled: Boolean): String? =
        if (tlsEnabled && !secured) FtpReplies.single(530, "Encryption required: use AUTH TLS first") else null

    /** Відмова на команди з даними, якщо FTPS увімкнено, а дані не під `PROT P`; інакше `null`. */
    fun dataBlock(tlsEnabled: Boolean): String? =
        if (tlsEnabled && !dataProtected) FtpReplies.single(522, "Data connection must be protected: use PROT P") else null
}

/**
 * Віртуальні шляхи сервера. Клієнт бачить лише `/…` відносно кореня; вихід за корінь (`..`)
 * відхиляється, а реальний файл додатково перевіряється через canonicalPath (симлінки).
 */
object FtpPaths {
    /** Нормалізований абсолютний віртуальний шлях або `null`, якщо [arg] виходить за корінь. */
    fun resolve(cwd: String, arg: String): String? {
        if (arg.indexOf('\u0000') >= 0) return null
        val parts = ArrayList<String>()
        if (!arg.startsWith("/")) cwd.split('/').filterTo(parts) { it.isNotEmpty() }
        for (seg in arg.split('/')) {
            when (seg) {
                "", "." -> Unit
                ".." -> if (parts.isEmpty()) return null else parts.removeAt(parts.lastIndex)
                else -> parts += seg
            }
        }
        return "/" + parts.joinToString("/")
    }

    /** Файл під [root] для віртуального шляху або `null`, якщо канонічний шлях вийшов би за корінь. */
    fun toFile(root: File, virtual: String): File? {
        val rel = virtual.trimStart('/')
        val f = if (rel.isEmpty()) root else File(root, rel)
        return try {
            val rootCanon = root.canonicalPath
            val canon = f.canonicalPath
            if (canon == rootCanon || canon.startsWith(rootCanon.trimEnd(File.separatorChar) + File.separatorChar)) f else null
        } catch (_: java.io.IOException) {
            null
        }
    }

    /** `LIST -la dir` → `dir`: параметри клієнтів ігноруємо. */
    fun stripListOptions(arg: String): String {
        var a = arg
        while (a.startsWith("-")) {
            val sp = a.indexOf(' ')
            a = if (sp < 0) "" else a.substring(sp + 1)
        }
        return a
    }
}

/** Рядки списків: Unix-стиль для LIST, факти для MLSD, час у UTC. */
object FtpListing {
    private val utc = TimeZone.getTimeZone("UTC")
    private const val HALF_YEAR_MS = 183L * 24 * 3600 * 1000

    private fun fmt(pattern: String, ms: Long, locale: Locale = Locale.US): String =
        SimpleDateFormat(pattern, locale).apply { timeZone = utc }.format(Date(ms))

    /** `yyyyMMddHHmmss` для MDTM і MLSD. */
    fun timestamp(ms: Long): String = fmt("yyyyMMddHHmmss", ms)

    fun unixLine(name: String, isDir: Boolean, size: Long, modified: Long, now: Long): String {
        val old = now - modified > HALF_YEAR_MS || modified > now + 24L * 3600 * 1000
        val date = if (old) fmt("MMM dd  yyyy", modified) else fmt("MMM dd HH:mm", modified)
        val perms = if (isDir) "drwxr-xr-x" else "-rw-r--r--"
        return "$perms 1 tvshot tvshot ${if (isDir) 4096 else size} $date $name"
    }

    fun mlsdLine(name: String, isDir: Boolean, size: Long, modified: Long): String =
        if (isDir) "type=dir;modify=${timestamp(modified)}; $name"
        else "type=file;size=$size;modify=${timestamp(modified)}; $name"
}
