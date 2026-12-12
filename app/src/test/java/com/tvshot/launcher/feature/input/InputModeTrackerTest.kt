package com.tvshot.launcher.feature.input

import org.junit.Assert.assertEquals
import org.junit.Test

class InputModeTrackerTest {
    private val mouseDevice = InputDeviceSnapshot(InputSources.MOUSE, false)
    private val keyboardDevice = InputDeviceSnapshot(InputSources.KEYBOARD, true)
    private val remoteDevice = InputDeviceSnapshot(InputSources.KEYBOARD or InputSources.DPAD, false)

    @Test
    fun startsInRemoteMode() {
        assertEquals(InputMode.Remote, InputModeTracker().mode.value)
    }

    @Test
    fun mouseEventSwitchesModeAndAnnouncesOnce() {
        val t = InputModeTracker()
        t.onEvent(InputSources.MOUSE, false)
        t.onEvent(InputSources.MOUSE, false)
        assertEquals(InputMode.Mouse, t.mode.value)
        assertEquals(1, t.mouseNotice.value)
    }

    @Test
    fun addedMouseAnnouncesWithoutMovement() {
        val t = InputModeTracker()
        t.onMouseAdded()
        t.onMouseAdded()
        assertEquals(1, t.mouseNotice.value)
        assertEquals(InputMode.Remote, t.mode.value)
    }

    @Test
    fun noticeShownAgainAfterMouseUnplugged() {
        val t = InputModeTracker()
        t.onEvent(InputSources.MOUSE, false)
        t.onDevicesChanged(listOf(remoteDevice))
        t.onEvent(InputSources.MOUSE, false)
        assertEquals(2, t.mouseNotice.value)
    }

    @Test
    fun unpluggingMouseReturnsToRemote() {
        assertEquals(InputMode.Remote, modeAfterDevices(InputMode.Mouse, listOf(keyboardDevice)))
        assertEquals(InputMode.Mouse, modeAfterDevices(InputMode.Mouse, listOf(mouseDevice)))
    }

    @Test
    fun unpluggingLastKeyboardReturnsToRemote() {
        assertEquals(InputMode.Remote, modeAfterDevices(InputMode.Keyboard, listOf(remoteDevice)))
        assertEquals(InputMode.Keyboard, modeAfterDevices(InputMode.Keyboard, listOf(keyboardDevice)))
        assertEquals(InputMode.Remote, modeAfterDevices(InputMode.Remote, emptyList()))
    }
}
