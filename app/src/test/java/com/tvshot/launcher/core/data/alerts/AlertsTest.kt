package com.tvshot.launcher.core.data.alerts

import androidx.datastore.preferences.core.mutablePreferencesOf
import java.io.File
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText

private fun alertsSample() = File("src/test/resources/alerts/aiu-alerts.json").readText()
private fun regionsAsset() = File("src/main/assets/${AlertRegionTree.ASSET}").readText()
private val tree by lazy { AlertRegionTree.parse(regionsAsset()) }

/** Знімок 2026-12-12 ~13:15Z; «зараз» для тестів — 13:30Z. */
private val NOW = Instant.parse("2026-12-12T13:30:00Z").toEpochMilli()

private fun area(state: String, district: String? = null) = AlertArea.of(tree, AlertSelection(state, district))!!
private fun observe(state: String, district: String? = null, now: Long = NOW) =
    AirAlertsApi.observe(AirAlertsApi.parseAir(alertsSample()), area(state, district), now)

class AirAlertsApiTest {
    @Test fun onlyAirAlertsAreKept() {
        val air = AirAlertsApi.parseAir(alertsSample())
        assertFalse("1313: лише артилерія й бої", "1313" in air)
        assertTrue("1284: AIR поряд з артилерією", "1284" in air)
    }

    @Test fun inheritedAlertCountsForItsOwnRegion() {
        // Запис громади 351 містить і тривогу району 47 (regionId усередині alert).
        val air = AirAlertsApi.parseAir(alertsSample())
        assertEquals(Instant.parse("2026-12-12T07:52:50.776326Z").toEpochMilli(), air["351"])
        assertEquals(Instant.parse("2026-12-12T10:07:21.153999Z").toEpochMilli(), air["47"])
    }

    @Test fun districtAlert() {
        val obs = observe("17", "98") // Миколаївський район з 12:24:01Z
        assertTrue(obs.active)
        assertEquals(65, obs.elapsedMinutes)
    }

    @Test fun stateAlertCoversEveryDistrict() {
        val obs = observe("16", "85") // Луганська область, Сватівський район
        assertTrue(obs.active)
        assertTrue(obs.elapsedMinutes > 30L * 24 * 60)
    }

    @Test fun communityAlertCoversItsDistrict() {
        assertTrue(observe("22", "124").active) // Липецька громада (1284) у Харківському районі
    }

    @Test fun nonAirCommunityAlertIsIgnored() {
        assertFalse(observe("22", "122").active) // Вовчанська громада (1313): лише артилерія
    }

    @Test fun otherDistrictDoesNotMatch() {
        assertFalse(observe("17", "96").active) // Баштанський, хоча Миколаївський під тривогою
        assertFalse(observe("8", "40").active) // Ковельський
    }

    @Test fun wholeStateMatchesStateOrDistrictButNotCommunityOnly() {
        assertTrue(observe("17").active)
        assertFalse(observe("22").active) // Харківська: лише прифронтові громади, не вся область
        assertFalse(observe("8").active)
    }

    @Test fun durationStartsFromEarliestRelevantAlert() {
        // Нікопольський район: район з 10:07, громада 351 з 07:52:50 -> 337 хв до 13:30.
        assertEquals(337, observe("9", "47").elapsedMinutes)
    }

    @Test fun citiesAreSeparateStates() {
        assertTrue(observe("926").active) // м. Миколаїв
        assertFalse(observe("31").active) // м. Київ
    }

    @Test fun clockBehindStartGivesZero() {
        val early = Instant.parse("2026-12-12T12:00:00Z").toEpochMilli()
        val obs = observe("17", "98", now = early)
        assertTrue(obs.active)
        assertEquals(0, obs.elapsedMinutes)
    }

    @Test fun unsyncedClockGivesZero() {
        val obs = observe("16", now = 0L)
        assertTrue(obs.active)
        assertEquals(0, obs.elapsedMinutes)
    }

    @Test fun missingTimestampsGiveZeroElapsed() {
        val body = """{"raw":[{"location_type":"raion","location_uid":98,"alert_type":"air_raid"}]}"""
        val obs = AirAlertsApi.observe(AirAlertsApi.parseAir(body), area("17", "98"), NOW)
        assertTrue(obs.active)
        assertEquals(0, obs.elapsedMinutes)
    }

