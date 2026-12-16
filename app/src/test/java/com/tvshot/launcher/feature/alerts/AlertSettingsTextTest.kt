package com.tvshot.launcher.feature.alerts

import com.tvshot.launcher.core.data.alerts.AlertDistrict
import com.tvshot.launcher.core.data.alerts.AlertSelection
import com.tvshot.launcher.core.data.alerts.AlertState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText

class AlertSettingsTextTest {
    private val volyn = AlertState(
        "8",
        "Волинська область",
        listOf(AlertDistrict("40", "Ковельський район", emptyList()), AlertDistrict("39", "Луцький район", emptyList())),
    )
    private val kyiv = AlertState("31", "м. Київ", emptyList())
    private val states = listOf(volyn, kyiv)

    @Test fun selectionLabel() {
        assertNull(AlertSettingsText.selectionLabel(states, null))
        assertEquals("Волинська область · Ковельський район", UkText.of(AlertSettingsText.selectionLabel(states, AlertSelection("8", "40"))))
        assertEquals("Волинська область · уся область", UkText.of(AlertSettingsText.selectionLabel(states, AlertSelection("8"))))
        assertEquals("м. Київ", UkText.of(AlertSettingsText.selectionLabel(states, AlertSelection("31"))))
        assertNull(AlertSettingsText.selectionLabel(states, AlertSelection("777")))
    }

    @Test fun stateSubtitleOnlyForSavedStateWithDistricts() {
        assertEquals("Луцький район", UkText.of(AlertSettingsText.stateSubtitle(volyn, AlertSelection("8", "39"))))
        assertEquals("уся область", UkText.of(AlertSettingsText.stateSubtitle(volyn, AlertSelection("8"))))
        assertNull(AlertSettingsText.stateSubtitle(volyn, AlertSelection("31")))
        assertNull(AlertSettingsText.stateSubtitle(kyiv, AlertSelection("31")))
    }
}
