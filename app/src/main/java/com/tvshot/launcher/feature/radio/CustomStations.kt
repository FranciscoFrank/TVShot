package com.tvshot.launcher.feature.radio

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Результат перевірки ключа станції (LN-27.5). */
sealed interface StationKeyResult {
    data class Valid(val key: String) : StationKeyResult
    data class Invalid(val message: UiText) : StationKeyResult
}

/** Чиста логіка власних станцій: перевірка ключа, монограма, збереження списком. */
object CustomStations {
    private val keyRegex = Regex("[A-Za-z0-9_-]{2,40}")

    /**
     * Ключ станції на tavr media: частина `<станція>` з `https://tavr.tvstitch.com/<станція>`.
     * Допускається й повна адреса (береться хвіст). Дублікат вбудованої чи вже доданої станції
     * (без урахування регістру) відхиляється.
     */
    fun validate(raw: String, existing: List<RadioStation>): StationKeyResult {
        val key = raw.trim().removePrefix("https://").removePrefix("http://")
            .removePrefix("tavr.tvstitch.com/").trimEnd('/')
        if (key.isEmpty()) return StationKeyResult.Invalid(UiText.res(R.string.radio_key_empty))
        if (!keyRegex.matches(key)) {
            return StationKeyResult.Invalid(UiText.res(R.string.radio_key_format))
        }
        if (existing.any { it.slug.equals(key, ignoreCase = true) }) {
            return StationKeyResult.Invalid(UiText.res(R.string.radio_key_duplicate))
        }
        return StationKeyResult.Valid(key)
    }

    /** Монограма з ключа: перша літера велика, друга мала (`HitFM` → `Hi`). */
    fun monogram(key: String): String {
        val letters = key.filter { it.isLetterOrDigit() }.ifEmpty { key }
        return letters.take(2).let { it.take(1).uppercase() + it.drop(1).lowercase() }
    }

    /** Жанр порожній: підпис «моя станція» дає [stationGenre] за прапорцем `custom`. */
    fun station(key: String) = RadioStation(key, key, monogram(key), "", custom = true)

    /** Зберігається ключами через `\n`; зайве й дублікати відкидаються при читанні. */
    fun encode(stations: List<RadioStation>): String = stations.joinToString("\n") { it.slug }

    fun decode(raw: String?): List<RadioStation> =
        raw.orEmpty().lineSequence().map { it.trim() }
            .filter { keyRegex.matches(it) }
            .distinctBy { it.lowercase() }
            .map(::station).toList()

    /** Чи відповідь схожа на аудіопотік: 200 і `audio/…` (або ogg/mpegurl). */
    fun isAudioResponse(code: Int, contentType: String?): Boolean {
        if (code !in 200..299) return false
        val type = contentType?.lowercase().orEmpty()
        return type.startsWith("audio/") || type.contains("ogg") || type.contains("mpegurl")
    }
}

/** Власні станції в DataStore (спільне сховище налаштувань). */
class CustomStationsStore(private val dataStore: DataStore<Preferences>) {
    val stations: Flow<List<RadioStation>> = dataStore.data.map { CustomStations.decode(it[Key]) }

    suspend fun add(key: String) = dataStore.edit { prefs ->
        val list = CustomStations.decode(prefs[Key])
        if (list.none { it.slug.equals(key, ignoreCase = true) }) {
            prefs[Key] = CustomStations.encode(list + CustomStations.station(key))
        }
    }

    suspend fun remove(slug: String) = dataStore.edit { prefs ->
        prefs[Key] = CustomStations.encode(CustomStations.decode(prefs[Key]).filterNot { it.slug == slug })
    }

    companion object {
        val Key = stringPreferencesKey("radio_custom_stations")
    }
}

/** Пробний запит до потоку (викликати на IO): `null` = відповідає як аудіо, інакше текст помилки. */
fun probeStation(key: String, timeoutMs: Int = 5_000): UiText? {
    val conn = URL(RadioStation.STREAM_BASE + key).openConnection() as HttpURLConnection
    return try {
        conn.connectTimeout = timeoutMs
        conn.readTimeout = timeoutMs
        conn.setRequestProperty("Icy-MetaData", "1")
        if (CustomStations.isAudioResponse(conn.responseCode, conn.contentType)) null
        else UiText.res(R.string.radio_probe_not_radio)
    } catch (_: java.io.IOException) {
        UiText.res(R.string.radio_probe_unreachable)
    } finally {
        conn.disconnect()
    }
}
