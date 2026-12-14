package com.tvshot.launcher.feature.settings.system

import androidx.compose.runtime.Composable
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.feature.settings.SettingsNavActions
import com.tvshot.launcher.feature.settings.system.apps.AppsPage

/**
 * Сторінка «Застосунки» блоку Android (LN-23.6). Підпис Entry стабільний, його викликає AppNavHost;
 * вміст живе в `system/apps/`.
 */
@Composable
internal fun SysAppsEntry(
    graph: AppGraph,
    nav: SettingsNavActions,
    clockText: String,
    uiMode: UiMode,
    openAndroidSetting: (action: String) -> Unit,
) {
    AppsPage(graph, nav, clockText, uiMode, openAndroidSetting)
}
