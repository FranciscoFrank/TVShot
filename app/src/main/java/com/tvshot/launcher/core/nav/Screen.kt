package com.tvshot.launcher.core.nav

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.data.media.EntrySort
import com.tvshot.launcher.feature.settings.AndroidSettingsLinks
import com.tvshot.launcher.feature.settings.SettingsSections

/** Сторінки налаштувань лаунчера; [IdleTab] — друга вкладка розділу «Годинник і заставка». */
enum class SettingsPage { Appearance, Home, Clock, IdleTab, Island, Media, Parental, Backup, Ftp, Stock,
    SysNetwork, SysDisplay, SysSound, SysApps, SysStorage, SysDateLang, SysSecurity, SysAbout,
}

/**
 * Пункти призначення власного стека екранів (CLAUDE.md §2). [Home] — корінь стека: його
 * ніколи не знімають. Екрани лише з ідентифікаторами, без важких об'єктів.
 */
@Immutable
sealed interface Screen {
    data object Home : Screen
    data class Settings(val page: SettingsPage = SettingsPage.Appearance) : Screen
    data object WeatherSettings : Screen
    data object AlertSettings : Screen
    data object EcoFlowSettings : Screen
    data object HiddenApps : Screen
    data object Media : Screen
    data object Cast : Screen
    data object Radio : Screen
    /** [path] — абсолютний шлях до файлу з браузера медіа. */
    data class VideoPlayer(val path: String, val sort: EntrySort = EntrySort.NameAsc) : Screen
    data class MusicPlayer(val path: String, val sort: EntrySort = EntrySort.NameAsc) : Screen
    data class PhotoViewer(val path: String, val sort: EntrySort = EntrySort.NameAsc, val gallery: Boolean = false) : Screen
    /** Показ PDF-презентації на весь екран (LN-32). */
    data class PdfViewer(val path: String) : Screen
    data object Idle : Screen
    data object Pin : Screen
    data object Onboarding : Screen

    companion object {
        /**
         * Екран для запису сайдбара налаштувань або `null`, якщо розділ без екрана.
         */
        fun forSection(sectionId: String): Screen? = when (sectionId) {
            SettingsSections.APPEARANCE -> Settings(SettingsPage.Appearance)
            SettingsSections.HOME -> Settings(SettingsPage.Home)
            SettingsSections.CLOCK -> Settings(SettingsPage.Clock)
            SettingsSections.ISLAND -> Settings(SettingsPage.Island)
            SettingsSections.MEDIA -> Settings(SettingsPage.Media)
            SettingsSections.PARENTAL -> Settings(SettingsPage.Parental)
            SettingsSections.BACKUP -> Settings(SettingsPage.Backup)
            SettingsSections.FTP -> Settings(SettingsPage.Ftp)
            SettingsSections.STOCK -> Settings(SettingsPage.Stock)
            else -> null
        }

        /** Власна сторінка для пункту блоку Android (`AndroidSettingsLinks.items`). */
        fun forAndroidItem(id: String): Screen? = when (id) {
            AndroidSettingsLinks.NETWORK -> Settings(SettingsPage.SysNetwork)
            AndroidSettingsLinks.DISPLAY -> Settings(SettingsPage.SysDisplay)
            AndroidSettingsLinks.SOUND -> Settings(SettingsPage.SysSound)
            AndroidSettingsLinks.APPS -> Settings(SettingsPage.SysApps)
            AndroidSettingsLinks.STORAGE -> Settings(SettingsPage.SysStorage)
            AndroidSettingsLinks.DATE_LANG -> Settings(SettingsPage.SysDateLang)
            AndroidSettingsLinks.SECURITY -> Settings(SettingsPage.SysSecurity)
            AndroidSettingsLinks.ABOUT -> Settings(SettingsPage.SysAbout)
            else -> null
        }

        /** Екран для налагоджувального extra `screen` (лише debug-збірка), `null` = невідомо. */
        fun forDebugName(name: String?): Screen? = when (name?.lowercase()) {
            "settings" -> Settings()
            "stock" -> Settings(SettingsPage.Stock)
            "island" -> Settings(SettingsPage.Island)
            "media-settings" -> Settings(SettingsPage.Media)
            "sysnetwork" -> Settings(SettingsPage.SysNetwork)
            "sysdisplay" -> Settings(SettingsPage.SysDisplay)
            "syssound" -> Settings(SettingsPage.SysSound)
            "sysapps" -> Settings(SettingsPage.SysApps)
            "sysstorage" -> Settings(SettingsPage.SysStorage)
            "sysdatelang" -> Settings(SettingsPage.SysDateLang)
            "syssecurity" -> Settings(SettingsPage.SysSecurity)
            "sysabout" -> Settings(SettingsPage.SysAbout)
            "weather" -> WeatherSettings
            "alerts" -> AlertSettings
            "ecoflow" -> EcoFlowSettings
            "hidden" -> HiddenApps
            "media" -> Media
            "cast" -> Cast
            "radio" -> Radio
            "idle" -> Idle
            "pin" -> Pin
            "onboarding" -> Onboarding
            else -> null
        }
    }
}
