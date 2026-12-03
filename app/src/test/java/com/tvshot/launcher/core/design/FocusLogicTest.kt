package com.tvshot.launcher.core.design

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusLogicTest {
    @Test
    fun okKeys() {
        assertTrue(isOkKeyCode(KeyEvent.KEYCODE_DPAD_CENTER))
        assertTrue(isOkKeyCode(KeyEvent.KEYCODE_ENTER))
        assertTrue(isOkKeyCode(KeyEvent.KEYCODE_NUMPAD_ENTER))
        assertFalse(isOkKeyCode(KeyEvent.KEYCODE_DPAD_LEFT))
        assertFalse(isOkKeyCode(KeyEvent.KEYCODE_BACK))
    }

    @Test
    fun shortPressClicksOnUp() {
        val t = OkKeyTracker()
        assertEquals(OkAction.None, t.onDown(0, hasLongClick = true))
        assertEquals(OkAction.Click, t.onUp())
        assertEquals(OkAction.None, t.onUp())
    }

    @Test
    fun longPressFiresOnceAndSuppressesClick() {
        val t = OkKeyTracker()
        t.onDown(0, true)
        assertEquals(OkAction.LongClick, t.onDown(1, true))
        assertEquals(OkAction.None, t.onDown(2, true))
        assertEquals(OkAction.None, t.onUp())
    }

    @Test
    fun holdWithoutLongHandlerStillClicksOnRelease() {
        val t = OkKeyTracker()
        t.onDown(0, false)
        assertEquals(OkAction.None, t.onDown(1, false))
        assertEquals(OkAction.Click, t.onUp())
    }

    @Test
    fun repeatWithoutInitialDownIsIgnoredAndResetClears() {
        val t = OkKeyTracker()
        assertEquals(OkAction.None, t.onDown(1, true))
        assertEquals(OkAction.None, t.onUp())
        t.onDown(0, true)
        t.reset()
        assertEquals(OkAction.None, t.onUp())
    }

    @Test
    fun animationSpecPerMode() {
        assertNull(FocusPolicy.animationSpec(AnimationMode.Off))
        assertNotNull(FocusPolicy.animationSpec(AnimationMode.Light))
        assertNotNull(FocusPolicy.animationSpec(AnimationMode.Full))
    }

    @Test
    fun scalePerMode() {
        assertEquals(1f, FocusPolicy.scale(AnimationMode.Off, 1.06f, 1f), 0f)
        assertEquals(1.06f, FocusPolicy.scale(AnimationMode.Light, 1.06f, 1f), 1e-6f)
        assertEquals(1.03f, FocusPolicy.scale(AnimationMode.Full, 1.06f, 0.5f), 1e-6f)
    }

    @Test
    fun shadowPerMode() {
        assertEquals(0f, FocusPolicy.shadowElevation(AnimationMode.Off, 1f, true, 20f), 0f)
        assertEquals(20f, FocusPolicy.shadowElevation(AnimationMode.Light, 0.1f, true, 20f), 0f)
        assertEquals(0f, FocusPolicy.shadowElevation(AnimationMode.Light, 0.9f, false, 20f), 0f)
        assertEquals(10f, FocusPolicy.shadowElevation(AnimationMode.Full, 0.5f, true, 20f), 1e-6f)
    }
}
