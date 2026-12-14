package com.tvshot.launcher.core.system

import org.junit.Test
import org.junit.Assert.assertEquals

class SystemCapabilitiesTest {
    @Test
    fun changeMode_directOnlyWhenGranted() {
        assertEquals(ChangeMode.Direct, SystemCapabilities.changeModeFor(true))
        assertEquals(ChangeMode.ViaAndroidSettings, SystemCapabilities.changeModeFor(false))
    }
}
