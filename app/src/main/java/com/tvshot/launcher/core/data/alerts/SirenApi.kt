package com.tvshot.launcher.core.data.alerts

import java.time.Instant
import java.time.format.DateTimeParseException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class SirenRegionDto(
    val regionId: String = "",
    val activeAlerts: List<SirenAlertDto> = emptyList(),
)

@Serializable
internal data class SirenAlertDto(
    val regionId: String = "",
    val type: String = "",
    val lastUpdate: String? = null,
    val activeAlertLevels: List<SirenLevelDto> = emptyList(),
)

@Serializable
internal data class SirenLevelDto(val createdAt: String? = null)

/**
 * Стан вибраної місцевості. [startedSec] і [asOfSec] — UTC-секунди: початок найранішої тривоги
 * й «зараз» за годинником приставки (синхронізується з NTP).
 */
data class AlertObservation(
    val active: Boolean,
    val startedSec: Long?,
    val asOfSec: Long?,
) {
    /** Скільки хвилин триває тривога на момент [asOfSec]; 0, якщо невідомо чи годинник позаду. */
    val elapsedMinutes: Long
        get() = if (startedSec != null && asOfSec != null) ((asOfSec - startedSec) / 60).coerceAtLeast(0) else 0
}

/**
 * Джерело: `https://siren.pp.ua/api/v3/alerts` (публічний JSON без ключа, LN-25.10) — масив
 * регіонів (область, район, громада), де зараз є тривоги. Повітряна лише `type == "AIR"`;
 * артилерія й вуличні бої не рахуються. Чисті функції, без мережі.
 */
object SirenApi {
    const val URL = "https://siren.pp.ua/api/v3/alerts"

    /** Годинник раніше за цю дату ще не синхронізований: тривалість не рахуємо (2024-01-01). */
    internal const val MIN_SANE_CLOCK_MS = 1_704_067_200_000L

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Регіони з повітряною тривогою: id -> початок найранішої з них (мс UTC, `null`, якщо час
     * невідомий). Кидає виняток на хибному JSON.
     */
    fun parseAir(body: String): Map<String, Long?> {
        val regions = json.decodeFromString<List<SirenRegionDto>>(body)
        val out = HashMap<String, Long?>()
        for (region in regions) {
            for (alert in region.activeAlerts) {
                if (alert.type != AIR) continue
                val id = alert.regionId.ifEmpty { region.regionId }
                if (id.isEmpty()) continue
                val started = alert.activeAlertLevels.mapNotNull { epochMs(it.createdAt) }.minOrNull()
                    ?: epochMs(alert.lastUpdate)
                out[id] = minOfNullable(out[id], started, present = id in out)
            }
        }
        return out
    }

    /** Чи є тривога на будь-якому id з [area] і з якого часу. [nowMs] — годинник приставки. */
    fun observe(air: Map<String, Long?>, area: AlertArea, nowMs: Long): AlertObservation {
        var active = false
        var started: Long? = null
        for ((id, start) in air) {
            if (id !in area.ids) continue
            active = true
            if (start != null && (started == null || start < started)) started = start
        }
        val asOf = if (nowMs >= MIN_SANE_CLOCK_MS) nowMs / 1000 else null
        return AlertObservation(active, started?.div(1000), asOf)
    }

    internal fun epochMs(text: String?): Long? = try {
        text?.trim()?.takeIf(String::isNotEmpty)?.let { Instant.parse(it).toEpochMilli() }
    } catch (e: DateTimeParseException) {
        null
    }

    private fun minOfNullable(old: Long?, new: Long?, present: Boolean): Long? = when {
        !present -> new
        old == null -> new
        new == null -> old
        else -> minOf(old, new)
    }

    private const val AIR = "AIR"
}
