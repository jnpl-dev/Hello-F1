package com.example.f1widget.data

import com.example.f1widget.domain.SessionType
import com.example.f1widget.domain.nextSession
import com.example.f1widget.widget.timetable
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/** A sprint weekend followed by a normal one, walked through from Friday to Monday. */
class RaceWeekTest {
    private val sprintRound = Race(
        season = "2027", round = "2", raceName = "Sprint Grand Prix",
        date = "2027-03-21", time = "14:00:00Z",
        firstPractice = Session("2027-03-19", "10:00:00Z"),
        sprintQualifying = Session("2027-03-19", "14:00:00Z"),
        sprint = Session("2027-03-20", "10:00:00Z"),
        qualifying = Session("2027-03-20", "14:00:00Z")
    )
    private val following = Race(
        season = "2027", round = "3", raceName = "Next Grand Prix",
        date = "2027-04-04", time = "14:00:00Z"
    )

    private fun at(time: String): Pair<String, SessionType>? =
        nextSession(listOf(sprintRound, following), Instant.parse(time))?.let { it.grandPrixName to it.type }

    @Test
    fun countdownMovesThroughTheWeekend() {
        assertEquals("Sprint Grand Prix" to SessionType.FIRST_PRACTICE, at("2027-03-18T00:00:00Z"))
        assertEquals("Sprint Grand Prix" to SessionType.SPRINT, at("2027-03-19T15:00:00Z"))
        assertEquals("Sprint Grand Prix" to SessionType.RACE, at("2027-03-20T15:00:00Z"))
        // The race stays up while it runs, then the next weekend takes over.
        assertEquals("Sprint Grand Prix" to SessionType.RACE, at("2027-03-21T15:00:00Z"))
        assertEquals("Next Grand Prix" to SessionType.RACE, at("2027-03-21T17:00:00Z"))
    }

    @Test
    fun sprintWeekendTimetableHasFiveRows() {
        assertEquals(
            listOf(
                SessionType.FIRST_PRACTICE, SessionType.SPRINT_QUALIFYING, SessionType.SPRINT,
                SessionType.QUALIFYING, SessionType.RACE
            ),
            timetable(sprintRound).map { it.first }
        )
    }

    @Test
    fun calendarPrefersRealDataButNotLastYears() {
        val lastYear = listOf(Race(season = "2026", round = "1", raceName = "Old", date = "2026-03-08"))
        assertEquals("2027", calendarSeason(lastYear).first().season)
        assertEquals("2027", calendarSeason(emptyList()).first().season)
        assertEquals(listOf(sprintRound), calendarSeason(listOf(sprintRound)))
        assertEquals(emptyList<Race>(), upcomingRaces(emptyList(), lastYear, LocalDate.parse("2027-01-02")))
    }
}
