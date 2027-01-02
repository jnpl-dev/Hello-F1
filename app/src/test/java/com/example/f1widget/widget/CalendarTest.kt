package com.example.f1widget.widget

import com.example.f1widget.data.bundledCalendar
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalendarTest {

    @Test
    fun seedHasEveryRoundInDateOrder() {
        assertEquals((1..24).map(Int::toString), bundledCalendar.map { it.round })
        assertEquals(bundledCalendar.map { it.date }.sorted(), bundledCalendar.map { it.date })
    }

    @Test
    fun countsDownToTheWeekend() {
        val today = LocalDate.parse("2027-01-02")
        val bahrain = nextWeekend(bundledCalendar, today)!!
        assertEquals("Bahrain Grand Prix", bahrain.raceName)
        assertEquals("in 69 days", weekendCountdown(bahrain, today))
        assertEquals("this weekend", weekendCountdown(bahrain, LocalDate.parse("2027-03-13")))
        assertEquals("12 Mar - 14 Mar", weekendDates(bahrain))
        assertEquals("2", nextWeekend(bundledCalendar, LocalDate.parse("2027-03-15"))?.round)
        assertNull(nextWeekend(bundledCalendar, LocalDate.parse("2027-12-13")))
    }
}
