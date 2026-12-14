package com.tvshot.launcher.feature.settings.system

import androidx.compose.runtime.Composable
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.feature.settings.SettingsNavActions
import com.tvshot.launcher.feature.settings.system.sound.SysSoundScreen

/** Сторінка «Звук» блоку Android (LN-23.5); вміст у `sound/`. Підпис стабільний: його викликає AppNavHost. */
@Composable
internal fun SysSoundEntry(
    graph: AppGraph,
    nav: SettingsNavActions,
    clockText: String,
    uiMode: UiMode,
    openAndroidSetting: (action: String) -> Unit,
) {
    SysSoundScreen(nav, clockText, openAndroidSetting)
}
