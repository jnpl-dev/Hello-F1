package com.example.f1widget.data

import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

private const val BASE_URL = "https://api.jolpi.ca/ergast/f1/"
private const val USER_AGENT = "F1Widget/1.0"

class JolpicaApi(
    private val client: OkHttpClient = OkHttpClient(),
    private val baseUrl: String = BASE_URL
) {
    suspend fun fetchRaces(): String = fetch("current/next.json")

    suspend fun fetchDriverStandings(): String = fetch("current/driverstandings.json")

    suspend fun fetchConstructorStandings(): String = fetch("current/constructorstandings.json")

    suspend fun fetchLastResults(): String = fetch("current/last/results.json")

    suspend fun fetchNextQualifying(): String = fetch("current/next/qualifying.json")

    private suspend fun fetch(path: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(baseUrl + path)
            .header("User-Agent", USER_AGENT)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Jolpica request failed: HTTP ${response.code} for $path")
            }
            response.body.string()
        }
    }
}
