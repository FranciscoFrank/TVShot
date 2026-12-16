package com.tvshot.launcher.feature.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.tvshot.launcher.core.i18n.UiText

class EjectHelpTest {
    private fun src(id: String, removable: Boolean, usb: Boolean = true) =
        MediaSource(id, "X", usb, UiText.Raw(id), "", removable = removable)

    @Test fun actionDependsOnKind() {
        assertEquals("android.settings.INTERNAL_STORAGE_SETTINGS", EjectHelp.settingsAction(usb = true))
        assertEquals("android.settings.MEMORY_CARD_SETTINGS", EjectHelp.settingsAction(usb = false))
    }

    @Test fun targetPrefersSelectedRemovable() {
        val list = listOf(src("a", true), src("b", true), src("int", false))
        assertEquals("b", EjectHelp.target(list, "b")?.id)
    }

    @Test fun targetFallsBackToFirstRemovable() {
        val list = listOf(src("a", true), src("int", false))
        assertEquals("a", EjectHelp.target(list, "int")?.id)
    }

    @Test fun noRemovableMeansNoTarget() = assertNull(EjectHelp.target(listOf(src("int", false)), "int"))

    @Test fun bodyMentionsSourceAndLimitation() {
        val body = EjectHelp.body("USB-накопичувач")
        assertTrue(body.contains("USB-накопичувач"))
        assertTrue(body.contains("не може"))
    }
}
