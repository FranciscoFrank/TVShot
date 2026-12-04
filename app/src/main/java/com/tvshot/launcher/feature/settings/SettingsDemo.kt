package com.tvshot.launcher.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * Демо-стан екранів налаштувань для превʼю й ручної перевірки: зміни зберігаються
 * в памʼяті (`remember`), без DataStore. Справжні екрани отримують стан із ViewModel.
 */
internal fun demoNav() = SettingsNavActions(
    onBack = {},
    onSelectSection = {},
    onAndroidItem = {},
    onAllAndroid = {},
)

@Composable
internal fun SettingsDemo() {
    var s by remember { mutableStateOf(fakeSettingsState()) }
    val actions = remember {
        SettingsActions(
            nav = demoNav(),
            onAnimation = { s = s.copy(animation = it) },
            onAccent = { s = s.copy(accent = it) },
            onTheme = { s = s.copy(theme = it) },
            onTileSize = { s = s.copy(tileSize = it) },
            onClock24 = { s = s.copy(clock24 = it) },
            onPatterns = { s = s.copy(patterns = it) },
            onStatusBar = { s = s.copy(statusBar = it) },
            onAdb = {},
        )
    }
    SettingsScreen(s, actions)
}

@Composable
internal fun ClockSettingsDemo() {
    var s by remember { mutableStateOf(fakeClockState()) }
    val actions = remember {
        ClockSettingsActions(
            nav = demoNav(),
            onOpenIdleTab = {},
            onContent = { s = s.copy(content = it) },
            onHour24 = { s = s.copy(hour24 = it) },
            onSeconds = { s = s.copy(seconds = it) },
            onDateFormat = { s = s.copy(dateFormat = it) },
            onWeather = { s = s.copy(weather = it) },
        )
    }
    ClockSettingsScreen(s, actions)
}

@Composable
internal fun IdleSettingsDemo() {
    var s by remember { mutableStateOf(fakeIdleState()) }
    val actions = remember {
        IdleSettingsActions(
            nav = demoNav(),
            onOpenHomeTab = {},
            onMode = { s = s.copy(mode = it) },
            onPhotoSource = { s = s.copy(photoSource = it) },
            onClockContent = { s = s.copy(clockContent = it) },
            onSeconds = { s = s.copy(seconds = it) },
            onWeather = { s = s.copy(weather = it) },
            onMusic = { s = s.copy(music = it) },
            onTint = { s = s.copy(tint = it) },
            onSystemScreensaver = {},
        )
    }
    IdleSettingsScreen(s, actions)
}
