package com.example.f1widget.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.f1widget.domain.nextSession
import com.example.f1widget.domain.scheduleFor
import com.example.f1widget.domain.use24HourTime
import java.io.File
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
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
    val weatherCircuit = stringPreferencesKey("weather_circuit")
    val updatedAt = longPreferencesKey("updated_at")
    val favouriteDriver = stringPreferencesKey("favourite_driver")
    val favouriteConstructor = stringPreferencesKey("favourite_constructor")
    val refreshFailed = booleanPreferencesKey("refresh_failed")
    val refreshError = stringPreferencesKey("refresh_error")
    val season = stringPreferencesKey("season")
    val use24Hour = booleanPreferencesKey("use_24_hour")
    val teamAccent = booleanPreferencesKey("team_accent")
    val reminders = booleanPreferencesKey("reminders")
    val remindedStart = longPreferencesKey("reminded_start")
}

data class WidgetSnapshot(
    val races: List<Race>,
    val driverStandings: List<DriverStanding>,
    val constructorStandings: List<ConstructorStanding>,
    val lastRace: Race?,
    val qualifyingRace: Race?,
    val weather: WeatherResponse?,
    val updatedAt: Instant?,
    val favouriteDriverId: String?,
    val favouriteConstructorId: String?,
    val refreshFailed: Boolean,
    val refreshError: String? = null,
    val standingsSeason: String? = null,
    val seasonRaces: List<Race> = emptyList(),
    val use24Hour: Boolean = true,
    val teamAccent: Boolean = false,
    val reminders: Boolean = false,
    val remindedStart: Instant? = null
) {
    /** API races, or the bundled seed while none are published. */
    val calendar: List<Race>
        get() = races.ifEmpty { bundledCalendar }

    /** Whole season for the calendar screen. */
    val season: List<Race>
        get() = calendarSeason(seasonRaces)

    val hasCache: Boolean
        get() = updatedAt != null || races.isNotEmpty() || driverStandings.isNotEmpty() ||
            constructorStandings.isNotEmpty() || lastRace != null ||
            qualifyingRace != null || weather != null
}

/** A 404 means "not published yet" (off-season), not a failure. */
internal suspend fun attempt(failures: MutableList<Exception>, fetch: suspend () -> String): String? =
    try {
        fetch()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if ((e as? HttpException)?.code != 404) failures += e
        null
    }

/**
 * The API's next race, plus the rest of the cached season from yesterday on, so a stale "next race"
 * (offline after a weekend) rolls on to the following one instead of looking like the season ended.
 */
internal fun upcomingRaces(next: List<Race>, season: List<Race>, today: LocalDate): List<Race> {
    val from = today.minusDays(1).toString()
    return (next + season.filter { it.date >= from }).distinctBy { it.season to it.round }
}

/** The cached season, unless it is older than the bundled calendar (last year's, kept over new year). */
internal fun calendarSeason(cached: List<Race>): List<Race> =
    if ((cached.firstOrNull()?.season ?: "") < bundledCalendar.first().season) bundledCalendar else cached

internal fun roundResultsOf(raw: String): List<RaceResult> =
    runCatching { Json { ignoreUnknownKeys = true }.decodeFromString<F1Response>(raw) }.getOrNull()
        ?.mrData?.raceTable?.races?.firstOrNull()?.results.orEmpty()

/** Only when the API answered with nothing and there is nothing cached to keep. */
internal fun needsPreviousSeason(current: F1Response?, cached: String?): Boolean =
    cached == null && current != null && !hasStandings(current)

internal fun hasStandings(response: F1Response): Boolean =
    response.mrData.standingsTable?.standingsLists.orEmpty()
        .any { it.driverStandings.isNotEmpty() || it.constructorStandings.isNotEmpty() }

