package com.tvshot.launcher.core.data.backup

import java.time.LocalDateTime
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/** Поточна схема: `major` змінюється несумісно, `minor` лише додає поля. */
const val BACKUP_SCHEMA_MAJOR = 1
const val BACKUP_SCHEMA_MINOR = 1

/**
 * Файл резервної копії (LN-16). Усі розділи необов'язкові: відсутнє поле = «лишити як є».
 *
 * БЕЗПЕКА: PIN (хеш, сіль, кількість ітерацій) у копію **ніколи не потрапляє**: у схемі немає
 * для нього жодного поля, а [BackupMerge.fromPreferences] читає лише перелічені тут ключі.
 * Після відновлення на новій приставці PIN задають заново.
 */
@Serializable
data class BackupDocument(
    val schemaVersion: Int = 0,
    val schemaMinor: Int = 0,
    val appVersion: String = "",
    /** ISO-8601, локальний час приставки. */
    val createdAt: String = "",
    val appearance: AppearanceSection? = null,
    /** Закріплені в порядку: пакет або `builtin:<id>` (формат [com.tvshot.launcher.core.data.pins.PinCodec]). */
    val pinned: List<String>? = null,
    val hiddenApps: List<String>? = null,
    val weather: WeatherSection? = null,
    /** З 1.1 (LN-25.8): регіон тривог і сирена в спокої. */
    val alerts: AlertsSection? = null,
)

/** Тема, акцент, анімації, візерунки, режим. Значення enum-ів зберігаються іменами. */
@Serializable
data class AppearanceSection(
    val theme: String? = null,
    val accent: String? = null,
    val animation: String? = null,
    val backgroundPattern: Boolean? = null,
    val uiMode: String? = null,
)

@Serializable
data class WeatherSection(
    val city: CitySection? = null,
    val enabled: Boolean? = null,
    val fahrenheit: Boolean? = null,
)

/**
 * Тривоги (LN-25.8). [enabled] = `false` вимикає тривоги; тоді [stateId] і [districtId] не читаються.
 * [calmDot] — значок острівця в спокої.
 */
@Serializable
data class AlertsSection(
    val enabled: Boolean? = null,
    val stateId: String? = null,
    val districtId: String? = null,
    val calmDot: Boolean? = null,
)

@Serializable
data class CitySection(
    val name: String,
    val region: String = "",
    val latitude: Double,
    val longitude: Double,
)

/** Результат розбору файлу. */
sealed interface BackupParseResult {
    data class Ok(val document: BackupDocument) : BackupParseResult

    /** Не JSON, не схема копії або немає версії схеми. */
    data object Invalid : BackupParseResult

    /** Копію зроблено новішою несумісною версією лаунчера. */
    data class TooNew(val major: Int) : BackupParseResult
}

object BackupCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
        prettyPrint = true
    }

    fun encode(doc: BackupDocument): String = json.encodeToString(doc)

    /**
     * Розбирає й перевіряє версію. Новіший `minor` приймається (невідоме ігнорується); старіші
     * версії мають лише `major = 1`, тож міграція поки порожня: [migrate] — єдина точка для неї.
     */
    fun decode(text: String): BackupParseResult {
        val doc = try {
            if (json.parseToJsonElement(text) !is JsonObject) return BackupParseResult.Invalid
            json.decodeFromString<BackupDocument>(text)
        } catch (e: SerializationException) {
            return BackupParseResult.Invalid
        } catch (e: IllegalArgumentException) {
            return BackupParseResult.Invalid
        }
        return when {
            doc.schemaVersion < 1 -> BackupParseResult.Invalid
            doc.schemaVersion > BACKUP_SCHEMA_MAJOR -> BackupParseResult.TooNew(doc.schemaVersion)
            else -> BackupParseResult.Ok(migrate(doc))
        }
    }

    /** Підняття старого `minor` до поточного. 1.0 → 1.1 лише додала необов'язковий розділ `alerts`, тож без змін. */
    internal fun migrate(doc: BackupDocument): BackupDocument = doc
}

/** Ім'я файлу: `tvshot-backup-YYYYMMDD-HHMM.json`. */
fun backupFileName(at: LocalDateTime): String =
    "tvshot-backup-%04d%02d%02d-%02d%02d.json".format(
        at.year, at.monthValue, at.dayOfMonth, at.hour, at.minute,
    )

/** Чи схоже ім'я на файл копії (для списку імпорту). */
fun isBackupFileName(name: String): Boolean =
    name.startsWith("tvshot-backup-") && name.endsWith(".json")
