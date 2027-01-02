package com.example.f1widget.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class UpcomingRacesTest {
    private fun race(round: String, date: String) =
        Race(season = "2027", round = round, raceName = "R$round", date = date, time = "14:00:00Z")

    @Test
    fun staleNextRaceRollsOnToTheFollowingOne() {
        val season = listOf(race("1", "2027-03-14"), race("2", "2027-03-21"), race("3", "2027-04-04"))
        val result = upcomingRaces(listOf(race("2", "2027-03-21")), season, LocalDate.parse("2027-03-23"))
        assertEquals(listOf("2", "3"), result.map { it.round })
    }

    @Test
    fun finishedSeasonAddsNothing() {
        val season = listOf(race("1", "2027-03-14"))
        assertEquals(emptyList<Race>(), upcomingRaces(emptyList(), season, LocalDate.parse("2027-12-31")))
    }
}
