package com.tvshot.launcher.core.data.media

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Позиція перегляду одного файлу. Ключ — шлях; [sizeBytes] і [modifiedMs] ловлять підміну
 * файлу під тією ж назвою: тоді запис недійсний.
 */
@Serializable
data class PlaybackRecord(
    val path: String,
    val sizeBytes: Long,
    val modifiedMs: Long,
    val positionMs: Long,
    val durationMs: Long,
    /** Час останнього збереження (мс епохи), за ним обрізається найстаріше. */
    val savedAtMs: Long,
)

/** Пороги політики позицій. */
object PositionPolicy {
    /** Від цієї частки файл вважається переглянутим. */
    const val WATCHED_FRACTION = 0.95f
    /** Менше цього від початку не вважаємо переглядом: відтворення піде з нуля. */
    const val MIN_RESUME_MS = 10_000L
    const val MAX_RECORDS = 300
    /** Як часто плеєр зберігає позицію під час відтворення. */
    const val SAVE_INTERVAL_MS = 10_000L
}

/** Частка 0..1; невідома тривалість дає 0. */
fun PlaybackRecord.fraction(): Float =
    if (durationMs <= 0L) 0f else (positionMs.toDouble() / durationMs).toFloat().coerceIn(0f, 1f)

fun PlaybackRecord.isWatched(): Boolean = durationMs > 0L && fraction() >= PositionPolicy.WATCHED_FRACTION

/** Позиція, з якої продовжити, або `null` (початок, переглянуто, невідома тривалість). */
fun PlaybackRecord.resumePositionMs(): Long? =
    if (isWatched() || positionMs < PositionPolicy.MIN_RESUME_MS) null else positionMs

/**
 * Усі збережені позиції; незмінний. [progressFor] і [resumeFor] повертають дані лише для
 * файлу з тими ж розміром і датою зміни.
 */
class PositionBook private constructor(private val records: Map<String, PlaybackRecord>) {
    val size: Int get() = records.size

    fun all(): Collection<PlaybackRecord> = records.values

    private fun valid(path: String, sizeBytes: Long, modifiedMs: Long): PlaybackRecord? =
        records[path]?.takeIf { it.sizeBytes == sizeBytes && it.modifiedMs == modifiedMs }

    /** Смужка на картці: лише для розпочатого й не доглянутого файлу. */
    fun progressFor(path: String, sizeBytes: Long, modifiedMs: Long): Float? {
        val r = valid(path, sizeBytes, modifiedMs) ?: return null
        return if (r.resumePositionMs() != null) r.fraction() else null
    }

    fun resumeFor(path: String, sizeBytes: Long, modifiedMs: Long): Long? =
        valid(path, sizeBytes, modifiedMs)?.resumePositionMs()

    fun isWatched(path: String, sizeBytes: Long, modifiedMs: Long): Boolean =
        valid(path, sizeBytes, modifiedMs)?.isWatched() == true

    /**
     * Додає чи замінює запис. Позиція в перших [PositionPolicy.MIN_RESUME_MS] без попередньої
     * історії не зберігається. Понад [maxRecords] викидається найстаріше за [PlaybackRecord.savedAtMs].
     */
    fun with(record: PlaybackRecord, maxRecords: Int = PositionPolicy.MAX_RECORDS): PositionBook {
        if (record.positionMs < PositionPolicy.MIN_RESUME_MS && !records.containsKey(record.path)) return this
        val next = LinkedHashMap(records)
        next[record.path] = record
        if (next.size > maxRecords) {
            next.values.sortedBy { it.savedAtMs }.take(next.size - maxRecords).forEach { next.remove(it.path) }
        }
        return PositionBook(next)
    }

    fun without(path: String): PositionBook =
        if (records.containsKey(path)) PositionBook(records - path) else this

    fun encode(): String = Json.encodeToString(ListSerializer, records.values.toList())

    companion object {
        val Empty = PositionBook(emptyMap())
        private val ListSerializer = kotlinx.serialization.builtins.ListSerializer(PlaybackRecord.serializer())

        /** Пошкоджений чи порожній рядок дає порожню книгу. */
        fun decode(raw: String?): PositionBook {
            if (raw.isNullOrEmpty()) return Empty
            val list = runCatching { Json.decodeFromString(ListSerializer, raw) }.getOrNull() ?: return Empty
            return PositionBook(list.associateBy { it.path })
        }
    }
}

/**
 * Позиції перегляду в DataStore (Preferences): один JSON-рядок на ≤ 300 записів. Room
 * відхилено: окремий процесор анотацій і ~1 МБ коду заради однієї таблиці без запитів.
 */
class PlaybackPositionStore(private val dataStore: DataStore<Preferences>) {
    private val key = stringPreferencesKey("playback_positions")

    val book: Flow<PositionBook> = dataStore.data.map { PositionBook.decode(it[key]) }

    suspend fun save(record: PlaybackRecord) {
        dataStore.edit { prefs ->
            prefs[key] = PositionBook.decode(prefs[key]).with(record).encode()
        }
    }

    suspend fun current(): PositionBook = book.first()
}
