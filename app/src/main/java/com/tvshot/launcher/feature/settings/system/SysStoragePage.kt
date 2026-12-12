package com.tvshot.launcher.feature.settings.system

import androidx.compose.runtime.Composable
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.feature.settings.SettingsNavActions
import com.tvshot.launcher.feature.settings.system.storage.StoragePage

/**
 * Сторінка «Сховище» блоку Android (LN-23.7). Підпис Entry стабільний, його викликає AppNavHost;
 * вміст живе в `system/storage/`.
 */
@Composable
internal fun SysStorageEntry(
    graph: AppGraph,
    nav: SettingsNavActions,
    clockText: String,
    uiMode: UiMode,
    openAndroidSetting: (action: String) -> Unit,
) {
    StoragePage(graph, nav, clockText, uiMode, openAndroidSetting)
}
