package com.example.f1widget.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.f1widget.domain.nextSession
import com.example.f1widget.domain.scheduleFor
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json

private val Context.cacheDataStore: DataStore<Preferences> by preferencesDataStore(name = "f1_cache")

private object CacheKeys {
    val races = stringPreferencesKey("races")
    val driverStandings = stringPreferencesKey("driver_standings")
    val constructorStandings = stringPreferencesKey("constructor_standings")
    val results = stringPreferencesKey("results")
    val qualifying = stringPreferencesKey("qualifying")
    val weather = stringPreferencesKey("weather")
    val updatedAt = longPreferencesKey("updated_at")
    val favouriteDriver = stringPreferencesKey("favourite_driver")
    val favouriteConstructor = stringPreferencesKey("favourite_constructor")
}

class Repository(
    context: Context,
    private val api: JolpicaApi = JolpicaApi()
) {
    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun refresh() {
        val races = api.fetchRaces()
        delay(300)
        val driverStandings = api.fetchDriverStandings()
        delay(300)
        val constructorStandings = api.fetchConstructorStandings()
        delay(300)
        val results = api.fetchLastResults()
        delay(300)
        val qualifying = api.fetchNextQualifying()
        delay(300)
        val weather = fetchWeatherFor(races)
        val updatedAt = System.currentTimeMillis()

        appContext.cacheDataStore.edit { prefs ->
            prefs[CacheKeys.races] = races
            prefs[CacheKeys.driverStandings] = driverStandings
            prefs[CacheKeys.constructorStandings] = constructorStandings
            prefs[CacheKeys.results] = results
            prefs[CacheKeys.qualifying] = qualifying
            if (weather != null) {
                prefs[CacheKeys.weather] = weather
            }
            prefs[CacheKeys.updatedAt] = updatedAt
        }
    }

    private suspend fun fetchWeatherFor(racesJson: String): String? {
        val races = decode(racesJson)?.mrData?.raceTable?.races.orEmpty()
        val now = Instant.now()
        val session = nextSession(races, now) ?: return null
        if (session.start.isAfter(now.plus(Duration.ofDays(16)))) return null
        val race = races.firstOrNull { race ->
            scheduleFor(race).any { it.start == session.start && it.type == session.type }
        } ?: return null
        val latitude = race.circuit.location.lat ?: return null
        val longitude = race.circuit.location.longitude ?: return null
        return runCatching { api.fetchWeather(latitude, longitude) }.getOrNull()
    }

    suspend fun races(): List<Race> =
        decode(prefs()[CacheKeys.races])?.mrData?.raceTable?.races.orEmpty()

    suspend fun driverStandings(): List<DriverStanding> =
        decode(prefs()[CacheKeys.driverStandings])?.mrData?.standingsTable?.standingsLists?.firstOrNull()
            ?.driverStandings.orEmpty()

    suspend fun constructorStandings(): List<ConstructorStanding> =
        decode(prefs()[CacheKeys.constructorStandings])?.mrData?.standingsTable?.standingsLists?.firstOrNull()
            ?.constructorStandings.orEmpty()

    suspend fun lastRace(): Race? =
        decode(prefs()[CacheKeys.results])?.mrData?.raceTable?.races?.firstOrNull()

    suspend fun lastResults(): List<RaceResult> = lastRace()?.results.orEmpty()

    suspend fun nextQualifyingRace(): Race? =
        decode(prefs()[CacheKeys.qualifying])?.mrData?.raceTable?.races?.firstOrNull()

    suspend fun nextQualifying(): List<QualifyingResult> =
        nextQualifyingRace()?.qualifyingResults.orEmpty()

    suspend fun weather(): WeatherResponse? =
        prefs()[CacheKeys.weather]?.let { raw ->
            runCatching { json.decodeFromString<WeatherResponse>(raw) }.getOrNull()
        }

    suspend fun lastUpdated(): Instant? =
        prefs()[CacheKeys.updatedAt]?.let { Instant.ofEpochMilli(it) }

    suspend fun favouriteDriverId(): String? = prefs()[CacheKeys.favouriteDriver]

    suspend fun favouriteConstructorId(): String? = prefs()[CacheKeys.favouriteConstructor]

    suspend fun setFavouriteDriver(driverId: String?) =
        setFavourite(CacheKeys.favouriteDriver, driverId)

    suspend fun setFavouriteConstructor(constructorId: String?) =
        setFavourite(CacheKeys.favouriteConstructor, constructorId)

    private suspend fun setFavourite(key: Preferences.Key<String>, value: String?) {
        appContext.cacheDataStore.edit { prefs ->
            if (value == null) prefs.remove(key) else prefs[key] = value
        }
    }

    private suspend fun prefs(): Preferences = appContext.cacheDataStore.data.first()

    private fun decode(raw: String?): F1Response? =
        raw?.let { runCatching { json.decodeFromString<F1Response>(it) }.getOrNull() }
}
