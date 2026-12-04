package com.tvshot.launcher.core.data.lock

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PinLogicTest {
    @Test
    fun hashVerifiesCorrectPinOnly() {
        val r = PinHasher.hash("1234", iterations = 1000)
        assertTrue(PinHasher.verify("1234", r))
        assertFalse(PinHasher.verify("1235", r))
        assertEquals(PinHasher.SALT_BYTES, r.salt.size)
    }

    @Test
    fun saltMakesHashesDiffer() {
        val a = PinHasher.hash("1234", 1000)
        val b = PinHasher.hash("1234", 1000)
        assertFalse(a.salt.contentEquals(b.salt))
        assertFalse(a.hash.contentEquals(b.hash))
    }

    @Test
    fun deriveIsDeterministicAndIterationDependent() {
        val salt = ByteArray(16) { it.toByte() }
        assertArrayEquals(PinHasher.derive("0000", salt, 500), PinHasher.derive("0000", salt, 500))
        assertFalse(PinHasher.derive("0000", salt, 500).contentEquals(PinHasher.derive("0000", salt, 501)))
    }

    @Test
    fun constantTimeEquals() {
        assertTrue(PinHasher.constantTimeEquals(byteArrayOf(1, 2), byteArrayOf(1, 2)))
        assertFalse(PinHasher.constantTimeEquals(byteArrayOf(1, 2), byteArrayOf(1, 3)))
        assertFalse(PinHasher.constantTimeEquals(byteArrayOf(1, 2), byteArrayOf(1)))
    }

    @Test
    fun throttleLocksAfterMaxFailuresAndExpires() {
        var t = 1_000L
        val th = PinThrottle(maxAttempts = 3, lockMs = 30_000, now = { t })
        var s = ThrottleState()
        repeat(2) { s = th.onFailure(s); assertFalse(th.isLocked(s)) }
        s = th.onFailure(s)
        assertTrue(th.isLocked(s))
        assertEquals(30_000L, th.remainingMs(s))
        t += 29_999
        assertTrue(th.isLocked(s))
        t += 1
        assertFalse(th.isLocked(s))
        assertEquals(0, s.failures)
    }

    @Test
    fun throttleSuccessResets() {
        val th = PinThrottle(now = { 0L })
        val s = th.onFailure(th.onFailure(ThrottleState()))
        assertEquals(2, s.failures)
        assertEquals(ThrottleState(), th.onSuccess())
        assertNotEquals(s, th.onSuccess())
    }

    @Test
    fun timeoutReturnsToSimpleOnceAfterInactivity() {
        var t = 0L
        val m = AdvancedModeTimeout(timeoutMs = 1000, now = { t })
        assertFalse(m.shouldReturnToSimple())
        assertNull(m.remainingMs())
        m.onAdvancedEntered()
        t = 999
        assertFalse(m.shouldReturnToSimple())
        t = 1000
        assertTrue(m.shouldReturnToSimple())
        assertFalse(m.shouldReturnToSimple())
        assertFalse(m.isActive)
    }

    @Test
    fun inputExtendsTimeoutAndIgnoredInSimple() {
        var t = 0L
        val m = AdvancedModeTimeout(timeoutMs = 1000, now = { t })
        m.onInput()
        assertFalse(m.isActive)
        m.onAdvancedEntered()
        t = 900; m.onInput()
        t = 1800
        assertFalse(m.shouldReturnToSimple())
        assertEquals(100L, m.remainingMs())
        m.onSimpleEntered()
        t = 99_999
        assertFalse(m.shouldReturnToSimple())
    }
}
