package com.tvshot.launcher.core.data.alerts

import java.time.Instant
import java.time.format.DateTimeParseException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class AiuResponseDto(val raw: List<AiuAlertDto> = emptyList())

/** Запис alerts.in.ua (через ubilling, `?source=aiu&raw`); `location_uid` буває й числом. */
@Serializable
internal data class AiuAlertDto(
    @kotlinx.serialization.SerialName("location_type") val locationType: String = "",
    @kotlinx.serialization.SerialName("location_uid") val locationUid: kotlinx.serialization.json.JsonPrimitive? = null,
    @kotlinx.serialization.SerialName("alert_type") val alertType: String = "",
    @kotlinx.serialization.SerialName("started_at") val startedAt: String? = null,
    @kotlinx.serialization.SerialName("finished_at") val finishedAt: String? = null,
)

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
 * Джерело (рішення власника, LN-25.10): `https://ubilling.net.ua/aerialalerts/?source=aiu&raw` —
 * дані alerts.in.ua без ключа, список **лише активних** тривог по областях, районах, громадах і
 * містах. Немає місцевості в списку — немає й тривоги. Повітряна лише `alert_type == air_raid`;
 * артилерія й вуличні бої не рахуються. Чисті функції, без мережі.
 *
 * `location_uid` збігаються з id дерева `assets/alert_regions.txt` (його збирали з siren.pp.ua, що
 * бере ті самі id alerts.in.ua), крім двох випадків, перевірених 2026-12-12: місто має uid громади
 * + 5000 (м. Миколаїв 5926 → 926), а Крим — 29 замість 9999.
 */
object AirAlertsApi {
    const val URL = "https://ubilling.net.ua/aerialalerts/?source=aiu&raw"

    /** Годинник раніше за цю дату ще не синхронізований: тривалість не рахуємо (2024-01-01). */
    internal const val MIN_SANE_CLOCK_MS = 1_704_067_200_000L

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Регіони з повітряною тривогою: id дерева -> початок найранішої з них (мс UTC, `null`, якщо
     * час невідомий). Кидає виняток на хибному JSON.
     */
    fun parseAir(body: String): Map<String, Long?> {
        val alerts = json.decodeFromString<AiuResponseDto>(body).raw
        val out = HashMap<String, Long?>()
        for (alert in alerts) {
            if (alert.alertType != AIR || alert.finishedAt != null) continue
            val id = treeId(alert.locationType, alert.locationUid?.content.orEmpty()) ?: continue
            val started = epochMs(alert.startedAt)
            out[id] = minOfNullable(out[id], started, present = id in out)
        }
        return out
    }

    /** uid alerts.in.ua -> id дерева регіонів. */
    internal fun treeId(type: String, uid: String): String? {
        val n = uid.trim().toLongOrNull() ?: return null
        return when {
            type == "city" && n > CITY_OFFSET -> (n - CITY_OFFSET).toString()
            type == "oblast" && n == AIU_CRIMEA -> TREE_CRIMEA
            else -> n.toString()
        }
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

    private const val AIR = "air_raid"
    private const val CITY_OFFSET = 5000L
    private const val AIU_CRIMEA = 29L
    private const val TREE_CRIMEA = "9999"
}
