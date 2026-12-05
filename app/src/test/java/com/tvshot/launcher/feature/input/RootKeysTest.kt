package com.tvshot.launcher.feature.input

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RootKeysTest {
    /** Пульт приставки (aml_keypad): KEYBOARD | DPAD, і система вважає його алфавітною клавіатурою. */
    private val remoteSource = InputSources.KEYBOARD or InputSources.DPAD

    @Test
    fun escapeIsBackAndMouseBackIsSwallowed() {
        assertEquals(RootKeyAction.Back, RootKeys.action(KeyEvent.KEYCODE_ESCAPE, InputSources.KEYBOARD))
        assertEquals(RootKeyAction.Swallow, RootKeys.action(KeyEvent.KEYCODE_BACK, InputSources.MOUSE))
        assertEquals(RootKeyAction.Pass, RootKeys.action(KeyEvent.KEYCODE_BACK, remoteSource))
        assertEquals(RootKeyAction.Pass, RootKeys.action(KeyEvent.KEYCODE_DPAD_CENTER, remoteSource))
    }

    @Test
    fun typingKeysNeedPrintableCharWithoutModifiers() {
        assertTrue(RootKeys.isTypingKey('a'.code, ctrl = false, alt = false, meta = false))
        assertFalse(RootKeys.isTypingKey('a'.code, ctrl = true, alt = false, meta = false))
        assertFalse(RootKeys.isTypingKey(0, ctrl = false, alt = false, meta = false))
    }

    @Test
    fun remoteKeysStayInRemoteModeEvenThoughDeviceIsAlphabetic() {
        assertEquals(InputMode.Remote, reduceInputMode(InputMode.Keyboard, remoteSource, isAlphabeticKeyboard = true))
    }

    @Test
    fun trackerReturnsToRemoteWhenMouseIsUnplugged() {
        val t = InputModeTracker()
        t.onEvent(InputSources.MOUSE, false)
        assertEquals(InputMode.Mouse, t.mode.value)
        assertEquals(1, t.mouseNotice.value)
        t.onDevicesChanged(listOf(InputDeviceSnapshot(remoteSource, true)))
        assertEquals(InputMode.Remote, t.mode.value)
        t.onEvent(InputSources.MOUSE, false)
        assertEquals(2, t.mouseNotice.value)
    }
}
