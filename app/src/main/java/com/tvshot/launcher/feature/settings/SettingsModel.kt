package com.tvshot.launcher.feature.settings

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.apps.AppIconStyle
import com.tvshot.launcher.core.design.AnimationMode
import com.tvshot.launcher.core.i18n.UiText

/**
 * Розділ лаунчера в сайдбарі. Щоб додати розділ (Резервна копія, Батьківський контроль,
 * FTP, Приховані застосунки), досить додати один запис у [SettingsSections.launcher]
 * та показати його вміст у відповідному екрані через `SettingsScaffold`.
 */
@Immutable
class SettingsSection(
    val id: String,
    val title: UiText,
    /** Підзаголовок над вмістом розділу. */
    val subtitle: UiText,
)

object SettingsSections {
    const val APPEARANCE = "appearance"
    const val HOME = "home"
    const val CLOCK = "clock"
    const val ISLAND = "island"
    const val MEDIA = "media"
    const val PARENTAL = "parental"
    const val BACKUP = "backup"
    const val FTP = "ftp"
    const val STOCK = "stock"

    /** Службовий id сторінок блоку Android: жоден розділ лаунчера не вибраний. */
    const val ANDROID_PAGE = "android_page"

    /** Порядок і назви взято з макета Settings. */
    val launcher: List<SettingsSection> = listOf(
        section(APPEARANCE, R.string.settings_section_appearance_title, R.string.settings_section_appearance_subtitle),
        section(HOME, R.string.settings_section_home_title, R.string.settings_section_home_subtitle),
        section(CLOCK, R.string.settings_section_clock_title, R.string.settings_section_clock_subtitle),
        section(ISLAND, R.string.settings_section_island_title, R.string.settings_section_island_subtitle),
        section(MEDIA, R.string.settings_section_media_title, R.string.settings_section_media_subtitle),
        section(PARENTAL, R.string.settings_section_parental_title, R.string.settings_section_parental_subtitle),
        section(BACKUP, R.string.settings_section_backup_title, R.string.settings_section_backup_subtitle),
        section(FTP, R.string.settings_section_ftp_title, R.string.settings_section_ftp_subtitle),
        section(STOCK, R.string.settings_section_stock_title, R.string.settings_section_stock_subtitle),
    )

    private fun section(id: String, @StringRes title: Int, @StringRes subtitle: Int) =
        SettingsSection(id, UiText.res(title), UiText.res(subtitle))

    /** Розділ сайдбара для сторінки налаштувань. */
    fun idOf(page: com.tvshot.launcher.core.nav.SettingsPage): String = when (page) {
        com.tvshot.launcher.core.nav.SettingsPage.Appearance -> APPEARANCE
        com.tvshot.launcher.core.nav.SettingsPage.Home -> HOME
        com.tvshot.launcher.core.nav.SettingsPage.Clock,
        com.tvshot.launcher.core.nav.SettingsPage.IdleTab -> CLOCK
        com.tvshot.launcher.core.nav.SettingsPage.Island -> ISLAND
        com.tvshot.launcher.core.nav.SettingsPage.Parental -> PARENTAL
        com.tvshot.launcher.core.nav.SettingsPage.Backup -> BACKUP
        com.tvshot.launcher.core.nav.SettingsPage.Ftp -> FTP
        com.tvshot.launcher.core.nav.SettingsPage.Stock -> STOCK
        com.tvshot.launcher.core.nav.SettingsPage.SysNetwork,
        com.tvshot.launcher.core.nav.SettingsPage.SysDisplay,
        com.tvshot.launcher.core.nav.SettingsPage.SysSound,
        com.tvshot.launcher.core.nav.SettingsPage.SysApps,
        com.tvshot.launcher.core.nav.SettingsPage.SysStorage,
        com.tvshot.launcher.core.nav.SettingsPage.SysDateLang,
        com.tvshot.launcher.core.nav.SettingsPage.SysSecurity,
        com.tvshot.launcher.core.nav.SettingsPage.SysAbout -> ANDROID_PAGE
    }

    fun find(id: String, sections: List<SettingsSection> = launcher): SettingsSection =
        sections.firstOrNull { it.id == id } ?: sections.first()

