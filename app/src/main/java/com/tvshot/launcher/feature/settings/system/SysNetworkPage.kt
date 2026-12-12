package com.tvshot.launcher.feature.settings.system

import androidx.compose.runtime.Composable
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.feature.settings.SettingsNavActions
import com.tvshot.launcher.feature.settings.system.network.SysNetworkScreen

/**
 * Сторінка «Network» блоку Android (LN-23.3). Підпис Entry стабільний, його викликає AppNavHost;
 * вміст у `network/SysNetworkScreen.kt`.
 */
@Composable
internal fun SysNetworkEntry(
    graph: AppGraph,
    nav: SettingsNavActions,
    clockText: String,
    uiMode: UiMode,
    openAndroidSetting: (action: String) -> Unit,
) {
    SysNetworkScreen(nav, clockText, openAndroidSetting)
}
