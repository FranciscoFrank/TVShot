package com.tvshot.launcher.feature.input

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class KeyModeLogicTest {
    private val both = InputSources.KEYBOARD or InputSources.DPAD

    private fun classify(code: Int, char: Int = 0, ctrl: Boolean = false) = classifyKey(code, char, ctrl, false, false)

    @Test
    fun classifiesKeys() {
        assertEquals(KeyClass.Ok, classify(KeyEvent.KEYCODE_DPAD_CENTER))
        assertEquals(KeyClass.Esc, classify(KeyEvent.KEYCODE_ESCAPE))
        assertEquals(KeyClass.Enter, classify(KeyEvent.KEYCODE_ENTER))
        assertEquals(KeyClass.Enter, classify(KeyEvent.KEYCODE_NUMPAD_ENTER))
        assertEquals(KeyClass.Typing, classify(KeyEvent.KEYCODE_A, 'a'.code))
        assertEquals(KeyClass.Typing, classify(KeyEvent.KEYCODE_SPACE, ' '.code))
        assertEquals(KeyClass.Other, classify(KeyEvent.KEYCODE_A, 'a'.code, ctrl = true))
        assertEquals(KeyClass.Other, classify(KeyEvent.KEYCODE_1, '1'.code))
        assertEquals(KeyClass.Other, classify(KeyEvent.KEYCODE_DPAD_LEFT))
        assertEquals(KeyClass.Other, classify(KeyEvent.KEYCODE_BACK))
    }

    private fun reduce(current: InputMode, key: KeyClass, last: InputMode = InputMode.Remote, alphabetic: Boolean = true) =
        reduceKeyMode(current, last, both, alphabetic, key)

    @Test
    fun typingEscAndEnterSwitchToKeyboard() {
        for (k in listOf(KeyClass.Typing, KeyClass.Esc, KeyClass.Enter)) {
            assertEquals(InputMode.Keyboard, reduce(InputMode.Remote, k))
            assertEquals(InputMode.Keyboard, reduce(InputMode.Mouse, k))
        }
    }

    @Test
    fun remoteOkSwitchesBackToRemote() {
        assertEquals(InputMode.Remote, reduce(InputMode.Keyboard, KeyClass.Ok))
        assertEquals(InputMode.Remote, reduce(InputMode.Mouse, KeyClass.Ok))
    }

    @Test
    fun arrowsKeepTheModeSoKeyboardArrowsKeepKeyboardHints() {
        assertEquals(InputMode.Keyboard, reduce(InputMode.Keyboard, KeyClass.Other))
        assertEquals(InputMode.Remote, reduce(InputMode.Remote, KeyClass.Other))
    }

    @Test
    fun arrowsLeaveMouseModeForThePreviousKeyMode() {
        assertEquals(InputMode.Remote, reduce(InputMode.Mouse, KeyClass.Other, last = InputMode.Remote))
        assertEquals(InputMode.Keyboard, reduce(InputMode.Mouse, KeyClass.Other, last = InputMode.Keyboard))
    }

    @Test
    fun nonAlphabeticDeviceIsAlwaysTheRemote() {
        assertEquals(InputMode.Remote, reduce(InputMode.Keyboard, KeyClass.Typing, alphabetic = false))
    }

    @Test
    fun mouseSourcedKeysAndUnknownSourcesKeepTheMode() {
        val rmbBack = InputSources.MOUSE or InputSources.KEYBOARD
        assertEquals(InputMode.Mouse, reduceKeyMode(InputMode.Mouse, InputMode.Remote, rmbBack, true, KeyClass.Other))
        assertEquals(InputMode.Keyboard, reduceKeyMode(InputMode.Keyboard, InputMode.Remote, 0, true, KeyClass.Ok))
    }

    @Test
    fun trackerFollowsRemoteAndKeyboardOnTheSameDevice() {
        val t = InputModeTracker()
        fun key(code: Int, ch: Int = 0) = t.onKey(code, both, true, ch, false, false, false)
        key(KeyEvent.KEYCODE_DPAD_LEFT)
        assertEquals(InputMode.Remote, t.mode.value)
        key(KeyEvent.KEYCODE_A, 'a'.code)
        assertEquals(InputMode.Keyboard, t.mode.value)
        key(KeyEvent.KEYCODE_DPAD_DOWN)
        assertEquals(InputMode.Keyboard, t.mode.value)
        key(KeyEvent.KEYCODE_DPAD_CENTER)
        assertEquals(InputMode.Remote, t.mode.value)
        t.onEvent(InputSources.MOUSE, false)
        key(KeyEvent.KEYCODE_DPAD_UP)
        assertEquals(InputMode.Remote, t.mode.value)
        key(KeyEvent.KEYCODE_ESCAPE)
        t.onEvent(InputSources.MOUSE, false)
        key(KeyEvent.KEYCODE_DPAD_UP)
        assertEquals(InputMode.Keyboard, t.mode.value)
    }
}
