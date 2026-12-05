package com.tvshot.launcher.core.data.weather

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Збережене місто й останнє відоме значення (для показу без мережі). */
interface WeatherStorage {
    val city: Flow<GeoCity?>
    val lastReading: Flow<WeatherReading?>
    /** Віджет погоди ввімкнено (типово так). */
    val enabled: Flow<Boolean>
    val fahrenheit: Flow<Boolean>
    suspend fun saveCity(city: GeoCity)
    suspend fun setEnabled(enabled: Boolean)
    suspend fun setFahrenheit(fahrenheit: Boolean)
    suspend fun saveReading(reading: WeatherReading)
}

class DataStoreWeatherStorage(private val dataStore: DataStore<Preferences>) : WeatherStorage {
    /** Ключі погоди; `internal`, бо їх читає й резервна копія (LN-16). */
    internal object K {
        val name = stringPreferencesKey("weather_city_name")
        val region = stringPreferencesKey("weather_city_region")
        val lat = doublePreferencesKey("weather_city_lat")
        val lon = doublePreferencesKey("weather_city_lon")
        val rLat = doublePreferencesKey("weather_last_lat")
        val rLon = doublePreferencesKey("weather_last_lon")
        val temp = intPreferencesKey("weather_last_temp")
        val code = intPreferencesKey("weather_last_code")
        val day = intPreferencesKey("weather_last_day")
        val at = longPreferencesKey("weather_last_at")
        val enabled = booleanPreferencesKey("weather_enabled")
        val fahrenheit = booleanPreferencesKey("weather_fahrenheit")
    }

    override val city: Flow<GeoCity?> = dataStore.data.map { p ->
        val name = p[K.name] ?: return@map null
        GeoCity(name, p[K.region].orEmpty(), p[K.lat] ?: return@map null, p[K.lon] ?: return@map null)
    }

    override val lastReading: Flow<WeatherReading?> = dataStore.data.map { p ->
        WeatherReading(
            latitude = p[K.rLat] ?: return@map null,
            longitude = p[K.rLon] ?: return@map null,
            tempC = p[K.temp] ?: return@map null,
            code = p[K.code] ?: return@map null,
            isDay = (p[K.day] ?: 1) != 0,
            fetchedAtMillis = p[K.at] ?: return@map null,
        )
    }

    override val enabled: Flow<Boolean> = dataStore.data.map { it[K.enabled] ?: true }
    override val fahrenheit: Flow<Boolean> = dataStore.data.map { it[K.fahrenheit] ?: false }

    override suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { it[K.enabled] = enabled }
    }

    override suspend fun setFahrenheit(fahrenheit: Boolean) {
        dataStore.edit { it[K.fahrenheit] = fahrenheit }
    }

    override suspend fun saveCity(city: GeoCity) {
        dataStore.edit {
            it[K.name] = city.name
            it[K.region] = city.region
            it[K.lat] = city.latitude
            it[K.lon] = city.longitude
        }
    }

    override suspend fun saveReading(reading: WeatherReading) {
        dataStore.edit {
            it[K.rLat] = reading.latitude
            it[K.rLon] = reading.longitude
            it[K.temp] = reading.tempC
            it[K.code] = reading.code
            it[K.day] = if (reading.isDay) 1 else 0
            it[K.at] = reading.fetchedAtMillis
        }
    }
}
