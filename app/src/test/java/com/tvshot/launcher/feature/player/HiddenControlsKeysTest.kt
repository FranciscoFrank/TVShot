package com.tvshot.launcher.feature.player

import android.view.KeyEvent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenControlsKeysTest {
    @Test
    fun backAndVolumePassThrough() {
        assertTrue(passesHiddenControls(KeyEvent.KEYCODE_BACK))
        assertTrue(passesHiddenControls(KeyEvent.KEYCODE_ESCAPE))
        assertTrue(passesHiddenControls(KeyEvent.KEYCODE_VOLUME_UP))
    }

    @Test
    fun navigationKeysShowControls() {
        assertFalse(passesHiddenControls(KeyEvent.KEYCODE_DPAD_CENTER))
        assertFalse(passesHiddenControls(KeyEvent.KEYCODE_DPAD_LEFT))
        assertFalse(passesHiddenControls(KeyEvent.KEYCODE_MENU))
    }
}