    @Test fun aiuIdsMapToTreeIds() {
        assertEquals("926", AirAlertsApi.treeId("city", "5926")) // м. Миколаїв
        assertEquals("564", AirAlertsApi.treeId("city", "5564")) // м. Запоріжжя
        assertEquals("9999", AirAlertsApi.treeId("oblast", "29")) // Крим
        assertEquals("48", AirAlertsApi.treeId("raion", "48"))
        assertEquals("31", AirAlertsApi.treeId("city", "31")) // м. Київ без зсуву
        assertNull(AirAlertsApi.treeId("raion", "abc"))
    }

    @Test fun cityAlertCountsForCityState() {
        assertTrue(observe("926").active) // у зразку м. Миколаїв прийшов як city 5926
    }

    @Test fun finishedAlertIsIgnored() {
        val body = """{"raw":[{"location_type":"raion","location_uid":"98","alert_type":"air_raid",""" +
            """"started_at":"2026-12-12T12:00:00Z","finished_at":"2026-12-12T12:30:00Z"}]}"""
        assertFalse(AirAlertsApi.observe(AirAlertsApi.parseAir(body), area("17", "98"), NOW).active)
    }

    @Test fun emptyListIsCalm() {
        assertFalse(AirAlertsApi.observe(AirAlertsApi.parseAir("""{"raw":[]}"""), area("17"), NOW).active)
    }

    @Test fun badJsonThrows() {
        assertTrue(runCatching { AirAlertsApi.parseAir("<html>502</html>") }.isFailure)
    }

    @Test fun timestampsWithAnyFraction() {
        assertNotNull(AirAlertsApi.epochMs("2026-12-12T13:12:44.98Z"))
        assertNotNull(AirAlertsApi.epochMs("2026-03-10T14:01:38.075992Z"))
        assertNotNull(AirAlertsApi.epochMs("2022-12-10T22:22:00Z"))
        assertNull(AirAlertsApi.epochMs("вчора"))
        assertNull(AirAlertsApi.epochMs(null))
    }
}

@Serializable private data class RegionsDto(val states: List<NodeDto>)
@Serializable private data class NodeDto(
    val regionId: String,
    val regionName: String,
    val regionType: String,
    val regionChildIds: List<NodeDto>? = null,
)

class AlertRegionTreeTest {
    @Test fun assetHasWholeTree() {
        assertEquals(29, tree.states.size)
        assertEquals(122, tree.states.sumOf { it.districts.size })
        assertEquals(1454, tree.states.sumOf { s -> s.districts.sumOf { it.communityIds.size } })
        assertNull("тестовий регіон відкинуто", tree.state("0"))
        assertTrue(tree.state("31")!!.districts.isEmpty())
        val ids = tree.states.flatMap { s -> listOf(s.id) + s.districts.flatMap { listOf(it.id) + it.communityIds } }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test fun assetMatchesSirenRegionsSample() {
        val json = Json { ignoreUnknownKeys = true }
        val sample = json.decodeFromString<RegionsDto>(File("src/test/resources/alerts/siren-regions.json").readText())
        for (s in sample.states) {
            val state = tree.state(s.regionId)
            if (s.regionId == "0") {
                assertNull(state)
                continue
            }
            assertNotNull(s.regionName, state)
            assertEquals(s.regionName, state!!.name)
            val expected = s.regionChildIds.orEmpty().associate { d ->
                d.regionId to (d.regionName to d.regionChildIds.orEmpty().map { it.regionId }.toSet())
            }
            val actual = state.districts.associate { it.id to (it.name to it.communityIds.toSet()) }
            assertEquals(expected, actual)
        }
    }

    @Test fun statesAreSortedWithCitiesNextToTheirOblast() {
        val names = tree.states.map { it.name }
        assertEquals(names.indexOf("Київська область") - 1, names.indexOf("м. Київ"))
        assertTrue(names.indexOf("Вінницька область") < names.indexOf("Волинська область"))
    }

    @Test fun settingsCanSkipCommunities() {
        val light = AlertRegionTree.parse(regionsAsset(), withCommunities = false)
        assertEquals(122, light.states.sumOf { it.districts.size })
        assertEquals(0, light.states.sumOf { s -> s.districts.sumOf { it.communityIds.size } })
    }

    @Test fun districtAreaHasStateDistrictAndCommunities() {
        val a = area("8", "40")
        assertTrue("8" in a.ids && "40" in a.ids)
        assertFalse("39" in a.ids) // Луцький район
        assertEquals(2 + tree.state("8")!!.districts.first { it.id == "40" }.communityIds.size, a.ids.size)
    }

    @Test fun unknownIdsGiveNoArea() {
        assertNull(AlertArea.of(tree, AlertSelection("777")))
        assertNull(AlertArea.of(tree, AlertSelection("8", "98"))) // район іншої області
    }

    @Test fun labels() {
        assertEquals("Ковельський р-н", area("8", "40").shortLabel)
        assertEquals("Ковельський район, Волинська область", area("8", "40").fullLabel)
        assertEquals("Волинська обл.", area("8").shortLabel)
        assertEquals("м. Київ", area("31").shortLabel)
        assertEquals("м. Харків", area("1293").shortLabel)
    }
}

class AlertMigrationTest {
    @Test fun everyLegacyOblastMapsToTheSameName() {
        for (name in AlertRegions.legacyNames) {
            val sel = AlertRegions.migrateLegacy(name)
            assertNotNull(name, sel)
            assertNull(sel!!.districtId)
            assertEquals(name, tree.state(sel.stateId)?.name)
        }
    }

