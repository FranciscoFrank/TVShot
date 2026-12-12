package com.tvshot.launcher.feature.settings.system

import androidx.compose.runtime.Composable
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.feature.settings.SettingsNavActions
import com.tvshot.launcher.feature.settings.system.datelang.SysDateLangScreen

/** Сторінка «Дата і мова» блоку Android (LN-23.8); вміст у `datelang/`. Підпис стабільний: його викликає AppNavHost. */
@Composable
internal fun SysDateLangEntry(
    graph: AppGraph,
    nav: SettingsNavActions,
    clockText: String,
    uiMode: UiMode,
    openAndroidSetting: (action: String) -> Unit,
) {
    SysDateLangScreen(nav, clockText, openAndroidSetting)
}
