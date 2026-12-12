package com.tvshot.launcher.core.data.media

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException

/** Причина невдачі файлової операції (LN-28.4); текст для користувача лежить у [FileOpException.message]. */
enum class FileOpError { Cancelled, NotWritable, NoSpace, Exists, InvalidName, NotFound, IntoItself, SameLocation, Io }

class FileOpException(val reason: FileOpError, message: String) : IOException(message)

/** Прогрес у байтах: [totalBytes] = 0 означає «невідомо» (видалення, створення). */
class FileOpProgress(val doneBytes: Long, val totalBytes: Long, val currentName: String)

/** Керування однією операцією: скасування й прогрес. Викликається з потоку IO. */
class FileOpControl(
    val isCancelled: () -> Boolean = { false },
    val onProgress: (FileOpProgress) -> Unit = {},
)

/**
 * Файлові операції над накопичувачами. Усі методи блокуючі: викликати з IO.
 * Зараз єдина реалізація — [JavaFileOperations] (прямий `java.io`); запис на знімні носії
 * без системного підпису потребує SAF-реалізації цього ж інтерфейсу (LN-28.4, окремо).
 */
interface FileOperations {
    /** Копіює файл чи папку (рекурсивно) у [dstDir]; повертає створений шлях. */
    fun copy(src: File, dstDir: File, control: FileOpControl = FileOpControl()): File

    /** Переносить у [dstDir]: `rename`, а між томами копія + видалення оригіналу. */
    fun move(src: File, dstDir: File, control: FileOpControl = FileOpControl()): File

    fun rename(src: File, newName: String): File

    fun delete(target: File, control: FileOpControl = FileOpControl())

    fun createFolder(parent: File, name: String): File
}

/** Чиста логіка імен. */
object FileNames {
    private const val MAX_LENGTH = 255

    /** Текст помилки для [name] або `null`, якщо назва прийнятна. Існування файлу тут не перевіряється. */
    fun validate(name: String): String? {
        val n = name.trim()
        return when {
            n.isEmpty() -> "Назва не може бути порожньою"
            '/' in n || '\u0000' in n -> "Назва не може містити «/»"
            n == "." || n == ".." -> "Недопустима назва"
            n.startsWith(".") -> "Назва не може починатися з крапки: файл стане прихованим"
            n.length > MAX_LENGTH -> "Назва задовга"
            else -> null
        }
    }

    /** `name`, а якщо зайнято, то `name (2).ext`, `name (3).ext`…; для папок без розширення. */
    fun unique(name: String, isDirectory: Boolean, exists: (String) -> Boolean): String {
        if (!exists(name)) return name
        val dot = name.lastIndexOf('.')
        val hasExt = !isDirectory && dot > 0
        val stem = if (hasExt) name.substring(0, dot) else name
        val ext = if (hasExt) name.substring(dot) else ""
        var i = 2
        while (true) {
            val candidate = "$stem ($i)$ext"
            if (!exists(candidate)) return candidate
            i++
        }
    }
}

class JavaFileOperations : FileOperations {

    override fun copy(src: File, dstDir: File, control: FileOpControl): File {
        requireExists(src)
        requireWritableDir(dstDir)
        if (src.isDirectory && isInside(dstDir, src)) {
            throw FileOpException(FileOpError.IntoItself, "Папку не можна скопіювати саму в себе")
        }
        val total = sizeOf(src, control)
        val free = dstDir.usableSpace
        if (free in 1 until total) {
            throw FileOpException(FileOpError.NoSpace, "Недостатньо місця на накопичувачі")
        }
        val target = File(dstDir, FileNames.unique(src.name, src.isDirectory) { File(dstDir, it).exists() })
        val state = CopyState(total, control)
        try {
            copyTree(src, target, state, 0)
        } catch (e: Throwable) {
            runCatching { target.deleteRecursively() }
            throw map(e)
        }
        return target
    }

    override fun move(src: File, dstDir: File, control: FileOpControl): File {
        requireExists(src)
        requireWritableDir(dstDir)
        if (src.isDirectory && isInside(dstDir, src)) {
            throw FileOpException(FileOpError.IntoItself, "Папку не можна перенести саму в себе")
        }
        if (src.parentFile?.canonicalPath == dstDir.canonicalPath) {
            throw FileOpException(FileOpError.SameLocation, "Файл уже в цій папці")
        }
        val target = File(dstDir, FileNames.unique(src.name, src.isDirectory) { File(dstDir, it).exists() })
        if (src.renameTo(target)) return target
        // Інший том чи файлова система: копія, і лише після успіху видаляємо оригінал.
        val copied = copy(src, dstDir, control)
        try {
            delete(src, control)
        } catch (e: FileOpException) {
            throw FileOpException(e.reason, "Скопійовано, але оригінал не видалено: ${e.message}")
        }
        return copied
    }

