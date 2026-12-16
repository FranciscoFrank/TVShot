package com.tvshot.launcher.feature.idle

import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.annotation.StringRes
import com.tvshot.launcher.R
import com.tvshot.launcher.feature.settings.IdleClockContent
import com.tvshot.launcher.feature.settings.IdleMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Як часто міняється фото на заставці. */
enum class IdlePhotoInterval(val label: String, @StringRes val labelRes: Int, val seconds: Int) {
    Seconds15("15 с", R.string.idle_interval_15s, 15),
    Seconds30("30 с", R.string.idle_interval_30s, 30),
    Minute1("1 хв", R.string.idle_interval_1m, 60),
    Minutes5("5 хв", R.string.idle_interval_5m, 300),
}

/**
 * Звідки фото: колекція поточного акценту (LN-12.5), папка на флешці (LN-12.7) власна папка
 * `TVShot/Заставка` з фото й відео (LN-12.17) чи векторні «Ілюстрації» (LN-12.8).
 */
enum class IdlePhotoSource(val label: String, @StringRes val labelRes: Int) {
    Accent("Під акцент", R.string.idle_source_accent),
    Usb("З флешки", R.string.idle_source_usb),
    Own("Моя заставка", R.string.idle_source_own),
    Scenes("Ілюстрації", R.string.idle_source_scenes),
}

/** Налаштування заставки (LN-12.4). Їх читають і екран налаштувань, і сама заставка. */
@Immutable
data class IdleSettingsState(
    val mode: IdleMode = IdleMode.Clock,
    val clockContent: IdleClockContent = IdleClockContent.TimeAndDate,
    val seconds: Boolean = false,
    val weather: Boolean = true,
    val music: Boolean = true,
    val photoInterval: IdlePhotoInterval = IdlePhotoInterval.Minute1,
    val photoSource: IdlePhotoSource = IdlePhotoSource.Accent,
    /** Абсолютний шлях до папки з фото на USB/SD; `null` = не вибрано. */
    val photoFolder: String? = null,
    /** «Тонувати»: фото підфарбовується під акцент (LN-12.6). */
    val tint: Boolean = false,
    /** Легке розмиття фото (LN-12.11). */
    val blur: Boolean = true,
    /** Сила розмиття 1..5 = радіус у пікселях зменшеного кадру (LN-12.14). */
    val blurStrength: Int = IdleBlur.DEFAULT_STRENGTH,
)

/** Чисте відображення Preferences ↔ модель; невідомі значення дають типові. */
object IdleSettingsCodec {
    val ModeKey = stringPreferencesKey("idle_mode")
    val ClockContentKey = stringPreferencesKey("idle_clock_content")
    val SecondsKey = booleanPreferencesKey("idle_seconds")
    val WeatherKey = booleanPreferencesKey("idle_weather")
    val MusicKey = booleanPreferencesKey("idle_music")
    val IntervalKey = stringPreferencesKey("idle_photo_interval")
    val FolderKey = stringPreferencesKey("idle_photo_folder")
    val SourceKey = stringPreferencesKey("idle_photo_source")
    val TintKey = booleanPreferencesKey("idle_tint")
    val BlurKey = booleanPreferencesKey("idle_blur")
    val BlurStrengthKey = intPreferencesKey("idle_blur_strength")

    fun decode(prefs: Preferences): IdleSettingsState {
        val d = IdleSettingsState()
        return IdleSettingsState(
            mode = enumOrDefault(prefs[ModeKey], d.mode),
            clockContent = enumOrDefault(prefs[ClockContentKey], d.clockContent),
            seconds = prefs[SecondsKey] ?: d.seconds,
            weather = prefs[WeatherKey] ?: d.weather,
            music = prefs[MusicKey] ?: d.music,
            photoInterval = enumOrDefault(prefs[IntervalKey], d.photoInterval),
            photoSource = enumOrDefault(prefs[SourceKey], d.photoSource),
            photoFolder = prefs[FolderKey]?.takeIf { it.isNotBlank() },
            tint = prefs[TintKey] ?: d.tint,
            blur = prefs[BlurKey] ?: d.blur,
            blurStrength = (prefs[BlurStrengthKey] ?: d.blurStrength).coerceIn(IdleBlur.STRENGTH_RANGE),
        )
    }

    fun encode(state: IdleSettingsState, prefs: MutablePreferences) {
        prefs[ModeKey] = state.mode.name
        prefs[ClockContentKey] = state.clockContent.name
        prefs[SecondsKey] = state.seconds
        prefs[WeatherKey] = state.weather
        prefs[MusicKey] = state.music
        prefs[IntervalKey] = state.photoInterval.name
        prefs[SourceKey] = state.photoSource.name
        val folder = state.photoFolder
        if (folder == null) prefs.remove(FolderKey) else prefs[FolderKey] = folder
        prefs[TintKey] = state.tint
        prefs[BlurKey] = state.blur
        prefs[BlurStrengthKey] = state.blurStrength
    }

    private inline fun <reified E : Enum<E>> enumOrDefault(raw: String?, default: E): E =
        enumValues<E>().firstOrNull { it.name == raw } ?: default
}

/** Налаштування заставки в DataStore (Preferences). */
class IdleSettingsStore(private val dataStore: DataStore<Preferences>) {
    val settings: Flow<IdleSettingsState> =
        dataStore.data.map(IdleSettingsCodec::decode).distinctUntilChanged()

    /** Атомарно змінює налаштування (незмінені поля лишаються). */
    suspend fun update(transform: (IdleSettingsState) -> IdleSettingsState) {
        dataStore.edit { prefs ->
            IdleSettingsCodec.encode(transform(IdleSettingsCodec.decode(prefs)), prefs)
        }
    }
}
