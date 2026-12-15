package com.tvshot.launcher.core.data.settings

import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tvshot.launcher.core.data.apps.AppIconStyle
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.AnimationMode
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.system.ClockContent
import com.tvshot.launcher.core.system.ClockOptions
import com.tvshot.launcher.core.system.DateFormatChoice
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Вибір теми користувачем; [Auto] обирає Світлу/Темну за часом доби. */
enum class ThemePreference { Light, Dark, Auto }

/** «Простий» (типово) ховає технічні речі, «Розширений» показує їх (LN-3). */
enum class UiMode { Simple, Advanced }

/** Розмір плиток головного екрана (LN-7.5). */
enum class TileSizePreference { Regular, Compact }

@Immutable
data class LauncherSettingsState(
    val theme: ThemePreference = ThemePreference.Light,
    val accent: Accent = Accent.Olive,
    val animationMode: AnimationMode = AnimationMode.Light,
    val backgroundPattern: Boolean = true,
    val uiMode: UiMode = UiMode.Simple,
    val tileSize: TileSizePreference = TileSizePreference.Regular,
    /** Рядок стану внизу головного екрана; показується лише в «Розширеному» режимі. */
    val statusBar: Boolean = true,
    val clockContent: ClockContent = ClockContent.TimeAndDate,
    val clockHour24: Boolean = true,
    val clockSeconds: Boolean = false,
    val dateFormat: DateFormatChoice = DateFormatChoice.Long,
    /** «Показувати підказки» (LN-4.3); у «Простому» режимі підказки є завжди. */
    val showHints: Boolean = true,
    /** «Швидкий відгук процесора» (LN-14.6): governor `interactive` і мінімум 500 МГц (LN-17.5); діє лише в збірці `system`. */
    val fastCpu: Boolean = true,
    /** Іконки застосунків: оригінальні чи власні в стилі TV-Shot (LN-30). */
    val appIconStyle: AppIconStyle = AppIconStyle.TvShot,
    /** Монограми замість чужих іконок для застосунків без власного значка (лише TV-Shot). */
    val monogramsForUnmapped: Boolean = false,
    /** «Сезонне оформлення» (LN-29): сніг, гарбузи, мушлі за датою; ховається разом із візерунками фону. */
    val seasonalDecor: Boolean = true,
) {
    /** Параметри годинника головного екрана. */
    val clockOptions: ClockOptions
        get() = ClockOptions(clockContent, clockHour24, clockSeconds, dateFormat)
}

/** Автотема: темна з 20:00 до 07:00 (за локальним часом). */
const val AUTO_DARK_FROM_HOUR = 20
const val AUTO_DARK_UNTIL_HOUR = 7

/** Чиста функція: яка тема діє о [time]. Межі: 20:00 уже темна, 07:00 уже світла. */
fun autoThemeFor(
    time: LocalTime,
    darkFromHour: Int = AUTO_DARK_FROM_HOUR,
    darkUntilHour: Int = AUTO_DARK_UNTIL_HOUR,
): ThemeMode {
    val h = time.hour
    val dark = if (darkFromHour > darkUntilHour) h >= darkFromHour || h < darkUntilHour
    else h in darkFromHour until darkUntilHour
    return if (dark) ThemeMode.Dark else ThemeMode.Light
}

/** Перетворює вибір користувача на фактичну тему. */
fun ThemePreference.resolve(now: LocalTime): ThemeMode = when (this) {
    ThemePreference.Light -> ThemeMode.Light
    ThemePreference.Dark -> ThemeMode.Dark
    ThemePreference.Auto -> autoThemeFor(now)
}

/** Чисте відображення Preferences ↔ модель; невідомі значення дають типові. */
object LauncherSettingsCodec {
    val ThemeKey = stringPreferencesKey("settings_theme")
    val AccentKey = stringPreferencesKey("settings_accent")
    val AnimationKey = stringPreferencesKey("settings_animation")
    val PatternKey = booleanPreferencesKey("settings_background_pattern")
    val UiModeKey = stringPreferencesKey("settings_ui_mode")
    val TileSizeKey = stringPreferencesKey("settings_tile_size")
    val StatusBarKey = booleanPreferencesKey("settings_status_bar")
    val ClockContentKey = stringPreferencesKey("settings_clock_content")
    val ClockHour24Key = booleanPreferencesKey("settings_clock_24h")
    val ClockSecondsKey = booleanPreferencesKey("settings_clock_seconds")
    val DateFormatKey = stringPreferencesKey("settings_date_format")
    val HintsKey = booleanPreferencesKey("settings_show_hints")
    val FastCpuKey = booleanPreferencesKey("settings_fast_cpu")
    val AppIconStyleKey = stringPreferencesKey("settings_app_icon_style")
    val MonogramsKey = booleanPreferencesKey("settings_app_monograms")
    val SeasonalKey = booleanPreferencesKey("settings_seasonal_decor")