    /** Індекс вибраного розділу; для невідомого id 0. */
    fun indexOf(id: String, sections: List<SettingsSection> = launcher): Int =
        sections.indexOfFirst { it.id == id }.coerceAtLeast(0)
}

/** Пункт блоку Android: власна сторінка лаунчера (назва, підзаголовок) і Intent-action TvSettings як запасний перехід. */
@Immutable
class AndroidSettingItem(val id: String, val title: String, val action: String, val subtitle: String = "")

/** Чиста логіка Intent-переходів у системні налаштування (без `Context`, тестується в JVM). */
object AndroidSettingsLinks {
    /** Фолбек (`Settings.ACTION_SETTINGS`), якщо для action немає обробника (CLAUDE.md §7). */
    const val FALLBACK_ACTION = "android.settings.SETTINGS"

    /** Кнопка «Усі налаштування Android». */
    const val ALL_ACTION = FALLBACK_ACTION

    const val NETWORK = "network"
    const val DISPLAY = "display"
    const val SOUND = "sound"
    const val APPS = "apps"
    const val STORAGE = "storage"
    const val DATE_LANG = "date"
    const val SECURITY = "security"
    const val ABOUT = "about"

    /** Порядок, назви й підзаголовки з макетів Sys*: два стовпці по чотири. */
    val items: List<AndroidSettingItem> = listOf(
        AndroidSettingItem(NETWORK, "Мережа", "android.settings.WIFI_SETTINGS", "Як приставка підключається до інтернету."),
        AndroidSettingItem(DISPLAY, "Екран", "android.settings.DISPLAY_SETTINGS", "Роздільна здатність, HDR і HDMI-CEC."),
        AndroidSettingItem(SOUND, "Звук", "android.settings.SOUND_SETTINGS", "Гучність і куди йде звук."),
        AndroidSettingItem(APPS, "Застосунки", "android.settings.APPLICATION_SETTINGS", "Встановлені застосунки, їхній розмір і дозволи."),
        AndroidSettingItem(STORAGE, "Сховище", "android.settings.INTERNAL_STORAGE_SETTINGS", "Що займає місце і як його звільнити."),
        AndroidSettingItem(DATE_LANG, "Дата і мова", "android.settings.DATE_SETTINGS", "Мова системи, час і розкладки клавіатури."),
        AndroidSettingItem(SECURITY, "Безпека", "android.settings.SECURITY_SETTINGS", "Звідки ставити застосунки і хто що може."),
        AndroidSettingItem(ABOUT, "Про пристрій", "android.settings.DEVICE_INFO_SETTINGS", "Назва, перезавантаження і скидання."),
    )

    fun find(id: String): AndroidSettingItem = items.first { it.id == id }

    /** Параметри розробника: для відкриття з картки мережевого ADB (лише перехід). */
    const val DEVELOPER_ACTION = "android.settings.APPLICATION_DEVELOPMENT_SETTINGS"

    /**
     * Action, який справді слід запускати: власний, якщо [canHandle] (`resolveActivity != null`),
     * інакше [FALLBACK_ACTION].
     */
    fun resolve(action: String, canHandle: (String) -> Boolean): String =
        if (canHandle(action)) action else FALLBACK_ACTION
}

fun AnimationMode.hint(): String = when (this) {
    AnimationMode.Full -> "Масштаб, тінь і переходи"
    AnimationMode.Light -> "Легкі — тільки фокус і переходи"
    AnimationMode.Off -> "Без анімацій, фокус показує кільце"
}

enum class ThemeChoice(val label: String) {
    Light("Світла"),
    Dark("Темна"),
    Auto("Авто"),
}

enum class TileSize(val label: String, val hint: String) {
    Compact("Компактні", "10 застосунків у рядку"),
    Regular("Звичайні", "8 застосунків у рядку"),
}

/** Підпис вибору «Іконки застосунків» (LN-30). */
fun AppIconStyle.label(): String = when (this) {
    AppIconStyle.Original -> "Оригінальні"
    AppIconStyle.TvShot -> "TV-Shot"
}

fun AppIconStyle.hint(): String = when (this) {
    AppIconStyle.Original -> "Такі, як їх зробив автор застосунку"
    AppIconStyle.TvShot -> "Єдиний стиль: однотонні значки на підкладці"
}
