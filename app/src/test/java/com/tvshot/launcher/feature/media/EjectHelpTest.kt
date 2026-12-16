package com.tvshot.launcher.feature.media

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull

import org.junit.Test

class EjectHelpTest {
    private fun src(id: String, removable: Boolean, usb: Boolean = true) =
        MediaSource(id, UiText.Raw("X"), usb, UiText.Raw(id), UiText.Empty, removable = removable)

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

    @Test fun bodyNamesTheSource() {
        val name = UiText.Raw("USB-накопичувач")
        assertEquals(UiText.res(R.string.media_eject_body, name), EjectHelp.body(name))
    }
}
