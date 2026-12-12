package com.tvshot.launcher.core.data.media

/**
 * «Продовжити перегляд» (LN-10.4): незавершені відео з позицій власного плеєра, найсвіжіші
 * першими. Watch Next на API 23 немає, тож лише наш плеєр (CLAUDE.md §7).
 */
object ContinueWatching {
    /** Скільки карток у рядку на екрані Медіа (один ряд сітки). */
    const val LIMIT = 4

    /** Розмір і дата зміни файлу або `null`, якщо його немає (флешку вийнято). */
    data class FileStat(val sizeBytes: Long, val modifiedMs: Long)

    /** Незавершені відео (є позиція продовження), від останнього перегляду. Без доступу до диска. */
    fun candidates(records: Collection<PlaybackRecord>): List<PlaybackRecord> =
        records.filter { it.resumePositionMs() != null && MediaClassifier.classify(it.path) == MediaType.Video }
            .sortedByDescending { it.savedAtMs }

    /**
     * Перші [limit] кандидатів, чий файл на місці й не підмінений. [stat] читає диск, тож
     * викликати з IO; зупиняється, щойно набрано [limit].
     */
    fun pick(records: Collection<PlaybackRecord>, limit: Int = LIMIT, stat: (String) -> FileStat?): List<PlaybackRecord> =
        candidates(records).asSequence()
            .filter { r -> stat(r.path)?.let { it.sizeBytes == r.sizeBytes && it.modifiedMs == r.modifiedMs } == true }
            .take(limit)
            .toList()
}
