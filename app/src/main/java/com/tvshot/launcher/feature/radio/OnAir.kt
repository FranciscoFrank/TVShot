package com.tvshot.launcher.feature.radio

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.data.weather.HttpFetcher
import java.util.Calendar
import java.util.TimeZone
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray

/** Запис «що грало» з `o.tavr.media/<канал>` (LN-27.3). `stime` — `HH:mm:ss` за київським часом, `video` — YouTube-id або порожньо. */
@Immutable
data class TrackEntry(val stime: String, val singer: String, val song: String, val video: String = "") {
    /** `HH:mm` для списку «Нещодавно грало». */
    val time: String get() = stime.take(5)
}

/** Що показати в центральній колонці (RadioStates): трек, ефір станції між піснями або нічого. */
@Immutable
data class OnAir(val current: TrackEntry?, val recent: List<TrackEntry>) {
    /** `true`, коли поточний запис — джингл чи ведучий (стан 3 макета), а не трек. */
    val isStationBreak: Boolean get() = current == null
}

/** Клієнт `o.tavr.media`: `GET https://o.tavr.media/<канал>` → JSON-масив, найновіший запис першим. */
object TavrMedia {
    const val BASE = "https://o.tavr.media/"

    /** Після стількох невдалих запитів поспіль блок треку ховається (RadioStates, стан 4). */
    const val HIDE_AFTER_FAILURES = 3

    /** Скільки записів показуємо в «Нещодавно грало». */
    const val RECENT_LIMIT = 5

    /** Далі цього рахунок «зіграно» не показуємо: запис застарів, або часовий пояс не збігся. */
    const val MAX_ELAPSED_SEC = 20 * 60

    /** Виконавці-заглушки, що не збігаються з назвою станції (назва станції перевіряється окремо). */
    private val stationSingers = setOf("the best dance radio", "радіо релакс", "radio roks")

    fun url(channel: String) = BASE + channel

    /** Розбір відповіді; id можуть бути і числом, і рядком, тож читаємо лише потрібні поля. Сміття дає порожній список. */
    fun parse(json: String): List<TrackEntry> {
        val array: JsonArray = runCatching { Json.parseToJsonElement(json).jsonArray }.getOrNull() ?: return emptyList()
        return array.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            fun text(key: String) = (obj[key] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            val stime = text("stime")
            if (stime.isEmpty()) null else TrackEntry(stime, text("singer"), text("song"), text("video"))
        }
    }

    private fun normalize(text: String) = text.lowercase().filter { it.isLetterOrDigit() }

    /** Запис, де виконавець — сама станція («Хіт FM — Тільки хіти!»), чи порожній: не трек. */
    fun isStationBreak(entry: TrackEntry, stationName: String): Boolean {
        if (entry.song.isEmpty() || entry.singer.isEmpty()) return true
        val singer = normalize(entry.singer)
        return singer == normalize(stationName) || entry.singer.lowercase() in stationSingers
    }

    /** Стан колонки за відповіддю; `null`, якщо записів немає. Джингли не потрапляють у «Нещодавно грало». */
    fun onAir(entries: List<TrackEntry>, stationName: String): OnAir? {
        val first = entries.firstOrNull() ?: return null
        val tracks = entries.filterNot { isStationBreak(it, stationName) }
        return if (isStationBreak(first, stationName)) {
            OnAir(null, tracks.take(RECENT_LIMIT))
        } else {
            OnAir(first, tracks.drop(1).take(RECENT_LIMIT))
        }
    }

    /** Лічильник невдач: успіх скидає, невдача додає одиницю. */
    fun nextFailures(previous: Int, success: Boolean): Int = if (success) 0 else previous + 1

    fun shouldHide(failures: Int): Boolean = failures >= HIDE_AFTER_FAILURES

    /**
     * Скільки секунд минуло від [stime] (`HH:mm:ss`, час у [zone]) до [nowMs]. Північ враховується
     * (23:59 → 00:02 — новий день). `null`, якщо формат хибний чи минуло більше [MAX_ELAPSED_SEC].
     */
    fun elapsedSeconds(stime: String, nowMs: Long, zone: TimeZone = TimeZone.getTimeZone("Europe/Kiev")): Int? {
        val parts = stime.split(':')
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val s = parts.getOrNull(2)?.toIntOrNull() ?: 0
        if (h !in 0..23 || m !in 0..59 || s !in 0..59) return null
        val cal = Calendar.getInstance(zone).apply { timeInMillis = nowMs }
        val now = cal.get(Calendar.HOUR_OF_DAY) * 3600 + cal.get(Calendar.MINUTE) * 60 + cal.get(Calendar.SECOND)
        val diff = (now - (h * 3600 + m * 60 + s) + 86_400) % 86_400
        return diff.takeIf { it <= MAX_ELAPSED_SEC }
    }

    /** `m:ss` (`1:42`), понад годину `h:mm:ss`. */
    fun formatElapsed(seconds: Int): String {
        val s = seconds.coerceAtLeast(0)
        return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
    }
}

/** Завантажує й розбирає відповідь; викликати лише з `Dispatchers.IO`. Кидає `IOException` при збої мережі. */
class TavrMediaApi(private val fetcher: HttpFetcher) {
    fun fetch(channel: String, stationName: String): OnAir? =
        TavrMedia.onAir(TavrMedia.parse(fetcher.get(TavrMedia.url(channel))), stationName)
}