    /** Усі ключі налаштувань лаунчера (для скидання). */
    val allKeys: List<Preferences.Key<*>> = listOf(
        ThemeKey, AccentKey, AnimationKey, PatternKey, UiModeKey, TileSizeKey, StatusBarKey,
        ClockContentKey, ClockHour24Key, ClockSecondsKey, DateFormatKey, HintsKey, FastCpuKey,
        AppIconStyleKey, MonogramsKey, SeasonalKey,
    )

    fun decode(prefs: Preferences): LauncherSettingsState {
        val d = LauncherSettingsState()
        return LauncherSettingsState(
            theme = enumOrDefault(prefs[ThemeKey], d.theme),
            accent = enumOrDefault(prefs[AccentKey], d.accent),
            animationMode = enumOrDefault(prefs[AnimationKey], d.animationMode),
            backgroundPattern = prefs[PatternKey] ?: d.backgroundPattern,
            uiMode = enumOrDefault(prefs[UiModeKey], d.uiMode),
            tileSize = enumOrDefault(prefs[TileSizeKey], d.tileSize),
            statusBar = prefs[StatusBarKey] ?: d.statusBar,
            clockContent = enumOrDefault(prefs[ClockContentKey], d.clockContent),
            clockHour24 = prefs[ClockHour24Key] ?: d.clockHour24,
            clockSeconds = prefs[ClockSecondsKey] ?: d.clockSeconds,
            dateFormat = enumOrDefault(prefs[DateFormatKey], d.dateFormat),
            showHints = prefs[HintsKey] ?: d.showHints,
            fastCpu = prefs[FastCpuKey] ?: d.fastCpu,
            appIconStyle = enumOrDefault(prefs[AppIconStyleKey], d.appIconStyle),
            monogramsForUnmapped = prefs[MonogramsKey] ?: d.monogramsForUnmapped,
            seasonalDecor = prefs[SeasonalKey] ?: d.seasonalDecor,
        )
    }

    fun encode(state: LauncherSettingsState, prefs: MutablePreferences) {
        prefs[ThemeKey] = state.theme.name
        prefs[AccentKey] = state.accent.name
        prefs[AnimationKey] = state.animationMode.name
        prefs[PatternKey] = state.backgroundPattern
        prefs[UiModeKey] = state.uiMode.name
        prefs[TileSizeKey] = state.tileSize.name
        prefs[StatusBarKey] = state.statusBar
        prefs[ClockContentKey] = state.clockContent.name
        prefs[ClockHour24Key] = state.clockHour24
        prefs[ClockSecondsKey] = state.clockSeconds
        prefs[DateFormatKey] = state.dateFormat.name
        prefs[HintsKey] = state.showHints
        prefs[FastCpuKey] = state.fastCpu
        prefs[AppIconStyleKey] = state.appIconStyle.name
        prefs[MonogramsKey] = state.monogramsForUnmapped
        prefs[SeasonalKey] = state.seasonalDecor
    }

    private inline fun <reified E : Enum<E>> enumOrDefault(raw: String?, default: E): E =
        enumValues<E>().firstOrNull { it.name == raw } ?: default
}

/** Налаштування лаунчера в DataStore (Preferences). */
class LauncherSettings(private val dataStore: DataStore<Preferences>) {
    val settings: Flow<LauncherSettingsState> =
        dataStore.data.map(LauncherSettingsCodec::decode).distinctUntilChanged()

    /** Атомарно змінює налаштування (незмінені поля лишаються). */
    suspend fun update(transform: (LauncherSettingsState) -> LauncherSettingsState) {
        dataStore.edit { prefs ->
            LauncherSettingsCodec.encode(transform(LauncherSettingsCodec.decode(prefs)), prefs)
        }
    }

    suspend fun setTheme(value: ThemePreference) = update { it.copy(theme = value) }
    suspend fun setAccent(value: Accent) = update { it.copy(accent = value) }
    suspend fun setAnimationMode(value: AnimationMode) = update { it.copy(animationMode = value) }
    suspend fun setBackgroundPattern(value: Boolean) = update { it.copy(backgroundPattern = value) }
    suspend fun setUiMode(value: UiMode) = update { it.copy(uiMode = value) }
    suspend fun setTileSize(value: TileSizePreference) = update { it.copy(tileSize = value) }
    suspend fun setStatusBar(value: Boolean) = update { it.copy(statusBar = value) }
    suspend fun setClockContent(value: ClockContent) = update { it.copy(clockContent = value) }
    suspend fun setClockHour24(value: Boolean) = update { it.copy(clockHour24 = value) }
    suspend fun setClockSeconds(value: Boolean) = update { it.copy(clockSeconds = value) }
    suspend fun setDateFormat(value: DateFormatChoice) = update { it.copy(dateFormat = value) }
    suspend fun setShowHints(value: Boolean) = update { it.copy(showHints = value) }
    suspend fun setFastCpu(value: Boolean) = update { it.copy(fastCpu = value) }
    suspend fun setAppIconStyle(value: AppIconStyle) = update { it.copy(appIconStyle = value) }
    suspend fun setMonogramsForUnmapped(value: Boolean) = update { it.copy(monogramsForUnmapped = value) }
    suspend fun setSeasonalDecor(value: Boolean) = update { it.copy(seasonalDecor = value) }
}
