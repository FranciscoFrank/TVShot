package com.tvshot.launcher.feature.settings

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.design.AnimationMode

/**
 * Розділ лаунчера в сайдбарі. Щоб додати розділ (Резервна копія, Батьківський контроль,
 * FTP, Приховані застосунки), досить додати один запис у [SettingsSections.launcher]
 * та показати його вміст у відповідному екрані через `SettingsScaffold`.
 */
@Immutable
class SettingsSection(
    val id: String,
    val title: String,
    /** Підзаголовок над вмістом розділу. */
    val subtitle: String,
)

object SettingsSections {
    const val APPEARANCE = "appearance"
    const val HOME = "home"
    const val CLOCK = "clock"
    const val MEDIA = "media"
    const val PARENTAL = "parental"
    const val BACKUP = "backup"
    const val FTP = "ftp"
    const val STOCK = "stock"

    /** Порядок і назви взято з макета Settings. */
    val launcher: List<SettingsSection> = listOf(
        SettingsSection(
            APPEARANCE,
            "Вигляд і анімації",
            "Як виглядає і поводиться лаунчер. Системні параметри — у блоці Android зліва.",
        ),
        SettingsSection(HOME, "Головний екран", "Закріплені застосунки, сітка і порядок."),
        SettingsSection(
            CLOCK,
            "Годинник і заставка",
            "Що показувати на головному екрані та під час бездіяльності.",
        ),
        SettingsSection(MEDIA, "Медіа і плеєр", "Папки, підписи й поведінка плеєра."),
        SettingsSection(PARENTAL, "Батьківський контроль", "Режими та PIN-код."),
        SettingsSection(BACKUP, "Резервна копія", "Збереження й відновлення налаштувань."),
        SettingsSection(FTP, "FTP-сервер", "Файли приставки з компʼютера в домашній мережі — у «Розширеному» режимі."),
        SettingsSection(STOCK, "Стокові застосунки", "Системні застосунки приставки, які TV-Shot замінює: вимкнути чи повернути."),
    )

    /** Розділ сайдбара для сторінки налаштувань. */
    fun idOf(page: com.tvshot.launcher.core.nav.SettingsPage): String = when (page) {
        com.tvshot.launcher.core.nav.SettingsPage.Appearance -> APPEARANCE
        com.tvshot.launcher.core.nav.SettingsPage.Home -> HOME
        com.tvshot.launcher.core.nav.SettingsPage.Clock,
        com.tvshot.launcher.core.nav.SettingsPage.IdleTab -> CLOCK
        com.tvshot.launcher.core.nav.SettingsPage.Parental -> PARENTAL
        com.tvshot.launcher.core.nav.SettingsPage.Backup -> BACKUP
        com.tvshot.launcher.core.nav.SettingsPage.Ftp -> FTP
        com.tvshot.launcher.core.nav.SettingsPage.Stock -> STOCK
    }

    fun find(id: String, sections: List<SettingsSection> = launcher): SettingsSection =
        sections.firstOrNull { it.id == id } ?: sections.first()

    /** Індекс вибраного розділу; для невідомого id 0. */
    fun indexOf(id: String, sections: List<SettingsSection> = launcher): Int =
        sections.indexOfFirst { it.id == id }.coerceAtLeast(0)
}

/** Один пункт блоку Android: назва й Intent-action, що відкриває відповідний екран TvSettings. */
@Immutable
class AndroidSettingItem(val id: String, val title: String, val action: String)

/** Чиста логіка Intent-переходів у системні налаштування (без `Context`, тестується в JVM). */
object AndroidSettingsLinks {
    /** Фолбек (`Settings.ACTION_SETTINGS`), якщо для action немає обробника (CLAUDE.md §7). */
    const val FALLBACK_ACTION = "android.settings.SETTINGS"

    /** Кнопка «Усі налаштування Android». */
    const val ALL_ACTION = FALLBACK_ACTION

    /** Порядок і назви з макета: два стовпці по п'ять. */
    val items: List<AndroidSettingItem> = listOf(
        AndroidSettingItem("network", "Мережа", "android.settings.WIRELESS_SETTINGS"),
        AndroidSettingItem("bluetooth", "Bluetooth", "android.settings.BLUETOOTH_SETTINGS"),
        AndroidSettingItem("display", "Екран", "android.settings.DISPLAY_SETTINGS"),
        AndroidSettingItem("sound", "Звук", "android.settings.SOUND_SETTINGS"),
        AndroidSettingItem("apps", "Застосунки", "android.settings.APPLICATION_SETTINGS"),
        AndroidSettingItem("storage", "Сховище", "android.settings.INTERNAL_STORAGE_SETTINGS"),
        AndroidSettingItem("cast", "Трансляція", "android.settings.CAST_SETTINGS"),
        AndroidSettingItem("date", "Дата і мова", "android.settings.DATE_SETTINGS"),
        AndroidSettingItem("security", "Безпека", "android.settings.SECURITY_SETTINGS"),
        AndroidSettingItem("reset", "Скидання", "android.settings.PRIVACY_SETTINGS"),
    )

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
