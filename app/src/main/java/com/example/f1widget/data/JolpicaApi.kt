package com.example.f1widget.data

import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

private const val BASE_URL = "https://api.jolpi.ca/ergast/f1/"
private const val WEATHER_BASE_URL = "https://api.open-meteo.com/v1/forecast"
private const val USER_AGENT = "F1Widget/1.0"

class HttpException(val code: Int, message: String) : IOException(message)

class JolpicaApi(
    private val client: OkHttpClient = OkHttpClient(),
    private val baseUrl: String = BASE_URL
) {
    suspend fun fetchSeason(year: Int): String = fetch("$year.json")

    suspend fun fetchRaces(): String = fetch("current/next.json")

    suspend fun fetchDriverStandings(season: String = "current"): String = fetch("$season/driverstandings.json")

    suspend fun fetchConstructorStandings(season: String = "current"): String =
        fetch("$season/constructorstandings.json")

    suspend fun fetchLastResults(): String = fetch("current/last/results.json")

    suspend fun fetchResults(season: String, round: String): String = fetch("$season/$round/results.json")

    suspend fun fetchNextQualifying(): String = fetch("current/next/qualifying.json")

    suspend fun fetchWeather(latitude: String, longitude: String): String =
        withContext(Dispatchers.IO) {
            val url = "$WEATHER_BASE_URL?latitude=$latitude&longitude=$longitude" +
                "&hourly=temperature_2m,precipitation_probability,weather_code" +
                "&timezone=GMT&forecast_days=16"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Open-Meteo request failed: HTTP ${response.code}")
                }
                response.body.string()
            }
        }

    private suspend fun fetch(path: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(baseUrl + path)
            .header("User-Agent", USER_AGENT)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw HttpException(response.code, "Jolpica request failed: HTTP ${response.code} for $path")
            }
            response.body.string()
        }
    }
}
