package com.tvshot.launcher.feature.input

import android.view.InputDevice
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InputModeTest {
    private val mouse = InputSources.MOUSE
    private val keyboard = InputSources.KEYBOARD
    private val dpad = InputSources.DPAD

    @Test
    fun sourceConstantsMatchAndroid() {
        assertEquals(InputDevice.SOURCE_MOUSE, InputSources.MOUSE)
        assertEquals(InputDevice.SOURCE_KEYBOARD, InputSources.KEYBOARD)
        assertEquals(InputDevice.SOURCE_DPAD, InputSources.DPAD)
    }

    @Test
    fun mouseEventSwitchesToMouse() {
        assertEquals(InputMode.Mouse, reduceInputMode(InputMode.Remote, mouse, false))
        assertEquals(InputMode.Mouse, reduceInputMode(InputMode.Keyboard, mouse, true))
    }

    @Test
    fun alphabeticKeyboardSwitchesToKeyboard() {
        assertEquals(InputMode.Keyboard, reduceInputMode(InputMode.Remote, keyboard, true))
        assertEquals(InputMode.Keyboard, reduceInputMode(InputMode.Mouse, keyboard, true))
    }

    @Test
    fun nonAlphabeticKeyboardIsTheRemote() {
        assertEquals(InputMode.Remote, reduceInputMode(InputMode.Mouse, keyboard, false))
        assertEquals(InputMode.Remote, reduceInputMode(InputMode.Keyboard, keyboard, false))
    }

    @Test
    fun dpadReturnsToRemoteEvenIfDeviceAlsoReportsKeyboard() {
        assertEquals(InputMode.Remote, reduceInputMode(InputMode.Mouse, dpad, false))
        assertEquals(InputMode.Remote, reduceInputMode(InputMode.Keyboard, dpad or keyboard, true))
    }

    @Test
    fun unknownSourceKeepsMode() {
        assertEquals(InputMode.Mouse, reduceInputMode(InputMode.Mouse, 0, false))
        assertEquals(InputMode.Keyboard, reduceInputMode(InputMode.Keyboard, InputDevice.SOURCE_TOUCHSCREEN, false))
    }

    @Test
    fun noticeOnlyWhenEnteringMouse() {
        assertTrue(shouldAnnounceMouse(InputMode.Remote, InputMode.Mouse))
        assertTrue(shouldAnnounceMouse(InputMode.Keyboard, InputMode.Mouse))
        assertFalse(shouldAnnounceMouse(InputMode.Mouse, InputMode.Mouse))
        assertFalse(shouldAnnounceMouse(InputMode.Mouse, InputMode.Remote))
    }

    @Test
    fun cursorOnlyInMouseMode() {
        assertTrue(InputMode.Mouse.showsCursor)
        assertFalse(InputMode.Remote.showsCursor)
        assertFalse(InputMode.Keyboard.showsCursor)
    }

    @Test
    fun hintsPerMode() {
        assertEquals(
            listOf(UiText.res(R.string.input_key_mouse_left), UiText.res(R.string.input_key_mouse_right), UiText.Raw("⇕"), UiText.Raw("Esc")),
            hintsFor(InputMode.Mouse).map { it.key },
        )
        assertEquals(
            listOf(UiText.Raw("← ↑ → ↓"), UiText.Raw("Enter"), UiText.Raw("Esc")),
            hintsFor(InputMode.Keyboard).map { it.key },
        )
        assertTrue(hintsFor(InputMode.Remote).isEmpty())
    }
}