class Repository(
    context: Context,
    private val api: JolpicaApi = JolpicaApi()
) {
    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }

    // Each source stands alone: one failure never discards what the others returned.
    suspend fun refresh() {
        val failures = mutableListOf<Exception>()
        suspend fun source(fetch: suspend () -> String): Pair<String, F1Response>? {
            val raw = attempt(failures, fetch)
            delay(300)
            if (raw == null) return null
            val decoded = decode(raw)
            if (decoded == null) failures += IOException("Unreadable Jolpica response")
            return decoded?.let { raw to it }
        }
        val races = source(api::fetchRaces)
        val season = source { api.fetchSeason(LocalDate.now().year) }
        // Before round 1 there are no standings; a new install starts with last season's final ones.
        val cached = prefs()
        val previous = (LocalDate.now().year - 1).toString()
        suspend fun standings(
            key: Preferences.Key<String>,
            fetch: suspend (String) -> String
        ): Pair<String, F1Response>? {
            val current = source { fetch("current") }
            return if (needsPreviousSeason(current?.second, cached[key])) source { fetch(previous) } else current
        }
        val driverStandings = standings(CacheKeys.driverStandings) { api.fetchDriverStandings(it) }
        val constructorStandings = standings(CacheKeys.constructorStandings) { api.fetchConstructorStandings(it) }
        val results = source(api::fetchLastResults)
        val qualifying = source(api::fetchNextQualifying)
        val weather = fetchWeatherFor(races?.first ?: prefs()[CacheKeys.races])

        appContext.cacheDataStore.edit { prefs ->
            races?.let { prefs[CacheKeys.races] = it.first }
            season?.takeIf { !it.second.mrData.raceTable?.races.isNullOrEmpty() }
                ?.let { prefs[CacheKeys.season] = it.first }
            // Off-season returns empty standings; keep last season's until new ones exist.
            driverStandings?.takeIf { hasStandings(it.second) }
                ?.let { prefs[CacheKeys.driverStandings] = it.first }
            constructorStandings?.takeIf { hasStandings(it.second) }
                ?.let { prefs[CacheKeys.constructorStandings] = it.first }
            results?.takeIf { !it.second.mrData.raceTable?.races.isNullOrEmpty() }
                ?.let { prefs[CacheKeys.results] = it.first }
            qualifying?.let { prefs[CacheKeys.qualifying] = it.first }
            weather?.let { (circuit, raw) ->
                prefs[CacheKeys.weather] = raw
                prefs[CacheKeys.weatherCircuit] = circuit
            }
            if (failures.isEmpty()) {
                prefs[CacheKeys.updatedAt] = System.currentTimeMillis()
                prefs.remove(CacheKeys.refreshFailed)
                prefs.remove(CacheKeys.refreshError)
            }
        }
        // Callers mark the refresh as failed; prefer IOException so it reads as "network".
        (failures.firstOrNull { it is IOException } ?: failures.firstOrNull())?.let { throw it }
    }

    suspend fun markRefreshFailed(network: Boolean = false) {
        appContext.cacheDataStore.edit { prefs ->
            prefs[CacheKeys.refreshFailed] = true
            prefs[CacheKeys.refreshError] = if (network) "network" else "service"
        }
    }

    suspend fun snapshot(): WidgetSnapshot = toSnapshot(prefs())

    /** Emits on every cache or setting change, so open widget sessions and the app stay current. */
    val snapshots: Flow<WidgetSnapshot>
        get() = appContext.cacheDataStore.data.map(::toSnapshot)

    suspend fun setUse24Hour(value: Boolean) {
        appContext.cacheDataStore.edit { it[CacheKeys.use24Hour] = value }
    }

    suspend fun setTeamAccent(value: Boolean) {
        appContext.cacheDataStore.edit { it[CacheKeys.teamAccent] = value }
    }

    suspend fun setReminders(value: Boolean) {
        appContext.cacheDataStore.edit { it[CacheKeys.reminders] = value }
    }

    suspend fun setReminded(start: Instant) {
        appContext.cacheDataStore.edit { it[CacheKeys.remindedStart] = start.toEpochMilli() }
    }

    private fun toSnapshot(prefs: Preferences): WidgetSnapshot {
        use24HourTime = prefs[CacheKeys.use24Hour] ?: true
        val season = decode(prefs[CacheKeys.season])?.mrData?.raceTable?.races.orEmpty()
        val races = upcomingRaces(
            decode(prefs[CacheKeys.races])?.mrData?.raceTable?.races.orEmpty(), season, LocalDate.now()
        )
        // A forecast kept from an earlier circuit must not be shown for the next one.
        val circuit = nextSession(races, Instant.now())?.let { next ->
            races.firstOrNull { race -> scheduleFor(race).any { it == next } }?.circuit?.circuitId
        }
        val weatherMatches = prefs[CacheKeys.weatherCircuit].let { it == null || circuit == null || it == circuit }
        return WidgetSnapshot(
            races = races,
            driverStandings = decode(prefs[CacheKeys.driverStandings])?.mrData?.standingsTable
                ?.standingsLists?.firstOrNull()?.driverStandings.orEmpty(),
            constructorStandings = decode(prefs[CacheKeys.constructorStandings])?.mrData
                ?.standingsTable?.standingsLists?.firstOrNull()?.constructorStandings.orEmpty(),
            lastRace = decode(prefs[CacheKeys.results])?.mrData?.raceTable?.races?.firstOrNull(),
            qualifyingRace = decode(prefs[CacheKeys.qualifying])?.mrData?.raceTable
                ?.races?.firstOrNull(),
            weather = prefs[CacheKeys.weather]?.takeIf { weatherMatches }?.let { raw ->
                runCatching { json.decodeFromString<WeatherResponse>(raw) }.getOrNull()
            },
            updatedAt = prefs[CacheKeys.updatedAt]?.let { Instant.ofEpochMilli(it) },
            favouriteDriverId = prefs[CacheKeys.favouriteDriver],
            favouriteConstructorId = prefs[CacheKeys.favouriteConstructor],
            refreshFailed = prefs[CacheKeys.refreshFailed] ?: false,
            refreshError = prefs[CacheKeys.refreshError],
            standingsSeason = decode(prefs[CacheKeys.driverStandings])?.mrData?.standingsTable?.season,
            seasonRaces = season,
            use24Hour = use24HourTime,
            teamAccent = prefs[CacheKeys.teamAccent] ?: false,
            reminders = prefs[CacheKeys.reminders] ?: false,
            remindedStart = prefs[CacheKeys.remindedStart]?.let { Instant.ofEpochMilli(it) }
        )
    }

    /** Circuit id to raw forecast. */
    private suspend fun fetchWeatherFor(racesJson: String?): Pair<String, String>? {
        val races = decode(racesJson)?.mrData?.raceTable?.races.orEmpty()
        val now = Instant.now()
        val session = nextSession(races, now) ?: return null
        if (session.start.isAfter(now.plus(Duration.ofDays(16)))) return null
        val race = races.firstOrNull { race ->
            scheduleFor(race).any { it.start == session.start && it.type == session.type }
        } ?: return null
        val latitude = race.circuit?.location?.lat ?: return null
        val longitude = race.circuit?.location?.longitude ?: return null
        val id = race.circuit.circuitId
        return runCatching { id to api.fetchWeather(latitude, longitude) }.getOrNull()
    }

    /**
     * Results of a finished round; empty when not published. Throws when it cannot be fetched.
     * shortcut: a cached round is never fetched again, so later penalties are missed.
     */
    suspend fun roundResults(season: String, round: String): List<RaceResult> = withContext(Dispatchers.IO) {
        val file = File(appContext.filesDir, "results_${season}_$round.json")
        if (file.exists()) {
            val cached = roundResultsOf(file.readText())
            if (cached.isNotEmpty()) return@withContext cached
        }
        val raw = try {
            api.fetchResults(season, round)
        } catch (e: HttpException) {
            if (e.code == 404) return@withContext emptyList<RaceResult>() else throw e
        }
        roundResultsOf(raw).also { if (it.isNotEmpty()) file.writeText(raw) }
    }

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