    override fun rename(src: File, newName: String): File {
        requireExists(src)
        val name = newName.trim()
        FileNames.validate(name)?.let { throw FileOpException(FileOpError.InvalidName, it) }
        if (name == src.name) return src
        val parent = src.parentFile ?: throw FileOpException(FileOpError.InvalidName, "Недопустима назва")
        val target = File(parent, name)
        // Зміна лише регістру на файлових системах без регістру: «існує» тут це сам файл.
        if (target.exists() && !name.equals(src.name, ignoreCase = true)) {
            throw FileOpException(FileOpError.Exists, "Файл із такою назвою вже є")
        }
        if (!parent.canWrite()) throw notWritable()
        if (!src.renameTo(target)) throw FileOpException(FileOpError.Io, "Не вдалося перейменувати")
        return target
    }

    override fun delete(target: File, control: FileOpControl) {
        requireExists(target)
        val parent = target.parentFile
        if (parent != null && !parent.canWrite()) throw notWritable()
        deleteTree(target, control, 0)
    }

    override fun createFolder(parent: File, name: String): File {
        val n = name.trim()
        FileNames.validate(n)?.let { throw FileOpException(FileOpError.InvalidName, it) }
        requireWritableDir(parent)
        val dir = File(parent, n)
        if (dir.exists()) throw FileOpException(FileOpError.Exists, "Файл чи папка з такою назвою вже є")
        if (!dir.mkdir()) throw FileOpException(FileOpError.Io, "Не вдалося створити папку")
        return dir
    }

    private class CopyState(val total: Long, val control: FileOpControl) {
        var done = 0L
    }

    private fun copyTree(src: File, dst: File, state: CopyState, depth: Int) {
        if (state.control.isCancelled()) throw cancelled()
        if (src.isDirectory) {
            if (depth > MAX_DEPTH) throw FileOpException(FileOpError.Io, "Забагато вкладених папок")
            if (!dst.mkdir()) throw FileOpException(FileOpError.Io, "Не вдалося створити папку «${dst.name}»")
            val children = src.listFiles() ?: throw FileOpException(FileOpError.Io, "Не вдалося прочитати «${src.name}»")
            for (child in children) copyTree(child, File(dst, child.name), state, depth + 1)
            dst.setLastModified(src.lastModified())
        } else {
            copyFile(src, dst, state)
        }
    }

    private fun copyFile(src: File, dst: File, state: CopyState) {
        val buffer = ByteArray(BUFFER)
        state.control.onProgress(FileOpProgress(state.done, state.total, src.name))
        FileInputStream(src).use { input ->
            FileOutputStream(dst).use { output ->
                while (true) {
                    if (state.control.isCancelled()) throw cancelled()
                    val n = input.read(buffer)
                    if (n < 0) break
                    output.write(buffer, 0, n)
                    state.done += n
                    state.control.onProgress(FileOpProgress(state.done, state.total, src.name))
                }
            }
        }
        dst.setLastModified(src.lastModified())
    }

    private fun deleteTree(f: File, control: FileOpControl, depth: Int) {
        if (control.isCancelled()) throw cancelled()
        if (f.isDirectory) {
            if (depth > MAX_DEPTH) throw FileOpException(FileOpError.Io, "Забагато вкладених папок")
            f.listFiles()?.forEach { deleteTree(it, control, depth + 1) }
        }
        control.onProgress(FileOpProgress(0, 0, f.name))
        if (!f.delete() && f.exists()) throw FileOpException(FileOpError.NotWritable, "Не вдалося видалити «${f.name}»")
    }

    private fun sizeOf(f: File, control: FileOpControl, depth: Int = 0): Long {
        if (control.isCancelled()) throw cancelled()
        if (!f.isDirectory) return f.length()
        if (depth > MAX_DEPTH) return 0L
        return f.listFiles()?.sumOf { sizeOf(it, control, depth + 1) } ?: 0L
    }

    private fun requireExists(f: File) {
        if (!f.exists()) throw FileOpException(FileOpError.NotFound, "Файл не знайдено: можливо, накопичувач відключено")
    }

    private fun requireWritableDir(dir: File) {
        if (!dir.isDirectory) throw FileOpException(FileOpError.NotFound, "Папку не знайдено")
        if (!dir.canWrite()) throw notWritable()
    }

    private fun notWritable() = FileOpException(
        FileOpError.NotWritable,
        "Сюди не можна записувати: накопичувач лише для читання або система не дає доступу",
    )

    private fun cancelled() = FileOpException(FileOpError.Cancelled, "Скасовано")

    /** Системні помилки вводу-виводу до зрозумілого тексту. */
    private fun map(e: Throwable): Throwable {
        if (e is FileOpException || e !is IOException) return e
        val text = e.message.orEmpty()
        return when {
            "ENOSPC" in text || "No space" in text -> FileOpException(FileOpError.NoSpace, "Недостатньо місця на накопичувачі")
            "EROFS" in text || "Read-only" in text || "EACCES" in text || "EPERM" in text -> notWritable()
            else -> FileOpException(FileOpError.Io, "Не вдалося записати файл${if (text.isEmpty()) "" else ": $text"}")
        }
    }

    private fun isInside(child: File, parent: File): Boolean {
        val c = child.canonicalPath
        val p = parent.canonicalPath
        return c == p || c.startsWith(p + File.separator)
    }

    private companion object {
        const val BUFFER = 256 * 1024
        const val MAX_DEPTH = 64
    }
}
