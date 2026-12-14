package com.tvshot.launcher.feature.settings.system

import androidx.compose.runtime.Composable
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.feature.settings.SettingsNavActions
import com.tvshot.launcher.feature.settings.system.security.SysSecurityScreen

/** Сторінка «Безпека» блоку Android (LN-23.9); вміст у `security/`. Підпис стабільний: його викликає AppNavHost. */
@Composable
internal fun SysSecurityEntry(
    graph: AppGraph,
    nav: SettingsNavActions,
    clockText: String,
    uiMode: UiMode,
    openAndroidSetting: (action: String) -> Unit,
) {
    SysSecurityScreen(graph, nav, clockText, uiMode, openAndroidSetting)
}
