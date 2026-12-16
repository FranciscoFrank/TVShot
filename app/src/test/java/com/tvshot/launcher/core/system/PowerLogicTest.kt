package com.tvshot.launcher.core.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText

class PowerLogicTest {
    @Test fun entryOnlyInAdvanced() {
        assertTrue(PowerLogic.entryVisible(true))
        assertFalse(PowerLogic.entryVisible(false))
    }

    @Test fun eachActionNeedsItsOwnPermission() {
        assertNull(PowerLogic.availability(PowerAction.Sleep, hasDevicePower = true, hasReboot = false))
        assertEquals(PowerBlock.NoPermission, PowerLogic.availability(PowerAction.Restart, true, false))
        assertNull(PowerLogic.availability(PowerAction.Restart, false, true))
        assertEquals(PowerBlock.NoPermission, PowerLogic.availability(PowerAction.Sleep, false, true))
    }

    @Test fun notesAreNotEmpty() {
        PowerBlock.values().forEach { assertTrue(UkText.uk(PowerLogic.note(it)).isNotBlank()) }
    }
}
