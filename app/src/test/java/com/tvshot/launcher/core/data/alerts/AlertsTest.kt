package com.tvshot.launcher.core.data.alerts

import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun sample() = File("src/test/resources/alerts/ubilling.json").readText()

class AlertsApiTest {
    @Test fun activeRegionHasElapsedFromServerClock() {
        // Запис 2026-12-12 14:31:31: Київська область, тривога з 12:54:46 -> 96 хв.
        val obs = AlertsApi.parse(sample(), "Київська область")!!
        assertTrue(obs.active)
        assertEquals(96, obs.elapsedMinutes)
    }

    @Test fun calmRegion() {
        val obs = AlertsApi.parse(sample(), "Волинська область")!!
        assertFalse(obs.active)
    }

    @Test fun cityOfKyivIsSeparateFromOblast() {
        assertFalse(AlertsApi.parse(sample(), "м. Київ")!!.active)
        assertTrue(AlertsApi.parse(sample(), "Київська область")!!.active)
    }

    @Test fun veryOldAlertKeepsLongElapsed() {
        val obs = AlertsApi.parse(sample(), "Луганська область")!!
        assertTrue(obs.active)
        assertTrue(obs.elapsedMinutes > 365L * 24 * 60)
    }

    @Test fun unknownRegionGivesNull() {
        assertNull(AlertsApi.parse(sample(), "Атлантида"))
    }

    @Test fun matchIgnoresCaseAndSpaces() {
        assertNotNull(AlertsApi.parse(sample(), "  волинська ОБЛАСТЬ "))
    }

    @Test fun missingTimestampsGiveZeroElapsed() {
        val body = """{"states":{"Київська область":{"alertnow":true}}}"""
        val obs = AlertsApi.parse(body, "Київська область")!!
        assertTrue(obs.active)
        assertEquals(0, obs.elapsedMinutes)
    }

    @Test fun badJsonThrows() {
        val failed = runCatching { AlertsApi.parse("<html>429</html>", "Київська область") }.isFailure
        assertTrue(failed)
    }

    @Test fun everyRegionOfTheListExistsInTheSource() {
        val keys = AlertRegions.all
        val body = sample()
        keys.forEach { assertNotNull("нема в джерелі: $it", AlertsApi.parse(body, it)) }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test fun shortName() {
        assertEquals("Волинська обл.", AlertRegions.shortName("Волинська область"))
        assertEquals("м. Київ", AlertRegions.shortName("м. Київ"))
    }
}

class AlertTrackerTest {
    private fun active(min: Long) = AlertObservation(true, 0, min * 60)
    private val calm = AlertObservation(false, null, null)

    @Test fun calmStaysCalm() {
        val t = AlertTracker()
        assertEquals(AlertStatus.Calm, t.update(calm, 0))
    }

    @Test fun alertStartsAndUpdatesElapsed() {
        val t = AlertTracker()
        assertEquals(AlertStatus.Active(0, 1), t.update(active(0), 0))
        assertEquals(AlertStatus.Active(5, 1), t.update(active(5), 60_000))
    }

    @Test fun clearShowsDurationThenExpires() {
        val t = AlertTracker(clearShowMs = 60_000)
        t.update(active(47), 0)
        val cleared = t.update(calm, 30_000)
        assertEquals(AlertStatus.Cleared(47, 1), cleared)
        assertEquals(60_000L, t.msUntilExpiry(30_000))
        assertEquals(AlertStatus.Cleared(47, 1), t.current(89_999))
        assertEquals(AlertStatus.Calm, t.current(90_000))
        assertNull(t.msUntilExpiry(90_000))
    }

    @Test fun nextAlertGetsNewEpisode() {
        val t = AlertTracker()
        t.update(active(1), 0)
        t.update(calm, 60_000)
        assertEquals(AlertStatus.Active(0, 2), t.update(active(0), 200_000))
    }

    @Test fun failureKeepsActiveButGoesQuietWhenStale() {
        val t = AlertTracker(staleMs = 10 * 60_000)
        t.update(active(3), 0)
        assertEquals(AlertStatus.Active(3, 1), t.update(null, 5 * 60_000))
        assertEquals(AlertStatus.Calm, t.update(null, 10 * 60_000 + 1))
    }

    @Test fun longPauseDoesNotInventAClear() {
        val t = AlertTracker(staleMs = 10 * 60_000)
        t.update(active(3), 0)
        // Повернулися через годину, тривоги вже нема: тихо, без «Відбою».
        assertEquals(AlertStatus.Calm, t.update(calm, 60 * 60_000))
    }

    @Test fun resetForgetsEverything() {
        val t = AlertTracker()
        t.update(active(3), 0)
        t.reset()
        assertEquals(AlertStatus.Calm, t.current(1))
    }
}

class AlertFormatTest {
    @Test fun long() {
        assertEquals("0 хв", AlertFormat.long(0))
        assertEquals("12 хв", AlertFormat.long(12))
        assertEquals("1 год", AlertFormat.long(60))
        assertEquals("3 год 5 хв", AlertFormat.long(185))
        assertEquals("2 д", AlertFormat.long(2 * 24 * 60))
        assertEquals("1 д 2 год", AlertFormat.long(26 * 60 + 10))
    }

    @Test fun compact() {
        assertEquals("12′", AlertFormat.compact(12))
        assertEquals("3г", AlertFormat.compact(185))
        assertEquals("2д", AlertFormat.compact(2 * 24 * 60 + 5))
    }
}

class AlertsRepositoryTest {
    private var now = 0L
    private fun repo(fetcher: (String) -> String) =
        AlertsRepository({ fetcher(it) }, clock = { now }, io = Dispatchers.Unconfined)

    @Test fun pollMapsActiveRegion() = runBlocking {
        val r = repo { sample() }
        val s = r.poll("Київська область")
        assertEquals(AlertStatus.Active(96, 1), s)
        assertEquals(AlertsLink.Ok, r.link.value)
    }

    @Test fun networkFailureIsSilent() = runBlocking {
        val r = repo { throw IOException("HTTP 429") }
        assertEquals(AlertStatus.Calm, r.poll("Київська область"))
        assertEquals(AlertsLink.Failed, r.link.value)
    }

    @Test fun badBodyIsSilent() = runBlocking {
        val r = repo { "not json" }
        assertEquals(AlertStatus.Calm, r.poll("Київська область"))
        assertEquals(AlertsLink.Failed, r.link.value)
    }

    @Test fun changingRegionForgetsPreviousAlert() = runBlocking {
        val r = repo { sample() }
        r.poll("Київська область")
        now += 1_000
        assertEquals(AlertStatus.Calm, r.poll("Волинська область"))
    }
}
