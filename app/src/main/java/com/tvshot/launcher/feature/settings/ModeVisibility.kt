package com.tvshot.launcher.feature.settings

import androidx.compose.runtime.compositionLocalOf
import com.tvshot.launcher.core.data.settings.UiMode

/**
 * Що показує кожен режим (LN-3.2). «Простий» ховає технічні речі: рядок стану, розділи
 * «Головний екран» (редагування й приховані застосунки), «Резервна копія» й «FTP-сервер»,
 * картку «Про пристрій» і мережевий ADB. Чиста логіка без UI.
 */
object ModeVisibility {
    private val advancedOnlySections = setOf(
        SettingsSections.HOME,
        SettingsSections.BACKUP,
        SettingsSections.FTP,
        SettingsSections.STOCK,
    )

    /** Рядок стану: лише в «Розширеному» і якщо користувач не вимкнув його в «Вигляді». */
    fun showStatusBar(mode: UiMode, enabled: Boolean = true): Boolean = mode == UiMode.Advanced && enabled

    fun showTechnicalCards(mode: UiMode): Boolean = mode == UiMode.Advanced

    fun isSectionVisible(id: String, mode: UiMode): Boolean =
        mode == UiMode.Advanced || id !in advancedOnlySections

    fun sections(mode: UiMode, all: List<SettingsSection> = SettingsSections.launcher): List<SettingsSection> =
        all.filter { isSectionVisible(it.id, mode) }
}

/** Режим, у якому показано налаштування; без провайдера — повний («Розширений»), як у превʼю. */
val LocalUiMode = compositionLocalOf { UiMode.Advanced }
