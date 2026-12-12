package com.tvshot.launcher.feature.settings.system

import androidx.compose.runtime.Composable
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.feature.settings.AndroidSettingsLinks
import com.tvshot.launcher.feature.settings.SettingsNavActions

/**
 * Сторінка «Security» блоку Android (LN-23): поки заглушка з переходом у системний екран безпеки.
 * Підпис Entry стабільний, його викликає AppNavHost; решту (стан, рядки, права колонка)
 * сторінка тримає у своєму файлі.
 */
@Composable
internal fun SysSecurityEntry(
    graph: AppGraph,
    nav: SettingsNavActions,
    clockText: String,
    uiMode: UiMode,
    openAndroidSetting: (action: String) -> Unit,
) {
    SysPageScaffold(AndroidSettingsLinks.SECURITY, clockText, nav) { first ->
        SysOpenInAndroidRow(AndroidSettingsLinks.SECURITY, openAndroidSetting, focusRequester = first)
    }
}
