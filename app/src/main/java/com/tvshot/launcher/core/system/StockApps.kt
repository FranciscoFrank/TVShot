package com.tvshot.launcher.core.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.Immutable

/** Стоковий застосунок приставки, який TV-Shot замінює (LN-28.5). [replacement] — чим саме. */
@Immutable
data class StockApp(val pkg: String, val label: String, val replacement: String)

/** Стан пакета на приставці. */
enum class StockAppState { Enabled, Disabled, Missing }

/**
 * Каталог стокових застосунків для сторінки «Стокові застосунки» і захист від вимкнення того, без
 * чого приставка не працює. Вердикти й залежності — у `docs/PACKAGES.md`. Чиста логіка.
 */
object StockApps {
    /**
     * Пакети, які сторінка ніколи не вимикає: запасний лаунчер (CLAUDE.md §1), системні
     * налаштування, Play і сам TV-Shot.
     */
    private val protectedPackages = setOf(
        "com.android.launcher",
        "com.android.tv.settings",
        "com.android.settings",
        "com.android.providers.settings",
        "com.android.packageinstaller",
        "com.android.vending",
        "com.google.android.gms",
        "com.droidlogic",
        "com.droidlogic.mboxlauncher",
        "com.tvshot.launcher",
        "com.tvshot.launcher.debug",
    )

    val catalog: List<StockApp> = listOf(
        StockApp("com.android.music", "Music", "наш плеєр музики"),
        StockApp("com.droidlogic.videoplayer", "MoviePlayer", "наш відеоплеєр"),
        StockApp("com.droidlogic.imageplayer", "ImagePlayer", "наш перегляд фото"),
        StockApp("com.android.gallery3d", "Gallery", "Медіа → Фото"),
        StockApp("com.droidlogic.FileBrower", "FileBrowser", "Медіа (файловий менеджер — LN-28.3)"),
        StockApp("com.droidlogic.appinstall", "AppInstaller", "системний установник пакетів"),
        StockApp("com.android.browser", "Browser", "Chrome"),
        StockApp("com.droidlogic.PPPoE", "PPPoE", "не потрібен для Ethernet і Wi-Fi"),
        StockApp("com.droidlogic.mediacenter", "Media Center", "без нього немає DLNA й AirPlay"),
        StockApp("com.droidlogic.otaupgrade", "UPDATE&BACKUP", "сервер оновлень виробника не працює"),
        StockApp("com.thirdparty.superuser", "Superuser", "діалог root; сам su лишається"),
    )

    fun isProtected(pkg: String): Boolean = pkg in protectedPackages

    /** Чи можна змінити стан: пакет є, він не захищений і дозвіл видано. */
    fun canToggle(pkg: String, state: StockAppState, permitted: Boolean): Boolean =
        permitted && state != StockAppState.Missing && !isProtected(pkg)
}

/**
 * Вмикає й вимикає стокові пакети через `PackageManager` (потрібен
 * `CHANGE_COMPONENT_ENABLED_STATE`, його дає платформний підпис збірки `system`). Вимкнення
 * `DISABLED_USER` оборотне: той самий перемикач повертає пакет. Блокує потік: викликати з IO.
 */
class StockAppsControl(private val context: Context) {
    private val pm: PackageManager get() = context.packageManager

    fun canChange(): Boolean =
        context.checkCallingOrSelfPermission(Manifest.permission.CHANGE_COMPONENT_ENABLED_STATE) ==
            PackageManager.PERMISSION_GRANTED

    fun state(pkg: String): StockAppState {
        val info = try {
            @Suppress("DEPRECATION")
            pm.getApplicationInfo(pkg, PackageManager.GET_DISABLED_COMPONENTS)
        } catch (e: PackageManager.NameNotFoundException) {
            return StockAppState.Missing
        }
        val setting = pm.getApplicationEnabledSetting(pkg)
        val enabled = when (setting) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> info.enabled
            else -> false
        }
        return if (enabled) StockAppState.Enabled else StockAppState.Disabled
    }

    /** `true`, якщо стан змінено. Захищені пакети не чіпає. */
    fun setEnabled(pkg: String, enabled: Boolean): Boolean {
        if (StockApps.isProtected(pkg) || !canChange()) return false
        return runCatching {
            pm.setApplicationEnabledSetting(
                pkg,
                if (enabled) PackageManager.COMPONENT_ENABLED_STATE_DEFAULT else PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
                0,
            )
        }.isSuccess
    }
}
