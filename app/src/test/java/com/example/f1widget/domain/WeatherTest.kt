package com.example.f1widget.domain

import com.example.f1widget.data.WeatherResponse
import java.time.Instant
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun parse(text: String): WeatherResponse = json.decodeFromString(text)

    @Test
    fun matchesUtcHourAndUsesValuesAtThatIndex() {
        val response = parse(
            """
            {"hourly":{
              "time":["2027-03-06T04:00","2027-03-07T04:00","2027-03-08T04:00"],
              "temperature_2m":[12.5,18.2,20.0],
              "precipitation_probability":[5,20,10],
              "weather_code":[0,2,61]
            }}
            """.trimIndent()
        )

        val weather = weatherAt(response, Instant.parse("2027-03-07T04:00:00Z"))
        assertEquals(18.2, weather?.temperatureC)
        assertEquals(20.0, weather?.precipitationProbability)
        assertEquals(2, weather?.weatherCode)

        val withMinutes = weatherAt(response, Instant.parse("2027-03-07T04:45:00Z"))
        assertEquals(18.2, withMinutes?.temperatureC)
    }

    @Test
    fun missingHourAndNullValuesReturnNull() {
        val response = parse(
            """
            {"hourly":{
              "time":["2027-03-07T04:00","2027-03-07T05:00"],
              "temperature_2m":[18.2,null],
              "precipitation_probability":[null],
              "weather_code":[2,null]
            }}
            """.trimIndent()
        )

        assertNull(weatherAt(response, Instant.parse("2027-03-07T06:00:00Z")))
        assertNull(weatherAt(response, Instant.parse("2027-03-07T05:00:00Z")))
        assertNull(weatherAt(parse("""{"hourly":{"time":["2027-03-07T04:00"],"temperature_2m":[10],"precipitation_probability":[10],"weather_code":[0]}}"""), Instant.parse("2027-03-08T04:00:00Z")))
        assertNull(weatherAt(parse("""{"hourly":null}"""), Instant.parse("2027-03-07T04:00:00Z")))
        assertNull(weatherAt(null, Instant.parse("2027-03-07T04:00:00Z")))
    }

    @Test
    fun mapsWeatherCodeDescriptions() {
        assertEquals("Clear sky", weatherDescription(0))
        assertEquals("Partly cloudy", weatherDescription(2))
        assertEquals("Rain", weatherDescription(63))
        assertEquals("Thunderstorm with hail", weatherDescription(99))
        assertNull(weatherDescription(42))
        assertNull(weatherDescription(null))
    }
}
