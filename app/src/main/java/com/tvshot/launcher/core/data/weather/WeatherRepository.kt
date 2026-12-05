package com.tvshot.launcher.core.data.weather

import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Погода для віджета. Сам нічого не опитує: викликач (на `Lifecycle.STARTED`) раз на хвилину-дві
 * викликає [refresh]; запит у мережу йде не частіше за кеш (30 хв) і паузу після збоїв.
 */
class WeatherRepository(
    private val fetcher: HttpFetcher,
    private val storage: WeatherStorage,
    private val clock: () -> Long = System::currentTimeMillis,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val mutex = Mutex()
    private var memory: WeatherReading? = null
    private var failures = 0
    private var retryNotBefore = 0L

    /** Обране місто. */
    val city: Flow<GeoCity?> get() = storage.city

    /** Останнє збережене значення (для показу без мережі, незалежно від свіжості). */
    val lastReading: Flow<WeatherReading?> get() = storage.lastReading

    /** Віджет погоди ввімкнено. */
    val enabled: Flow<Boolean> get() = storage.enabled
    val fahrenheit: Flow<Boolean> get() = storage.fahrenheit

    suspend fun setEnabled(enabled: Boolean) = storage.setEnabled(enabled)
    suspend fun setFahrenheit(fahrenheit: Boolean) = storage.setFahrenheit(fahrenheit)

    suspend fun setCity(city: GeoCity) {
        storage.saveCity(city)
        mutex.withLock {
            memory = null
            failures = 0
            retryNotBefore = 0
        }
    }

    /** Пошук міст геокодером Open-Meteo; порожній запит дає порожній список. Кидає [IOException]. */
    suspend fun searchCities(query: String): List<GeoCity> {
        if (query.isBlank()) return emptyList()
        return withContext(io) { OpenMeteoApi.parseGeocoding(fetcher.get(OpenMeteoApi.geocodingUrl(query))) }
    }

    /** [force] ігнорує кеш і паузу (дія користувача). */
    suspend fun refresh(force: Boolean = false): WeatherResult = mutex.withLock {
        val city = storage.city.first() ?: return WeatherResult.NoCity
        val now = clock()
        val cached = (memory ?: storage.lastReading.first())?.takeIf { it.isFor(city) }
        if (!force) {
            if (cached != null && WeatherPolicy.isFresh(cached.fetchedAtMillis, now)) {
                memory = cached
                return WeatherResult.Fresh(cached)
            }
            if (now < retryNotBefore) {
                return WeatherResult.Failed(cached, IOException("Повтор відкладено"))
            }
        }
        try {
            val reading = withContext(io) {
                val body = fetcher.get(OpenMeteoApi.forecastUrl(city.latitude, city.longitude))
                OpenMeteoApi.parseForecast(body, now, city.latitude, city.longitude)
            }
            memory = reading
            failures = 0
            retryNotBefore = 0
            storage.saveReading(reading)
            WeatherResult.Fresh(reading)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            failures++
            retryNotBefore = now + WeatherPolicy.backoffMillis(failures)
            WeatherResult.Failed(cached, e)
        }
    }
}
