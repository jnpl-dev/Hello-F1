package com.example.f1widget.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.Text
import com.example.f1widget.data.ConstructorStanding
import com.example.f1widget.data.DriverStanding
import com.example.f1widget.data.QualifyingResult
import com.example.f1widget.data.RaceResult
import com.example.f1widget.data.Repository
import com.example.f1widget.domain.SessionWeather
import com.example.f1widget.domain.formatTimeRemaining
import com.example.f1widget.domain.nextSession
import com.example.f1widget.domain.weatherAt
import com.example.f1widget.domain.weatherDescription
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class F1Widget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = Repository(context)
        val races = repository.races()
        val lastUpdated = repository.lastUpdated()
        val now = Instant.now()
        val session = nextSession(races, now)
        val weather = session?.let { weatherAt(repository.weather(), it.start) }
        val allDrivers = repository.driverStandings()
        val allConstructors = repository.constructorStandings()
        val lastRace = repository.lastRace()
        val podium = lastRace?.results.orEmpty()
            .sortedBy { it.position.toIntOrNull() ?: Int.MAX_VALUE }
            .take(3)
        val qualifyingRace = repository.nextQualifyingRace()
        val qualifyingGrid = qualifyingRace?.qualifyingResults.orEmpty()
            .sortedBy { it.position.toIntOrNull() ?: Int.MAX_VALUE }
            .take(10)
        val drivers = allDrivers.take(5)
        val constructors = allConstructors.take(5)
        val favDriverId = repository.favouriteDriverId()
        val favConstructorId = repository.favouriteConstructorId()
        val favDriver = allDrivers.firstOrNull { it.driver.driverId == favDriverId }
        val favConstructor =
            allConstructors.firstOrNull { it.constructor.constructorId == favConstructorId }
        val hasCache = lastUpdated != null || races.isNotEmpty() ||
            allDrivers.isNotEmpty() || allConstructors.isNotEmpty()

        provideContent {
            Column(GlanceModifier.fillMaxSize().padding(12.dp)) {
                if (session != null) {
                    Text(session.grandPrixName)
                    Text(session.type.label)
                    Text(formatLocalTime(session.start))
                    val remaining = formatTimeRemaining(lastUpdated ?: now, session.start)
                    if (remaining != null) {
                        Text(remaining)
                    }
                } else if (hasCache) {
                    Text("Off-season")
                } else {
                    Text("No data yet")
                    Text("Open app and tap Refresh now")
                }

                if (lastUpdated != null) {
                    Text(formatUpdatedTime(lastUpdated))
                }

                if (weather != null) {
                    weatherSummary(weather)?.let {
                        Text("Weather — $it")
                        Text("Weather data by Open-Meteo.com")
                    }
                }

                if (qualifyingGrid.isNotEmpty()) {
                    Text("Qualifying — ${qualifyingRace?.raceName}")
                    qualifyingGrid.forEach { Text(qualifyingRow(it)) }
                }

                if (podium.isNotEmpty()) {
                    Text("Podium — ${lastRace?.raceName}")
                    podium.forEach { Text(podiumRow(it)) }
                }

                if (favDriver != null) {
                    Text("Favourite driver")
                    Text(driverWithGap(favDriver, allDrivers.firstOrNull()?.points))
                }

                if (favConstructor != null) {
                    Text("Favourite team")
                    Text(constructorWithGap(favConstructor, allConstructors.firstOrNull()?.points))
                }

                if (drivers.isNotEmpty()) {
                    Text("Drivers")
                    drivers.forEach { Text(driverRow(it)) }
                }

                if (constructors.isNotEmpty()) {
                    Text("Teams")
                    constructors.forEach { Text(constructorRow(it)) }
                }
            }
        }
    }
}

private fun formatLocalTime(instant: Instant): String =
    DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale.getDefault())
        .format(instant.atZone(ZoneId.systemDefault()))

private fun formatUpdatedTime(instant: Instant): String =
    DateTimeFormatter.ofPattern("'Updated' d MMM, HH:mm", Locale.getDefault())
        .format(instant.atZone(ZoneId.systemDefault()))

private fun driverRow(standing: DriverStanding): String {
    val position = standing.position ?: standing.positionText
    return "$position. ${standing.driver.givenName} ${standing.driver.familyName} — ${standing.points} pts"
}

private fun constructorRow(standing: ConstructorStanding): String {
    val position = standing.position ?: standing.positionText
    return "$position. ${standing.constructor.name} — ${standing.points} pts"
}

private fun weatherSummary(weather: SessionWeather): String? {
    val parts = mutableListOf<String>()
    weatherDescription(weather.weatherCode)?.let { parts += it }
    weather.temperatureC?.let { parts += "${formatNumber(it)}°C" }
    weather.precipitationProbability?.let { parts += "${formatNumber(it)}% rain" }
    return if (parts.isEmpty()) null else parts.joinToString(", ")
}

private fun qualifyingRow(result: QualifyingResult): String =
    "${result.position}. ${result.driver.givenName} ${result.driver.familyName} — ${result.constructor.name}"

private fun podiumRow(result: RaceResult): String =
    "${result.position}. ${result.driver.givenName} ${result.driver.familyName} — ${result.constructor.name}"

private fun driverWithGap(standing: DriverStanding, leaderPoints: String?): String {
    val base = driverRow(standing)
    val suffix = gapSuffix(leaderPoints, standing.points)
    return if (suffix != null) "$base ($suffix)" else base
}

private fun constructorWithGap(standing: ConstructorStanding, leaderPoints: String?): String {
    val base = constructorRow(standing)
    val suffix = gapSuffix(leaderPoints, standing.points)
    return if (suffix != null) "$base ($suffix)" else base
}

private fun gapSuffix(leaderPoints: String?, points: String): String? {
    val leader = leaderPoints?.toDoubleOrNull() ?: return null
    val own = points.toDoubleOrNull() ?: return null
    val gap = leader - own
    return if (gap <= 0.0) "leader" else "gap ${formatNumber(gap)}"
}

private fun formatNumber(value: Double): String =
    BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
