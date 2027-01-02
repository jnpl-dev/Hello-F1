package com.example.f1widget.domain

import com.example.f1widget.data.WeatherResponse
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

data class SessionWeather(
    val temperatureC: Double? = null,
    val precipitationProbability: Double? = null,
    val weatherCode: Int? = null
)

data class DayWeather(
    val temperatureC: Double? = null,
    val precipitationProbability: Double? = null,
    val weatherCode: Int? = null
)

enum class WeatherIcon { SUN, CLOUD, RAIN }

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

fun dailyWeather(response: WeatherResponse?, date: LocalDate): DayWeather? {
    val hourly = response?.hourly ?: return null
    val prefix = date.toString()
    var temperature: Double? = null
    var precipitation: Double? = null
    var code: Int? = null
    var middayCode: Int? = null
    for (index in hourly.time.indices) {
        val time = hourly.time[index] ?: continue
        if (!time.startsWith(prefix)) continue
        val temp = hourly.temperature2m.getOrNull(index)
        val rain = hourly.precipitationProbability.getOrNull(index)
        val weatherCode = hourly.weatherCode.getOrNull(index)
        if (temp != null) temperature = maxOf(temperature ?: temp, temp)
        if (rain != null) precipitation = maxOf(precipitation ?: rain, rain)
        if (weatherCode != null) {
            if (time.endsWith("T12:00")) middayCode = weatherCode
            if (code == null) code = weatherCode
        }
    }
    if (temperature == null && precipitation == null && code == null) return null
    return DayWeather(temperature, precipitation, middayCode ?: code)
}

fun weatherIcon(code: Int?): WeatherIcon = when (code) {
    null -> WeatherIcon.CLOUD
    0, 1 -> WeatherIcon.SUN
    51, 53, 55, 56, 57,
    61, 63, 65, 66, 67,
    71, 73, 75, 77,
    80, 81, 82, 85, 86,
    95, 96, 99 -> WeatherIcon.RAIN
    else -> WeatherIcon.CLOUD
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
