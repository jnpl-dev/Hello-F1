package com.example.f1widget.domain

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormattingTest {

    @Test
    fun shortensGrandPrixNames() {
        assertEquals("Abu Dhabi GP", shortRaceName("Abu Dhabi Grand Prix"))
        assertEquals("Monaco GP", shortRaceName("Monaco Grand Prix"))
        assertEquals("Race", shortRaceName("Race"))
    }

    @Test
    fun formatsCountdownUnits() {
        val now = Instant.parse("2027-03-05T10:00:00Z")
        assertEquals("2d 4h", formatCountdown(now, Instant.parse("2027-03-07T14:30:00Z")))
        assertEquals("5h 30m", formatCountdown(now, Instant.parse("2027-03-05T15:30:00Z")))
        assertEquals("45m", formatCountdown(now, Instant.parse("2027-03-05T10:45:00Z")))
        assertEquals("<1m", formatCountdown(now, Instant.parse("2027-03-05T10:00:30Z")))
        assertNull(formatCountdown(now, Instant.parse("2027-03-05T09:59:59Z")))
        assertNull(formatCountdown(now, now))
    }

    @Test
    fun formatsTemperatureAndPercent() {
        assertEquals("18°", formatTemperature(18.2))
        assertEquals("19°", formatTemperature(18.6))
        assertEquals("60%", formatPercent(60.0))
        assertEquals("0%", formatPercent(0.0))
    }

}
