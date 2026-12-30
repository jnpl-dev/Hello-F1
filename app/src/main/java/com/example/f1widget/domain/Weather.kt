package com.example.f1widget.domain

import com.example.f1widget.data.WeatherResponse
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

data class SessionWeather(
    val temperatureC: Double? = null,
    val precipitationProbability: Double? = null,
    val weatherCode: Int? = null
)

private val hourlyFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:00").withZone(ZoneOffset.UTC)

fun weatherAt(response: WeatherResponse?, start: Instant): SessionWeather? {
    val hourly = response?.hourly ?: return null
    val target = hourlyFormatter.format(start.truncatedTo(ChronoUnit.HOURS))
    val index = hourly.time.indexOfFirst { it == target }
    if (index < 0) return null

    val temperature = hourly.temperature2m.getOrNull(index)
    val precipitation = hourly.precipitationProbability.getOrNull(index)
    val code = hourly.weatherCode.getOrNull(index)
    if (temperature == null && precipitation == null && code == null) return null

    return SessionWeather(temperature, precipitation, code)
}

fun weatherDescription(code: Int?): String? = when (code) {
    0 -> "Clear sky"
    1 -> "Mainly clear"
    2 -> "Partly cloudy"
    3 -> "Overcast"
    45, 48 -> "Fog"
    51, 53, 55 -> "Drizzle"
    56, 57 -> "Freezing drizzle"
    61, 63, 65 -> "Rain"
    66, 67 -> "Freezing rain"
    71, 73, 75, 77 -> "Snow"
    80, 81, 82 -> "Rain showers"
    85, 86 -> "Snow showers"
    95 -> "Thunderstorm"
    96, 99 -> "Thunderstorm with hail"
    else -> null
}
