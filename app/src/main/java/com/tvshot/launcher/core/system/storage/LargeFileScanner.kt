package com.tvshot.launcher.core.system.storage

import androidx.compose.runtime.Immutable
import java.io.File

/** Великий файл у внутрішній пам'яті. */
@Immutable
data class LargeFile(val path: String, val name: String, val bytes: Long)

/**
 * Результат обходу: [totalBytes] — сума всіх переглянутих файлів, [largest] — найбільші за спаданням.
 * [complete] = `false`, якщо обхід урізано за часом чи кількістю файлів (тоді суми занижені);
 * [readable] = `false`, якщо корінь не вдалося прочитати (немає дозволу на пам'ять).
 */
@Immutable
data class ScanResult(
    val totalBytes: Long,
    val largest: List<LargeFile>,
    val filesSeen: Int,
    val complete: Boolean,
    val readable: Boolean,
)

/**
 * Обмежений обхід внутрішньої пам'яті для сторінки «Сховище» (LN-23.7): сума розмірів і кілька
 * найбільших файлів. Обхід ітеративний (без рекурсії), з жорсткими межами за часом, кількістю
 * файлів і глибиною, щоб не вантажити слабку приставку: блокує потік, викликати лише з IO.
 * Папки верхнього рівня з [skipTopLevel] пропускаються (`Android` — це дані застосунків, їх уже
 * враховано окремо, інакше вони порахуються двічі).
 */
object LargeFileScanner {
    const val DEFAULT_MIN_LARGE_BYTES: Long = 50L * 1024 * 1024
    private const val MAX_DEPTH = 12

    fun scan(
        root: File,
        skipTopLevel: Set<String> = setOf("Android"),
        topN: Int = 5,
        minLargeBytes: Long = DEFAULT_MIN_LARGE_BYTES,
        maxFiles: Int = 50_000,
        deadlineMillis: Long = 4_000L,
        nowMillis: () -> Long = System::currentTimeMillis,
    ): ScanResult {
        val start = nowMillis()
        val top = root.listFiles() ?: return ScanResult(0L, emptyList(), 0, complete = false, readable = false)
        var total = 0L
        var seen = 0
        var complete = true
        val largest = ArrayList<LargeFile>(topN + 1)
        // Стек пар (папка, глибина); для кореня беремо вже прочитаний список.
        val stack = ArrayDeque<Pair<File, Int>>()
        fun visit(entries: Array<File>, depth: Int) {
            for (f in entries) {
                if (f.isDirectory) {
                    if (depth == 0 && f.name in skipTopLevel) continue
                    if (depth < MAX_DEPTH) stack.addLast(f to depth + 1)
                } else {
                    val size = f.length()
                    total += size
                    seen++
                    if (size >= minLargeBytes) insertLargest(largest, LargeFile(f.path, f.name, size), topN)
                }
            }
        }
        visit(top, 0)
        while (stack.isNotEmpty()) {
            if (seen >= maxFiles || nowMillis() - start > deadlineMillis) {
                complete = false
                break
            }
            val (dir, depth) = stack.removeLast()
            val children = dir.listFiles() ?: continue
            visit(children, depth)
        }
        return ScanResult(total, largest.toList(), seen, complete, readable = true)
    }

    /** Тримає [list] відсортованим за спаданням і не довшим за [limit]. */
    internal fun insertLargest(list: MutableList<LargeFile>, file: LargeFile, limit: Int) {
        val index = list.indexOfFirst { it.bytes < file.bytes }.let { if (it < 0) list.size else it }
        list.add(index, file)
        while (list.size > limit) list.removeAt(list.lastIndex)
    }
}
