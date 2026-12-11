package com.tvshot.launcher.feature.weather

import com.tvshot.launcher.core.data.weather.GeoCity
import com.tvshot.launcher.core.data.weather.WeatherReading
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherLogicTest {
    private val lviv = GeoCity("Львів", "", 49.8, 24.0)
    private val hour = 60 * 60 * 1000L
    private fun reading(at: Long, lat: Double = 49.8) = WeatherReading(lat, 24.0, 3, 61, true, at)

    @Test fun staleOnlyAfterThreeHours() {
        assertFalse(WeatherDisplay.isStale(0, 3 * hour))
        assertTrue(WeatherDisplay.isStale(0, 3 * hour + 1))
    }

    @Test fun nowIsNullWhenDisabledNoCityOrOtherCity() {
        val r = reading(0)
        assertNull(WeatherDisplay.toNow(false, lviv, r, 0))
        assertNull(WeatherDisplay.toNow(true, null, r, 0))
        assertNull(WeatherDisplay.toNow(true, lviv, null, 0))
        assertNull(WeatherDisplay.toNow(true, lviv, reading(0, lat = 50.0), 0))
    }

    @Test fun nowCarriesTimeAndStaleFlag() {
        val at = (12 * 60 + 40) * 60_000L
        val fresh = WeatherDisplay.toNow(true, lviv, reading(at), at + hour, ZoneOffset.UTC)
        assertNotNull(fresh)
        assertEquals(12, fresh!!.updatedHour)
        assertEquals(40, fresh.updatedMinute)
        assertFalse(fresh.stale)
        assertTrue(WeatherDisplay.toNow(true, lviv, reading(at), at + 4 * hour, ZoneOffset.UTC)!!.stale)
    }

    @Test fun presetsAreUkrainianCitiesWithValidCoordinates() {
        assertEquals(12, PresetCities.all.size)
        assertEquals(PresetCities.all.size, PresetCities.all.map { it.name }.toSet().size)
        assertTrue(PresetCities.all.all { it.latitude in 44.0..53.0 && it.longitude in 22.0..41.0 })
        assertEquals("Київ", PresetCities.byName("Київ")!!.name)
        assertNull(PresetCities.byName("Лондон"))
    }

    @Test fun shortQueryIsIdle() {
        val s = CitySearchLogic.reduce(CitySearchState(), CitySearchEvent.QueryChanged("к"))
        assertEquals(SearchStatus.Idle, s.status)
        assertEquals("к", s.query)
    }

    @Test fun queryLoadsThenShowsResultsOrEmpty() {
        var s = CitySearchLogic.reduce(CitySearchState(), CitySearchEvent.QueryChanged("льв"))
        assertEquals(SearchStatus.Loading, s.status)
        s = CitySearchLogic.reduce(s, CitySearchEvent.Loaded("льв", listOf(lviv)))
        assertEquals(SearchStatus.Results, s.status)
        assertEquals(listOf(lviv), s.results)
        s = CitySearchLogic.reduce(s, CitySearchEvent.QueryChanged("львx"))
        s = CitySearchLogic.reduce(s, CitySearchEvent.Loaded("львx", emptyList()))
        assertEquals(SearchStatus.Empty, s.status)
    }

    @Test fun lateResponseForOldQueryIsIgnored() {
        var s = CitySearchLogic.reduce(CitySearchState(), CitySearchEvent.QueryChanged("льв"))
        s = CitySearchLogic.reduce(s, CitySearchEvent.QueryChanged("льві"))
        assertEquals(s, CitySearchLogic.reduce(s, CitySearchEvent.Loaded("льв", listOf(lviv))))
        assertEquals(s, CitySearchLogic.reduce(s, CitySearchEvent.Failed("льв")))
    }

    @Test fun failureShowsError() {
        var s = CitySearchLogic.reduce(CitySearchState(), CitySearchEvent.QueryChanged("льв"))
        s = CitySearchLogic.reduce(s, CitySearchEvent.Failed("льв"))
        assertEquals(SearchStatus.Error, s.status)
    }

    @Test fun clearingQueryResetsResults() {
        var s = CitySearchLogic.reduce(CitySearchState(), CitySearchEvent.QueryChanged("льв"))
        s = CitySearchLogic.reduce(s, CitySearchEvent.Loaded("льв", listOf(lviv)))
        s = CitySearchLogic.reduce(s, CitySearchEvent.QueryChanged(""))
        assertEquals(CitySearchState(), s)
    }
}
