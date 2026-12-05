package com.tvshot.launcher.core.data.lock

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnlockGraceTest {
    private var clock = 1_000L
    private val grace = UnlockGrace(durationMs = 5 * 60_000L, now = { clock })

    @Test
    fun inactiveUntilGranted() {
        assertFalse(grace.isActive())
    }

    @Test
    fun activeUntilDurationElapses() {
        grace.grant()
        clock += 5 * 60_000L - 1
        assertTrue(grace.isActive())
        clock += 1
        assertFalse(grace.isActive())
    }

    @Test
    fun grantAgainExtends() {
        grace.grant()
        clock += 4 * 60_000L
        grace.grant()
        clock += 4 * 60_000L
        assertTrue(grace.isActive())
    }

    @Test
    fun revokeEndsImmediately() {
        grace.grant()
        grace.revoke()
        assertFalse(grace.isActive())
    }

    @Test
    fun configLocksOnlyWhenEnabled() {
        val locked = setOf("a.b")
        assertFalse(ParentalConfig(enabled = false, locked = locked).isLocked("a.b"))
        assertTrue(ParentalConfig(enabled = true, locked = locked).isLocked("a.b"))
        assertFalse(ParentalConfig(enabled = true, locked = locked).isLocked("c.d"))
    }
}
