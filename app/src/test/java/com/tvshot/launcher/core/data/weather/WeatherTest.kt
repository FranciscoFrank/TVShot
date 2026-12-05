package com.tvshot.launcher.core.data.weather

import com.tvshot.launcher.feature.weather.WeatherIcon
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun res(name: String) = File("src/test/resources/weather/$name").readText()

class OpenMeteoApiTest {
    @Test fun forecastUrl() {
        assertEquals(
            "https://api.open-meteo.com/v1/forecast?latitude=49.8383&longitude=24.0232" +
                "&current=temperature_2m,weather_code,is_day&timezone=auto",
            OpenMeteoApi.forecastUrl(49.83826, 24.02324),
        )
        assertTrue(OpenMeteoApi.forecastUrl(-1.5, -0.25).contains("latitude=-1.5000&longitude=-0.2500"))
    }

    @Test fun geocodingUrlEncodesQuery() {
        assertEquals(
            "https://geocoding-api.open-meteo.com/v1/search?name=%D0%9B%D1%8C%D0%B2%D1%96%D0%B2&count=10&language=uk",
            OpenMeteoApi.geocodingUrl(" Львів "),
        )
        assertTrue(OpenMeteoApi.geocodingUrl("New York").contains("name=New+York&"))
    }

    @Test fun parseForecast() {
        val r = OpenMeteoApi.parseForecast(res("forecast.json"), 1000L, 49.8, 24.0)
        assertEquals(-2, r.tempC)
        assertEquals(71, r.code)
        assertFalse(r.isDay)
        assertEquals(1000L, r.fetchedAtMillis)
        assertEquals(WeatherIcon.Snow, r.condition.icon)
    }

    @Test fun parseGeocoding() {
        val list = OpenMeteoApi.parseGeocoding(res("geocoding.json"))
        assertEquals(2, list.size)
        assertEquals(GeoCity("Львів", "Україна · Львівська область", 49.83826, 24.02324), list[0])
        assertEquals("Україна", list[1].region)
    }

    @Test fun parseGeocodingEmpty() {
        assertTrue(OpenMeteoApi.parseGeocoding(res("geocoding_empty.json")).isEmpty())
    }
}

class WeatherPolicyTest {
    @Test fun freshness() {
        val ttl = WeatherPolicy.CACHE_TTL_MILLIS
        assertTrue(WeatherPolicy.isFresh(0, ttl - 1))
        assertFalse(WeatherPolicy.isFresh(0, ttl))
        assertFalse(WeatherPolicy.isFresh(1000, 0)) // годинник пішов назад
    }

    @Test fun backoff() {
        assertEquals(0L, WeatherPolicy.backoffMillis(0))
        assertEquals(60_000L, WeatherPolicy.backoffMillis(1))
        assertEquals(120_000L, WeatherPolicy.backoffMillis(2))
        assertEquals(240_000L, WeatherPolicy.backoffMillis(3))
        assertEquals(WeatherPolicy.BACKOFF_MAX_MILLIS, WeatherPolicy.backoffMillis(50))
    }
}

class WeatherRepositoryTest {
    private class FakeStorage : WeatherStorage {
        val cityFlow = MutableStateFlow<GeoCity?>(null)
        val readingFlow = MutableStateFlow<WeatherReading?>(null)
        override val city = cityFlow
        override val lastReading = readingFlow
        val enabledFlow = MutableStateFlow(true)
        val fahrenheitFlow = MutableStateFlow(false)
        override val enabled = enabledFlow
        override val fahrenheit = fahrenheitFlow
        override suspend fun setEnabled(enabled: Boolean) { enabledFlow.value = enabled }
        override suspend fun setFahrenheit(fahrenheit: Boolean) { fahrenheitFlow.value = fahrenheit }
        override suspend fun saveCity(city: GeoCity) { cityFlow.value = city }
        override suspend fun saveReading(reading: WeatherReading) { readingFlow.value = reading }
    }

    private val lviv = GeoCity("Львів", "", 49.8, 24.0)
    private var now = 1_000_000L
    private var fail = false
    private var requests = 0
    private val fetcher = HttpFetcher {
        requests++
        if (fail) throw IOException("offline")
        res("forecast.json")
    }
    private val storage = FakeStorage().apply { cityFlow.value = lviv }
    private val repo = WeatherRepository(fetcher, storage, { now }, Dispatchers.Unconfined)

    @Test fun noCity() = runBlocking {
        storage.cityFlow.value = null
        assertEquals(WeatherResult.NoCity, repo.refresh())
        assertEquals(0, requests)
    }

    @Test fun cachesForThirtyMinutes() = runBlocking {
        assertTrue(repo.refresh() is WeatherResult.Fresh)
        now += WeatherPolicy.CACHE_TTL_MILLIS - 1
        repo.refresh()
        assertEquals(1, requests)
        now += 1
        repo.refresh()
        assertEquals(2, requests)
        assertEquals(now, storage.readingFlow.value?.fetchedAtMillis)
    }

    @Test fun failureKeepsLastValueAndBacksOff() = runBlocking {
        repo.refresh()
        now += WeatherPolicy.CACHE_TTL_MILLIS
        fail = true
        val r = repo.refresh() as WeatherResult.Failed
        assertEquals(-2, r.last?.tempC)
        assertEquals(2, requests)
        now += 30_000 // у межах паузи 1 хв: без нового запиту
        repo.refresh()
        assertEquals(2, requests)
        now += 30_000
        repo.refresh()
        assertEquals(3, requests)
        repo.refresh(force = true)
        assertEquals(4, requests)
    }

    @Test fun otherCityIgnoresCache() = runBlocking {
        repo.refresh()
        repo.setCity(GeoCity("Київ", "", 50.4, 30.5))
        fail = true
        val r = repo.refresh() as WeatherResult.Failed
        assertNull(r.last)
    }

    @Test fun searchBlankQueryMakesNoRequest() = runBlocking {
        assertTrue(repo.searchCities("  ").isEmpty())
        assertEquals(0, requests)
    }
}
