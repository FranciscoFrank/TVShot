package com.tvshot.launcher.feature.settings.system

import androidx.compose.runtime.Composable
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.feature.settings.SettingsNavActions
import com.tvshot.launcher.feature.settings.system.display.SysDisplayScreen

/**
 * Сторінка «Display» блоку Android (LN-23.4). Підпис Entry стабільний, його викликає AppNavHost;
 * вміст у `display/SysDisplayScreen.kt`.
 */
@Composable
internal fun SysDisplayEntry(
    graph: AppGraph,
    nav: SettingsNavActions,
    clockText: String,
    uiMode: UiMode,
    openAndroidSetting: (action: String) -> Unit,
) {
    SysDisplayScreen(nav, clockText, openAndroidSetting)
}
