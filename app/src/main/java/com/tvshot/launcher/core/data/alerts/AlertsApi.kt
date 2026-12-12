package com.tvshot.launcher.core.data.alerts

import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class AlertsDto(
    val cachedat: String? = null,
    val states: Map<String, AlertStateDto> = emptyMap(),
)

@Serializable
internal data class AlertStateDto(
    val alertnow: Boolean = false,
    val changed: String? = null,
)

/**
 * Стан однієї області. [startedSec] і [asOfSec] — «наївний» час сервера (Київ) у секундах:
 * різниця коректна без часового поясу й не залежить від годинника приставки.
 */
data class AlertObservation(
    val active: Boolean,
    val startedSec: Long?,
    val asOfSec: Long?,
) {
    /** Скільки хвилин триває тривога на момент [asOfSec]; 0, якщо невідомо. */
    val elapsedMinutes: Long
        get() = if (startedSec != null && asOfSec != null) ((asOfSec - startedSec) / 60).coerceAtLeast(0) else 0
}

/**
 * Джерело: `https://ubilling.net.ua/aerialalerts/` (публічний JSON без ключа, кеш 60 с,
 * частіші запити дають 429). Чисті функції, без мережі.
 */
object AlertsApi {
    const val URL = "https://ubilling.net.ua/aerialalerts/"

    private val json = Json { ignoreUnknownKeys = true }
    private val stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    /** Стан [region] у [body]; `null`, якщо області у відповіді немає. Кидає виняток на хибному JSON. */
    fun parse(body: String, region: String): AlertObservation? {
        val dto = json.decodeFromString<AlertsDto>(body)
        val key = AlertRegions.match(dto.states.keys, region) ?: return null
        val state = dto.states.getValue(key)
        return AlertObservation(
            active = state.alertnow,
            startedSec = state.changed?.let(::seconds),
            asOfSec = dto.cachedat?.let(::seconds),
        )
    }

    internal fun seconds(text: String): Long? = try {
        LocalDateTime.parse(text.trim(), stamp).toEpochSecond(ZoneOffset.UTC)
    } catch (e: java.time.format.DateTimeParseException) {
        null
    }
}
