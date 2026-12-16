package com.tvshot.launcher.feature.settings

import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import com.tvshot.launcher.core.nav.SettingsPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandSettingsTest {
    @Test
    fun subtitlesShowStateOrOff() {
        assertEquals(UiText.Raw("Луцький р-н"), IslandSubtitles.alerts("Луцький р-н"))
        assertEquals(UiText.res(R.string.settings_island_alerts_off), IslandSubtitles.alerts(null))
        assertEquals(UiText.res(R.string.settings_island_ecoflow_serial, "R331"), IslandSubtitles.ecoflow("R331"))
        assertEquals(UiText.res(R.string.settings_island_ecoflow_none), IslandSubtitles.ecoflow(null))
    }

    @Test
    fun islandSectionFollowsClockAndIsVisibleInSimpleMode() {
        val ids = SettingsSections.launcher.map { it.id }
        assertEquals(ids.indexOf(SettingsSections.CLOCK) + 1, ids.indexOf(SettingsSections.ISLAND))
        assertTrue(ModeVisibility.isSectionVisible(SettingsSections.ISLAND, UiMode.Simple))
        assertEquals(SettingsSections.ISLAND, SettingsSections.idOf(SettingsPage.Island))
    }
}
