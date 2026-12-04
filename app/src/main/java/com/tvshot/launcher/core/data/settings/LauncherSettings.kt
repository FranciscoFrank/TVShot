package com.tvshot.launcher.core.data.settings

import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.AnimationMode
import com.tvshot.launcher.core.design.ThemeMode
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Вибір теми користувачем; [Auto] обирає Світлу/Темну за часом доби. */
enum class ThemePreference { Light, Dark, Auto }

/** «Простий» (типово) ховає технічні речі, «Розширений» показує їх (LN-3). */
enum class UiMode { Simple, Advanced }

@Immutable
data class LauncherSettingsState(
    val theme: ThemePreference = ThemePreference.Light,
    val accent: Accent = Accent.Olive,
    val animationMode: AnimationMode = AnimationMode.Light,
    val backgroundPattern: Boolean = true,
    val uiMode: UiMode = UiMode.Simple,
)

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

    fun decode(prefs: Preferences): LauncherSettingsState {
        val d = LauncherSettingsState()
        return LauncherSettingsState(
            theme = enumOrDefault(prefs[ThemeKey], d.theme),
            accent = enumOrDefault(prefs[AccentKey], d.accent),
            animationMode = enumOrDefault(prefs[AnimationKey], d.animationMode),
            backgroundPattern = prefs[PatternKey] ?: d.backgroundPattern,
            uiMode = enumOrDefault(prefs[UiModeKey], d.uiMode),
        )
    }

    fun encode(state: LauncherSettingsState, prefs: MutablePreferences) {
        prefs[ThemeKey] = state.theme.name
        prefs[AccentKey] = state.accent.name
        prefs[AnimationKey] = state.animationMode.name
        prefs[PatternKey] = state.backgroundPattern
        prefs[UiModeKey] = state.uiMode.name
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
}
