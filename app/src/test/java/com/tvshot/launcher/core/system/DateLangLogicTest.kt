package com.tvshot.launcher.core.system

import com.tvshot.launcher.core.i18n.TestDateNames
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DateLangLogicTest {
    @Test fun gmtLabels() {
        assertEquals("GMT+2", DateLangLogic.gmtLabel(2 * 3_600_000))
        assertEquals("GMT-5", DateLangLogic.gmtLabel(-5 * 3_600_000))
        assertEquals("GMT+5:30", DateLangLogic.gmtLabel(5 * 3_600_000 + 30 * 60_000))
        assertEquals("GMT", DateLangLogic.gmtLabel(0))
    }

    @Test fun zoneLabel() {
        assertEquals("Київ · GMT+2", DateLangLogic.zoneLabel("Europe/Kiev", 2 * 3_600_000))
        assertEquals("Гельсінкі · GMT+2", DateLangLogic.zoneLabel("Europe/Helsinki", 2 * 3_600_000))
        assertEquals("Buenos Aires · GMT-3", DateLangLogic.zoneLabel("America/Argentina/Buenos_Aires", -3 * 3_600_000))
        assertEquals("Київ · GMT+3", DateLangLogic.zoneLabel("Europe/Kyiv", 3 * 3_600_000))
    }

    @Test fun languages() {
        assertEquals(DateLangLogic.Language.Ukrainian, DateLangLogic.languageOf("uk"))
        assertEquals(DateLangLogic.Language.English, DateLangLogic.languageOf("EN"))
        assertNull(DateLangLogic.languageOf("de"))
        assertNull(DateLangLogic.languageOf(null))
    }

    @Test fun samples() {
        val t = LocalDateTime.of(2026, 12, 3, 9, 52)
        assertEquals("1\u00A0234,5 · 03.12.2026", DateLangLogic.numberDateSample(DateLangLogic.Language.Ukrainian, t))
        assertEquals("1,234.5 · 12/03/2026", DateLangLogic.numberDateSample(DateLangLogic.Language.English, t))
        assertEquals("03.12.2026 · 09:52", DateLangLogic.manualLabel(t, TestDateNames.uk))
    }

    @Test fun monthShiftClampsDay() {
        val p = DateTimeParts(2026, 1, 31, 10, 0).addMonths(1)
        assertEquals(DateTimeParts(2026, 2, 28, 10, 0), p)
    }

    @Test fun minutesRollOver() {
        assertEquals(DateTimeParts(2027, 1, 1, 0, 0), DateTimeParts(2026, 12, 31, 23, 59).addMinutes(1))
        assertEquals(DateTimeParts(2026, 12, 3, 8, 59), DateTimeParts(2026, 12, 3, 9, 0).addMinutes(-1))
    }

    @Test fun leapYearDay() {
        assertEquals(DateTimeParts(2025, 2, 28, 0, 0), DateTimeParts(2024, 2, 29, 0, 0).addYears(1))
    }

    @Test fun epoch() {
        val utc = ZoneId.of("UTC")
        assertEquals(0L, DateTimeParts(1970, 1, 1, 0, 0).toEpochMillis(utc))
        assertEquals(3_600_000L, DateTimeParts(1970, 1, 1, 1, 0).toEpochMillis(utc))
    }

    @Test fun yearRange() {
        assertTrue(DateLangLogic.yearInRange(DateTimeParts(2026, 1, 1, 0, 0)))
        assertTrue(!DateLangLogic.yearInRange(DateTimeParts(2038, 1, 1, 0, 0)))
    }
}
