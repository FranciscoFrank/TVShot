package com.tvshot.launcher.feature.settings

import com.tvshot.launcher.R
import com.tvshot.launcher.core.design.labelRes
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.AnimationMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText

class SettingsModelTest {

    @Test
    fun sections_followMockupOrder() {
        assertEquals(
            listOf(
                SettingsSections.APPEARANCE, SettingsSections.HOME, SettingsSections.CLOCK, SettingsSections.ISLAND,
                SettingsSections.MEDIA, SettingsSections.PARENTAL, SettingsSections.BACKUP, SettingsSections.FTP,
                SettingsSections.STOCK,
            ),
            SettingsSections.launcher.map { it.id },
        )
    }

    @Test
    fun sections_takeTextFromResources() {
        assertEquals(UiText.Res(R.string.settings_section_media_title), SettingsSections.find(SettingsSections.MEDIA).title)
        assertTrue(SettingsSections.launcher.all { it.title is UiText.Res && it.subtitle is UiText.Res })
    }

    @Test
    fun sections_haveUniqueIds() {
        val ids = SettingsSections.launcher.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun find_unknownIdFallsBackToFirst() {
        assertEquals(SettingsSections.APPEARANCE, SettingsSections.find("nope").id)
        assertEquals(0, SettingsSections.indexOf("nope"))
        assertEquals(2, SettingsSections.indexOf(SettingsSections.CLOCK))
    }

    @Test
    fun addingSection_isOneEntry() {
        val extra = SettingsSection("extra", UiText.Raw("FTP"), UiText.Raw("Files access"))
        val all = SettingsSections.launcher + extra
        assertEquals("extra", SettingsSections.find("extra", all).id)
        assertEquals(all.size - 1, SettingsSections.indexOf("extra", all))
    }

    @Test
    fun androidItems_matchMockupAndHaveSettingsActions() {
        assertEquals(8, AndroidSettingsLinks.items.size)
        assertTrue(AndroidSettingsLinks.items.all { it.subtitleRes != 0 })
        assertTrue(AndroidSettingsLinks.items.all { com.tvshot.launcher.core.nav.Screen.forAndroidItem(it.id) != null })
        assertEquals(R.string.settings_android_network_title, AndroidSettingsLinks.items.first().titleRes)
        assertEquals(R.string.settings_android_about_title, AndroidSettingsLinks.items.last().titleRes)
        assertTrue(AndroidSettingsLinks.items.all { it.action.startsWith("android.settings.") })
        val actions = AndroidSettingsLinks.items.map { it.action }
        assertEquals(actions.size, actions.toSet().size)
    }

    @Test
    fun resolve_usesActionWhenHandled() {
        val action = AndroidSettingsLinks.items.first().action
        assertEquals(action, AndroidSettingsLinks.resolve(action) { true })
    }

    @Test
    fun resolve_fallsBackToAllSettings() {
        assertEquals("android.settings.SETTINGS", AndroidSettingsLinks.resolve("android.settings.CAST_SETTINGS") { false })
        assertEquals(AndroidSettingsLinks.FALLBACK_ACTION, AndroidSettingsLinks.ALL_ACTION)
    }

    @Test
    fun labels_followTheEnums() {
        assertEquals(listOf("Олива", "Мох", "Хакі"), Accent.entries.map { UkText.uk(UiText.res(it.labelRes())) })
        assertEquals(listOf("Повні", "Легкі", "Вимкнені"), AnimationMode.entries.map { UkText.uk(UiText.res(it.labelRes())) })
        assertEquals(UiText.res(R.string.settings_animation_hint_light), AnimationMode.Light.hint())
    }

    @Test
    fun segmentedOrdinals_matchOptionLists() {
        assertEquals(
            listOf(R.string.settings_theme_light, R.string.settings_theme_dark, R.string.settings_theme_auto),
            ThemeChoice.entries.map { it.label },
        )
        assertEquals(listOf(R.string.settings_tiles_compact, R.string.settings_tiles_regular), TileSize.entries.map { it.label })
    }
}