    @Test fun legacyMatchIgnoresCaseAndSpaces() {
        assertEquals(AlertSelection("8"), AlertRegions.migrateLegacy("  волинська ОБЛАСТЬ "))
    }

    @Test fun sevastopolIsNotMigrated() {
        assertNull(AlertRegions.migrateLegacy("Севастополь"))
    }

    @Test fun storeReadsLegacyNameAsState() {
        val prefs = mutablePreferencesOf(AlertsStore.LegacyRegionKey to "Київська область")
        assertEquals(AlertSelection("14"), AlertsStore.selectionOf(prefs))
    }

    @Test fun newKeysWinOverLegacy() {
        val prefs = mutablePreferencesOf(
            AlertsStore.LegacyRegionKey to "Київська область",
            AlertsStore.StateKey to "8",
            AlertsStore.DistrictKey to "40",
        )
        assertEquals(AlertSelection("8", "40"), AlertsStore.selectionOf(prefs))
    }

    @Test fun nothingSavedIsOff() {
        assertNull(AlertsStore.selectionOf(mutablePreferencesOf()))
        assertNull(AlertsStore.selectionOf(mutablePreferencesOf(AlertsStore.LegacyRegionKey to "Атлантида")))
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
        assertEquals("0 хв", UkText.of(AlertFormat.long(0)))
        assertEquals("12 хв", UkText.of(AlertFormat.long(12)))
        assertEquals("1 год", UkText.of(AlertFormat.long(60)))
        assertEquals("3 год 5 хв", UkText.of(AlertFormat.long(185)))
        assertEquals("2 д", UkText.of(AlertFormat.long(2 * 24 * 60)))
        assertEquals("1 д 2 год", UkText.of(AlertFormat.long(26 * 60 + 10)))
    }

    @Test fun compact() {
        assertEquals("12′", UkText.of(AlertFormat.compact(12)))
        assertEquals("3г", UkText.of(AlertFormat.compact(185)))
        assertEquals("2д", UkText.of(AlertFormat.compact(2 * 24 * 60 + 5)))
    }
}

class AlertsRepositoryTest {
    private var now = 0L
    private var fetches = 0
    private fun repo(fetcher: (String) -> String) = AlertsRepository(
        fetcher = { fetches++; fetcher(it) },
        regionsText = ::regionsAsset,
        clock = { now },
        wallClock = { NOW },
        io = Dispatchers.Unconfined,
    )

    @Test fun pollMapsDistrictAlert() = runBlocking {
        val r = repo { alertsSample() }
        assertEquals(AlertStatus.Active(65, 1), r.poll(AlertSelection("17", "98")))
        assertEquals(AlertsLink.Ok, r.link.value)
        assertEquals("Миколаївський р-н", r.area()?.shortLabel)
    }

    @Test fun networkFailureIsSilent() = runBlocking {
        val r = repo { throw IOException("HTTP 503") }
        assertEquals(AlertStatus.Calm, r.poll(AlertSelection("17", "98")))
        assertEquals(AlertsLink.Failed, r.link.value)
    }

    @Test fun badBodyIsSilent() = runBlocking {
        val r = repo { "not json" }
        assertEquals(AlertStatus.Calm, r.poll(AlertSelection("17")))
        assertEquals(AlertsLink.Failed, r.link.value)
    }

    @Test fun unknownSelectionDoesNotFetch() = runBlocking {
        val r = repo { alertsSample() }
        assertEquals(AlertStatus.Calm, r.poll(AlertSelection("777")))
        assertEquals(0, fetches)
        assertNull(r.area())
    }

    @Test fun changingSelectionForgetsPreviousAlert() = runBlocking {
        val r = repo { alertsSample() }
        r.poll(AlertSelection("17", "98"))
        now += 1_000
        assertEquals(AlertStatus.Calm, r.poll(AlertSelection("17", "96")))
        assertEquals("Баштанський р-н", r.area()?.shortLabel)
    }
}
