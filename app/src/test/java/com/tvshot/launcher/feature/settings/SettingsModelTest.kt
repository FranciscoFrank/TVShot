package com.tvshot.launcher.feature.settings

import com.tvshot.launcher.core.design.label
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.AnimationMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsModelTest {

    @Test
    fun sections_followMockupOrder() {
        assertEquals(
            listOf(
                "Вигляд і анімації", "Головний екран", "Годинник і заставка", "Острівець",
                "Медіа і плеєр", "Батьківський контроль", "Резервна копія", "FTP-сервер",
                "Стокові застосунки",
            ),
            SettingsSections.launcher.map { it.title },
        )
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
        val extra = SettingsSection("extra", "FTP", "Доступ до файлів")
        val all = SettingsSections.launcher + extra
        assertEquals("extra", SettingsSections.find("extra", all).id)
        assertEquals(all.size - 1, SettingsSections.indexOf("extra", all))
    }

    @Test
    fun androidItems_matchMockupAndHaveSettingsActions() {
        assertEquals(8, AndroidSettingsLinks.items.size)
        assertTrue(AndroidSettingsLinks.items.all { it.subtitle.isNotBlank() })
        assertTrue(AndroidSettingsLinks.items.all { com.tvshot.launcher.core.nav.Screen.forAndroidItem(it.id) != null })
        assertEquals("Мережа", AndroidSettingsLinks.items.first().title)
        assertEquals("Про пристрій", AndroidSettingsLinks.items.last().title)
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
    fun labels_areUkrainian() {
        assertEquals(listOf("Олива", "Мох", "Хакі"), Accent.entries.map { it.label() })
        assertEquals(listOf("Повні", "Легкі", "Вимкнені"), AnimationMode.entries.map { it.label() })
        assertEquals("Легкі — тільки фокус і переходи", AnimationMode.Light.hint())
    }

    @Test
    fun segmentedOrdinals_matchOptionLists() {
        assertEquals(listOf("Світла", "Темна", "Авто"), ThemeChoice.entries.map { it.label })
        assertEquals(listOf("Компактні", "Звичайні"), TileSize.entries.map { it.label })
    }
}
