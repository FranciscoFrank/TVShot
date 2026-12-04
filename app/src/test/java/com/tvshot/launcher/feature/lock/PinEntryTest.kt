package com.tvshot.launcher.feature.lock

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PinEntryTest {

    private fun run(
        start: PinEntryState = PinEntryState(),
        autoSubmit: Boolean = false,
        vararg events: PinEvent,
    ): PinTransition {
        var t = PinTransition(start)
        for (e in events) t = PinEntryLogic.reduce(t.state, e, autoSubmit)
        return t
    }

    private fun digits(vararg d: Int): Array<PinEvent> = Array(d.size) { PinEvent.Digit(d[it]) }

    @Test
    fun digits_accumulateUpToLength() {
        val t = run(events = digits(1, 2, 3, 4, 5, 6))
        assertEquals("1234", t.state.digits)
        assertTrue(t.state.isFull)
        assertNull(t.submit)
    }

    @Test
    fun invalidDigit_isIgnored() {
        val t = run(events = arrayOf(PinEvent.Digit(10), PinEvent.Digit(-1)))
        assertEquals("", t.state.digits)
    }

    @Test
    fun backspace_removesLastAndIsSafeWhenEmpty() {
        assertEquals("12", run(events = digits(1, 2, 3) + PinEvent.Backspace).state.digits)
        assertEquals("", run(events = arrayOf(PinEvent.Backspace)).state.digits)
    }

    @Test
    fun clear_dropsAllDigits() {
        assertEquals("", run(events = digits(1, 2) + PinEvent.Clear).state.digits)
    }

    @Test
    fun confirm_requiresFullPin() {
        val partial = run(events = digits(1, 2, 3) + PinEvent.Confirm)
        assertNull(partial.submit)
        assertEquals(PinPhase.Entering, partial.state.phase)

        val full = run(events = digits(1, 2, 3, 4) + PinEvent.Confirm)
        assertEquals("1234", full.submit)
        assertEquals(PinPhase.Checking, full.state.phase)
    }

    @Test
    fun autoSubmit_firesOnLastDigit() {
        val t = run(autoSubmit = true, events = digits(4, 3, 2, 1))
        assertEquals("4321", t.submit)
        assertEquals(PinPhase.Checking, t.state.phase)
    }

    @Test
    fun autoSubmit_off_doesNotFire() {
        assertNull(run(events = digits(4, 3, 2, 1)).submit)
    }

    @Test
    fun input_isIgnoredWhileChecking() {
        val t = run(events = digits(1, 2, 3, 4) + PinEvent.Confirm + PinEvent.Digit(5) + PinEvent.Backspace + PinEvent.Clear)
        assertEquals("1234", t.state.digits)
        assertEquals(PinPhase.Checking, t.state.phase)
        assertNull(t.submit)
    }

    @Test
    fun verifiedOk_acceptsPin() {
        val t = run(events = digits(1, 2, 3, 4) + PinEvent.Confirm + PinEvent.Verified(true))
        assertEquals(PinPhase.Accepted, t.state.phase)
        assertFalse(t.state.wrongPin)
    }

    @Test
    fun verifiedWrong_clearsDigitsAndShowsError() {
        val t = run(events = digits(1, 2, 3, 4) + PinEvent.Confirm + PinEvent.Verified(false))
        assertEquals(PinPhase.Entering, t.state.phase)
        assertEquals("", t.state.digits)
        assertTrue(t.state.wrongPin)
        assertEquals(1, t.state.failedAttempts)
        assertEquals(4, t.state.remainingAttempts)
    }

    @Test
    fun errorClears_whenUserStartsTyping() {
        val t = run(events = digits(1, 2, 3, 4) + PinEvent.Confirm + PinEvent.Verified(false) + PinEvent.Digit(7))
        assertFalse(t.state.wrongPin)
        assertEquals("7", t.state.digits)
    }

    @Test
    fun verified_withoutSubmit_isIgnored() {
        val t = run(events = arrayOf(PinEvent.Verified(true)))
        assertEquals(PinPhase.Entering, t.state.phase)
    }

    @Test
    fun tooManyFailures_lockOut_thenElapsedResets() {
        var t = PinTransition(PinEntryState(maxAttempts = 2))
        repeat(2) {
            for (e in digits(0, 0, 0, 0) + PinEvent.Confirm + PinEvent.Verified(false)) {
                t = PinEntryLogic.reduce(t.state, e)
            }
        }
        assertEquals(PinPhase.LockedOut, t.state.phase)
        assertEquals(0, t.state.remainingAttempts)

        t = PinEntryLogic.reduce(t.state, PinEvent.Digit(1))
        assertEquals("", t.state.digits)

        t = PinEntryLogic.reduce(t.state, PinEvent.LockoutElapsed)
        assertEquals(PinPhase.Entering, t.state.phase)
        assertEquals(0, t.state.failedAttempts)
        assertFalse(t.state.wrongPin)
    }

    @Test
    fun lockoutElapsed_outsideLockout_isIgnored() {
        val s = PinEntryState(digits = "12", failedAttempts = 2)
        assertEquals(s, PinEntryLogic.reduce(s, PinEvent.LockoutElapsed).state)
    }

    @Test
    fun customLength_isRespected() {
        val t = run(start = PinEntryState(length = 6), events = digits(1, 2, 3, 4) + PinEvent.Confirm)
        assertNull(t.submit)
        assertEquals(6, run(start = PinEntryState(length = 6), events = digits(1, 2, 3, 4, 5, 6, 7)).state.digits.length)
    }

    @Test
    fun keyCodes_mapToDigits() {
        assertEquals(0, PinKeys.digitOf(KeyEvent.KEYCODE_0))
        assertEquals(9, PinKeys.digitOf(KeyEvent.KEYCODE_9))
        assertEquals(5, PinKeys.digitOf(KeyEvent.KEYCODE_NUMPAD_5))
        assertNull(PinKeys.digitOf(KeyEvent.KEYCODE_A))
        assertNull(PinKeys.digitOf(KeyEvent.KEYCODE_DPAD_CENTER))
        assertTrue(PinKeys.isBackspace(KeyEvent.KEYCODE_DEL))
        assertFalse(PinKeys.isBackspace(KeyEvent.KEYCODE_BACK))
    }
}
