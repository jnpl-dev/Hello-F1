package com.example.f1widget.domain

import com.example.f1widget.data.WeatherResponse
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun parse(text: String): WeatherResponse = json.decodeFromString(text)

    @Test
    fun dailyWeatherAggregatesWholeDayAndPrefersMiddayCode() {
        val response = parse(
            """
            {"hourly":{
              "time":["2027-03-07T06:00","2027-03-07T09:00","2027-03-07T12:00","2027-03-07T15:00","2027-03-08T12:00"],
              "temperature_2m":[14.0,18.0,null,16.5,25.0],
              "precipitation_probability":[10.0,20.0,60.0,35.0,5.0],
              "weather_code":[0,1,61,2,0]
            }}
            """.trimIndent()
        )

        val day = dailyWeather(response, java.time.LocalDate.parse("2027-03-07"))
        assertEquals(18.0, day?.temperatureC)
        assertEquals(60.0, day?.precipitationProbability)
        assertEquals(61, day?.weatherCode)
        assertNull(dailyWeather(response, java.time.LocalDate.parse("2027-03-09")))
        assertNull(dailyWeather(null, java.time.LocalDate.parse("2027-03-07")))
    }

    @Test
    fun mapsWeatherIconsFromWmoCodes() {
        assertEquals(WeatherIcon.SUN, weatherIcon(0))
        assertEquals(WeatherIcon.SUN, weatherIcon(1))
        assertEquals(WeatherIcon.CLOUD, weatherIcon(2))
        assertEquals(WeatherIcon.CLOUD, weatherIcon(null))
        assertEquals(WeatherIcon.RAIN, weatherIcon(61))
        assertEquals(WeatherIcon.RAIN, weatherIcon(99))
    }
}
