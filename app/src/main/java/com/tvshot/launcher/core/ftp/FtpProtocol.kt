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
