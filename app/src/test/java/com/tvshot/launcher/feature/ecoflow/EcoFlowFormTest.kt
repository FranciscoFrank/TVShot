package com.tvshot.launcher.feature.ecoflow

import com.tvshot.launcher.core.data.ecoflow.LinkState
import com.tvshot.launcher.core.data.ecoflow.StationProblem
import com.tvshot.launcher.core.data.ecoflow.StationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText

class EcoFlowFormTest {
    @Test
    fun validNeedsEmailPasswordAndSerial() {
        assertTrue(EcoFlowForm.valid("me@mail.com", "x", "P351ZAB4HG123456"))
        assertFalse(EcoFlowForm.valid("me@mail", "x", "P351ZAB4HG123456"))
        assertFalse(EcoFlowForm.valid("me@mail.com", "", "P351ZAB4HG123456"))
        assertFalse(EcoFlowForm.valid("me@mail.com", "x", "P351"))
    }

    @Test
    fun statusPrefersAuthProblemThenLink() {
        assertEquals("EcoFlow більше не приймає пароль: увійдіть знову", UkText.of(statusText(StationState(problem = StationProblem.Auth))))
        assertEquals("Станція не відповідає (вимкнена чи без Wi-Fi)", UkText.of(statusText(StationState(link = LinkState(down = true)))))
        assertEquals("Під'єднано, чекаю даних від станції…", UkText.of(statusText(StationState())))
    }
}
