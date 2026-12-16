package com.tvshot.launcher.feature.lock

import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.lock.PinCheck
import com.tvshot.launcher.core.i18n.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PinFlowLogicTest {
    @Test
    fun startsWithVerifyOnlyWhenPinIsSet() {
        assertEquals(PinStep.Verify, PinFlowLogic.initial(PinPurpose.EnterAdvanced, true).step)
        assertEquals(PinStep.New, PinFlowLogic.initial(PinPurpose.EnterAdvanced, false).step)
    }

    @Test
    fun newPinThenMatchingConfirmSaves() {
        val s0 = PinFlowLogic.initial(PinPurpose.EnterAdvanced, false)
        val s1 = (PinFlowLogic.onSubmitted(s0, "1234") as PinFlowAction.Next).state
        assertEquals(PinStep.Confirm, s1.step)
        assertEquals(PinFlowAction.Save("1234"), PinFlowLogic.onSubmitted(s1, "1234"))
    }

    @Test
    fun mismatchRestartsAtNewWithNotice() {
        val s1 = (PinFlowLogic.onSubmitted(PinFlowLogic.initial(PinPurpose.Change, false), "1234") as PinFlowAction.Next).state
        val s2 = (PinFlowLogic.onSubmitted(s1, "4321") as PinFlowAction.Next).state
        assertEquals(PinStep.New, s2.step)
        assertNull(s2.firstEntry)
        assertEquals(UiText.res(R.string.lock_pin_mismatch), PinFlowLogic.notice(s2))
    }

    @Test
    fun verifyRequestsCheckAndChangeContinuesToNew() {
        val s = PinFlowLogic.initial(PinPurpose.Change, true)
        assertEquals(PinFlowAction.Verify("0000"), PinFlowLogic.onSubmitted(s, "0000"))
        assertEquals(PinStep.New, PinFlowLogic.afterVerified(s)?.step)
        assertNull(PinFlowLogic.afterVerified(PinFlowLogic.initial(PinPurpose.EnterAdvanced, true)))
    }

    @Test
    fun wrongPinSyncsAttemptsFromStore() {
        val e = PinFlowLogic.applyCheck(PinEntryState(digits = "1234", phase = PinPhase.Checking), PinCheck.Wrong(3))
        assertEquals(2, e.failedAttempts)
        assertEquals(3, e.remainingAttempts)
        assertEquals(PinPhase.Entering, e.phase)
        assertEquals("", e.digits)
    }

    @Test
    fun lockedStartsCountdownRoundedUp() {
        val e = PinFlowLogic.applyCheck(PinEntryState(), PinCheck.Locked(29_001))
        assertEquals(PinPhase.LockedOut, e.phase)
        assertEquals(30, e.lockoutSeconds)
        assertEquals(1, PinFlowLogic.lockoutSeconds(1))
    }

    @Test
    fun unlockAppVerifiesOnlyAndShowsNote() {
        val note = UiText.res(R.string.lock_gate_unavailable_from_time, "16:00")
        val s = PinFlowLogic.initial(PinPurpose.UnlockApp, true, note)
        assertEquals(PinStep.Verify, s.step)
        assertEquals(note, PinFlowLogic.subtitle(s))
        assertNull(PinFlowLogic.afterVerified(s))
        assertEquals(UiText.res(R.string.lock_pin_sub_open_app), PinFlowLogic.subtitle(PinFlowLogic.initial(PinPurpose.UnlockApp, true)))
    }
}
