package com.example.f1widget.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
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

private val NightBackground = ColorProvider(Color(0xFF15151E))
private val NightText = ColorProvider(Color(0xFFFFFFFF))
private val NightMuted = ColorProvider(Color(0xFFA0A0AD))
private val NightAccent = ColorProvider(Color(0xFFFF3B30))

private val TitleStyle = TextStyle(
    color = NightText,
    fontSize = 18.sp,
    fontWeight = FontWeight.Bold
)
private val CountdownStyle = TextStyle(
    color = NightAccent,
    fontSize = 28.sp,
    fontWeight = FontWeight.Bold
)
private val BodyStyle = TextStyle(color = NightText, fontSize = 13.sp)
private val ValueStyle = TextStyle(
    color = NightText,
    fontSize = 13.sp,
    fontWeight = FontWeight.Bold
)
private val LabelStyle = TextStyle(color = NightMuted, fontSize = 11.sp)
private val SectionStyle = TextStyle(
    color = NightAccent,
    fontSize = 11.sp,
    fontWeight = FontWeight.Bold
)

class F1Widget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = Repository(context)
        val races = repository.races()
        val lastUpdated = repository.lastUpdated()
        val now = Instant.now()
        val session = nextSession(races, now)
        val weather = session?.let { weatherAt(repository.weather(), it.start) }
        val weatherText = weather?.let { weatherSummary(it) }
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
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(NightBackground)
                    .cornerRadius(22.dp)
                    .padding(12.dp)
            ) {
                if (session != null) {
                    AccentTitle(session.grandPrixName)
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        text = session.type.label.uppercase(Locale.getDefault()),
                        style = LabelStyle
                    )
                    val remaining = formatTimeRemaining(lastUpdated ?: now, session.start)
                    if (remaining != null) {
                        Spacer(GlanceModifier.height(4.dp))
                        Text(text = remaining, style = CountdownStyle)
                    }
                    Spacer(GlanceModifier.height(4.dp))
                    Text(text = formatLocalTime(session.start), style = BodyStyle)
                } else if (hasCache) {
                    AccentTitle("Off-season")
                } else {
                    AccentTitle("No data yet")
                    Spacer(GlanceModifier.height(4.dp))
                    Text(text = "Open app and tap Refresh now", style = LabelStyle)
                }

                if (lastUpdated != null) {
                    Spacer(GlanceModifier.height(4.dp))
                    Text(text = formatUpdatedTime(lastUpdated), style = LabelStyle)
                }

                if (weatherText != null) {
                    Spacer(GlanceModifier.height(10.dp))
                    SectionHeader("Weather")
                    Spacer(GlanceModifier.height(4.dp))
                    Text(text = weatherText, style = BodyStyle)
                    Spacer(GlanceModifier.height(4.dp))
                    Text(text = "Weather data by Open-Meteo.com", style = LabelStyle)
                }

                if (qualifyingGrid.isNotEmpty()) {
                    Spacer(GlanceModifier.height(10.dp))
                    SectionHeader("Qualifying — ${qualifyingRace?.raceName}")
                    Spacer(GlanceModifier.height(4.dp))
                    qualifyingGrid.forEachIndexed { index, result ->
                        if (index > 0) Spacer(GlanceModifier.height(4.dp))
                        Text(text = qualifyingRow(result), style = BodyStyle)
                    }
                }

                if (podium.isNotEmpty()) {
                    Spacer(GlanceModifier.height(10.dp))
                    SectionHeader("Podium — ${lastRace?.raceName}")
                    Spacer(GlanceModifier.height(4.dp))
                    podium.forEachIndexed { index, result ->
                        if (index > 0) Spacer(GlanceModifier.height(4.dp))
                        Text(text = podiumRow(result), style = BodyStyle)
                    }
                }

                if (favDriver != null) {
                    Spacer(GlanceModifier.height(10.dp))
                    SectionHeader("Favourite driver")
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        text = driverWithGap(favDriver, allDrivers.firstOrNull()?.points),
                        style = BodyStyle
                    )
                }

                if (favConstructor != null) {
                    Spacer(GlanceModifier.height(10.dp))
                    SectionHeader("Favourite team")
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        text = constructorWithGap(
                            favConstructor,
                            allConstructors.firstOrNull()?.points
                        ),
                        style = BodyStyle
                    )
                }

                if (drivers.isNotEmpty()) {
                    Spacer(GlanceModifier.height(10.dp))
                    SectionHeader("Drivers")
                    Spacer(GlanceModifier.height(4.dp))
                    drivers.forEachIndexed { index, standing ->
                        if (index > 0) Spacer(GlanceModifier.height(4.dp))
                        StatRow(driverListLeft(standing), standing.points)
                    }
                }

                if (constructors.isNotEmpty()) {
                    Spacer(GlanceModifier.height(10.dp))
                    SectionHeader("Teams")
                    Spacer(GlanceModifier.height(4.dp))
                    constructors.forEachIndexed { index, standing ->
                        if (index > 0) Spacer(GlanceModifier.height(4.dp))
                        StatRow(constructorListLeft(standing), standing.points)
                    }
                }
            }
        }
    }
}

@Composable
private fun AccentTitle(text: String) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier
                .width(3.dp)
                .height(20.dp)
                .background(NightAccent)
        ) {}
        Spacer(GlanceModifier.width(8.dp))
        Text(
            text = text,
            modifier = GlanceModifier.defaultWeight(),
            style = TitleStyle
        )
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text.uppercase(Locale.getDefault()),
        style = SectionStyle
    )
}

@Composable
private fun StatRow(left: String, right: String) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = left,
            modifier = GlanceModifier.defaultWeight(),
            style = BodyStyle,
            maxLines = 1
        )
        Text(text = right, style = ValueStyle)
    }
}

private fun formatLocalTime(instant: Instant): String =
    DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale.getDefault())
        .format(instant.atZone(ZoneId.systemDefault()))

private fun formatUpdatedTime(instant: Instant): String =
    DateTimeFormatter.ofPattern("'Updated' d MMM, HH:mm", Locale.getDefault())
        .format(instant.atZone(ZoneId.systemDefault()))

private fun driverListLeft(standing: DriverStanding): String {
    val position = standing.position ?: standing.positionText
    return "$position. ${standing.driver.givenName} ${standing.driver.familyName}"
}

private fun constructorListLeft(standing: ConstructorStanding): String {
    val position = standing.position ?: standing.positionText
    return "$position. ${standing.constructor.name}"
}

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
