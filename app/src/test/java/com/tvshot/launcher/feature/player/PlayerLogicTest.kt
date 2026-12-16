package com.tvshot.launcher.feature.player

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerLogicTest {
    @Test fun clockUnderHour() = assertEquals("34:12", formatClock((34 * 60 + 12) * 1000L))
    @Test fun clockPadsMinutes() = assertEquals("01:42", formatClock(102_000))
    @Test fun clockOverHour() = assertEquals("1:12:40", formatClock((3600 + 12 * 60 + 40) * 1000L))
    @Test fun clockNegative() = assertEquals("00:00", formatClock(-5))
    @Test fun clockTruncatesMillis() = assertEquals("00:01", formatClock(1999))
    @Test fun trackLength() = assertEquals("3:48", formatTrackLength((3 * 60 + 48) * 1000L))
    @Test fun trackLengthHour() = assertEquals("1:02:03", formatTrackLength((3600 + 123) * 1000L))

    @Test fun endTime() = assertEquals("10:31", formatEndTime(9 * 60 + 52, 2_308_000L))
    @Test fun endTimeRoundsUp() = assertEquals("10:01", formatEndTime(600, 1))
    @Test fun endTimeWrapsMidnight() = assertEquals("00:30", formatEndTime(23 * 60, 90 * 60_000L))

    @Test fun fraction() = assertEquals(0.5f, fractionOf(30, 60), 0.0001f)
    @Test fun fractionUnknownDuration() = assertEquals(0f, fractionOf(30, 0), 0f)
    @Test fun fractionClamped() = assertEquals(1f, fractionOf(90, 60), 0f)

    @Test fun stepAccelerates() {
        assertEquals(10_000L, seekStepMs(0))
        assertEquals(10_000L, seekStepMs(4))
        assertEquals(30_000L, seekStepMs(5))
        assertEquals(60_000L, seekStepMs(15))
    }
    @Test fun stepStartsFromSetting() {
        assertEquals(15_000L, seekStepMs(0, 15_000L))
        assertEquals(30_000L, seekStepMs(5, 15_000L))
        assertEquals(30_000L, seekStepMs(0, 30_000L))
        assertEquals(30_000L, seekStepMs(5, 30_000L))
        assertEquals(60_000L, seekStepMs(15, 30_000L))
    }
    @Test fun seekForward() = assertEquals(40_000L, seekBy(30_000, 10_000, 100_000))
    @Test fun seekClampsStart() = assertEquals(0L, seekBy(5_000, -10_000, 100_000))
    @Test fun seekClampsEnd() = assertEquals(100_000L, seekBy(95_000, 10_000, 100_000))
    @Test fun seekUnknownDuration() = assertEquals(0L, seekBy(0, 10_000, 0))

    @Test fun speedCycles() {
        assertEquals(1.25f, nextSpeed(1f), 0f)
        assertEquals(0.5f, nextSpeed(2f), 0f)
        assertEquals(1.25f, nextSpeed(3f), 0f)
    }
    @Test fun speedLabel() {
        assertEquals(UiText.res(R.string.player_speed_whole, 1), formatSpeed(1f))
        assertEquals(UiText.res(R.string.player_speed_decimal, 1, "25"), formatSpeed(1.25f))
        assertEquals(UiText.res(R.string.player_speed_decimal, 0, "5"), formatSpeed(0.5f))
    }

    @Test fun photoCounter() = assertEquals("12 / 48", formatPhotoCounter(11, 48))
    @Test fun resolution() = assertEquals("4032×3024", formatResolution(4032, 3024))
    @Test fun interval() = assertEquals(UiText.res(R.string.player_seconds, 5), formatSlideshowInterval(5))
    @Test fun wrapForward() = assertEquals(0, wrapIndex(47, 1, 48))
    @Test fun wrapBackward() = assertEquals(47, wrapIndex(0, -1, 48))
    @Test fun wrapEmpty() = assertEquals(0, wrapIndex(0, 1, 0))
}
