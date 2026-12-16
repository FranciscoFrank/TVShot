package com.tvshot.launcher.feature.lock

import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.lock.ParentalConfig
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.feature.settings.Weekday
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class AppGateTest {
    // 2026-12-07 — понеділок.
    private fun at(day: Int, h: Int, m: Int = 0) = LocalDateTime.of(2026, 12, 7 + day, h, m)

    private val base = ParentalConfig(enabled = true, locked = setOf("p"))

    private fun decide(c: ParentalConfig, now: LocalDateTime, pin: Boolean = true, grace: Boolean = false, pkg: String = "p") =
        AppGate.decide(c, pin, pkg, now, grace)

    @Test
    fun unlockedOrDisabledAllows() {
        assertEquals(GateDecision.Allow, decide(base, at(0, 12), pkg = "other"))
        assertEquals(GateDecision.Allow, decide(base.copy(enabled = false), at(0, 12)))
    }

    @Test
    fun lockedWithoutScheduleNeedsPin() {
        assertEquals(GateDecision.NeedPin, decide(base, at(0, 12)))
    }

    @Test
    fun graceAndMissingPinAllow() {
        assertEquals(GateDecision.Allow, decide(base, at(0, 12), grace = true))
        assertEquals(GateDecision.Allow, decide(base, at(0, 12), pin = false))
    }

    @Test
    fun insideScheduleAllowsOutsideBlocks() {
        val c = base.copy(scheduleEnabled = true) // Пн–Пт 16:00–20:00
        assertEquals(GateDecision.Allow, decide(c, at(0, 17)))
        assertEquals(
            GateDecision.Unavailable(UiText.res(R.string.lock_gate_unavailable_from_time, "16:00")),
            decide(c, at(0, 9)),
        )
    }

    @Test
    fun afterWindowPointsToNextDay() {
        val c = base.copy(scheduleEnabled = true)
        assertEquals(GateDecision.Unavailable(UiText.res(R.string.lock_gate_unavailable_from_day, UiText.res(Weekday.Tue.shortRes), "16:00")), decide(c, at(0, 20)))
        // П'ятниця ввечері: наступний початок у понеділок.
        assertEquals(GateDecision.Unavailable(UiText.res(R.string.lock_gate_unavailable_from_day, UiText.res(Weekday.Mon.shortRes), "16:00")), decide(c, at(4, 21)))
    }

    @Test
    fun noDaysSelectedHasNoTime() {
        val c = base.copy(scheduleEnabled = true, dayMask = 0)
        assertEquals(GateDecision.Unavailable(UiText.res(R.string.lock_gate_unavailable)), decide(c, at(0, 17)))
    }
}
