package com.tvshot.launcher.core.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText

class SleepTimerTest {
    private val min = SleepTimerLogic.MinuteMs

    private class FakeStore(var value: Long? = null) : SleepTimerStore {
        override fun load() = value
        override fun save(deadline: Long?) { value = deadline }
    }

    private class FakeScheduler : SleepTimerScheduler {
        var at: Long? = null
        override fun schedule(atMs: Long) { at = atMs }
        override fun cancel() { at = null }
    }

    private class Env(store: FakeStore = FakeStore()) {
        var now = 1_000_000L
        var fired = 0
        val store = store
        val scheduler = FakeScheduler()
        val timer = SleepTimer({ now }, store, scheduler) { fired++ }
    }

    @Test fun radioButtonCyclesThroughChoicesThenOff() {
        assertEquals(30, SleepTimerLogic.cycle(null))
        assertEquals(60, SleepTimerLogic.cycle(30 * min))
        assertEquals(30, SleepTimerLogic.cycle(12 * min + 1))
        assertEquals(90, SleepTimerLogic.cycle(60 * min))
        assertNull(SleepTimerLogic.cycle(90 * min))
    }

    @Test fun labelRoundsUpToWholeMinutes() {
        assertEquals("ще 42 хв", UkText.of(SleepTimerLogic.label(42 * min)))
        assertEquals("ще 1 хв", UkText.of(SleepTimerLogic.label(30_000L)))
        assertEquals("менше хвилини", UkText.of(SleepTimerLogic.label(0L)))
    }

    @Test fun displayRoundsUpAndNullsWithoutTimer() {
        assertNull(SleepTimerLogic.displayMs(null, 5))
        assertEquals(2 * min, SleepTimerLogic.displayMs(1_000 + 61_000L, 1_000))
        assertEquals(0L, SleepTimerLogic.displayMs(10, 500))
    }

    @Test fun nextTickIsWhenWholeMinuteChanges() {
        assertEquals(min, SleepTimerLogic.nextTickDelayMs(42 * min))
        assertEquals(30_000L, SleepTimerLogic.nextTickDelayMs(41 * min + 30_000L))
        assertEquals(1_000L, SleepTimerLogic.nextTickDelayMs(min + 100L))
    }

    @Test fun startSchedulesAndPublishesRemaining() {
        val e = Env()
        e.timer.start(30)
        assertEquals(e.now + 30 * min, e.scheduler.at)
        assertEquals(e.now + 30 * min, e.store.value)
        assertEquals(30 * min, e.timer.remaining.value)
        assertTrue(e.timer.isActive)
    }

    @Test fun refreshTracksTimeWithoutFiring() {
        val e = Env()
        e.timer.start(30)
        e.now += 12 * min + 10_000L
        e.timer.refresh()
        assertEquals(18 * min, e.timer.remaining.value)
        assertEquals(0, e.fired)
    }

    @Test fun restartReplacesPreviousTimer() {
        val e = Env()
        e.timer.start(30)
        e.now += 10 * min
        e.timer.start(90)
        assertEquals(e.now + 90 * min, e.scheduler.at)
        assertEquals(90 * min, e.timer.remaining.value)
    }

    @Test fun cancelClearsEverythingAndNeverFires() {
        val e = Env()
        e.timer.start(60)
        e.timer.cancel()
        assertNull(e.timer.remaining.value)
        assertNull(e.scheduler.at)
        assertNull(e.store.value)
        assertFalse(e.timer.isActive)
        e.now += 2 * 60 * min
        e.timer.onAlarm()
        assertEquals(0, e.fired)
    }

    @Test fun alarmAtDeadlineFiresOnceAndResets() {
        val e = Env()
        e.timer.start(30)
        e.now += 30 * min
        e.timer.onAlarm()
        e.timer.onAlarm()
        assertEquals(1, e.fired)
        assertNull(e.timer.remaining.value)
        assertNull(e.store.value)
    }

    @Test fun earlyAlarmIsIgnored() {
        val e = Env()
        e.timer.start(30)
        e.now += 10 * min
        e.timer.onAlarm()
        assertEquals(0, e.fired)
        assertTrue(e.timer.isActive)
    }

    @Test fun missedAlarmFiresOnRefresh() {
        val e = Env()
        e.timer.start(30)
        e.now += 31 * min
        e.timer.refresh()
        assertEquals(1, e.fired)
        assertNull(e.timer.remaining.value)
    }

    @Test fun restoresFromStoreAfterProcessDeath() {
        val store = FakeStore(1_000_000L + 20 * min)
        val e = Env(store)
        assertEquals(20 * min, e.timer.remaining.value)
        e.now += 20 * min
        e.timer.onAlarm()
        assertEquals(1, e.fired)
    }
}
