package com.example.f1widget.domain

import com.example.f1widget.data.F1Response
import com.example.f1widget.data.Race
import java.time.Instant
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScheduleTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun races(): List<Race> =
        json.decodeFromString<F1Response>(
            checkNotNull(javaClass.classLoader?.getResource("races.json")).readText()
        ).mrData.raceTable!!.races

    private fun race(round: String): Race = races().first { it.round == round }

    private fun instant(text: String): Instant = Instant.parse(text)

    @Test
    fun normalWeekendOrdersSessionsAndPicksNext() {
        val race = race("1")
        val sessions = scheduleFor(race)

        assertEquals(
            listOf(
                SessionType.FIRST_PRACTICE,
                SessionType.SECOND_PRACTICE,
                SessionType.THIRD_PRACTICE,
                SessionType.QUALIFYING,
                SessionType.RACE
            ),
            sessions.map { it.type }
        )
        assertEquals("Australian Grand Prix", sessions[0].grandPrixName)

        val beforeWeekend = nextSession(listOf(race), instant("2026-03-05T00:00:00Z"))
        assertEquals(SessionType.FIRST_PRACTICE, beforeWeekend?.type)
        assertEquals(instant("2026-03-06T01:30:00Z"), beforeWeekend?.start)
        assertEquals("Australian Grand Prix", beforeWeekend?.grandPrixName)

        val exactStart = nextSession(listOf(race), instant("2026-03-06T01:30:00Z"))
        assertEquals(SessionType.SECOND_PRACTICE, exactStart?.type)
        assertEquals(instant("2026-03-06T05:00:00Z"), exactStart?.start)

        val afterQualifying = nextSession(listOf(race), instant("2026-03-07T05:00:01Z"))
        assertEquals(SessionType.RACE, afterQualifying?.type)
        assertEquals(instant("2026-03-08T04:00:00Z"), afterQualifying?.start)

        val raceStarted = nextSession(listOf(race), instant("2026-03-08T04:00:00Z"))
        assertEquals(SessionType.RACE, raceStarted?.type)
        assertEquals("Race", raceStarted?.type?.label)

        val stillShowingRace = nextSession(listOf(race), instant("2026-03-08T06:59:59Z"))
        assertEquals(SessionType.RACE, stillShowingRace?.type)

        val offSeason = nextSession(listOf(race), instant("2026-03-08T07:00:00Z"))
        assertNull(offSeason)
    }

    @Test
    fun sprintWeekendUsesSprintQualifyingAndSprint() {
        val race = race("2")
        val sessions = scheduleFor(race)

        assertEquals(
            listOf(
                SessionType.FIRST_PRACTICE,
                SessionType.SPRINT_QUALIFYING,
                SessionType.SPRINT,
                SessionType.QUALIFYING,
                SessionType.RACE
            ),
            sessions.map { it.type }
        )
        assertEquals("Chinese Grand Prix", sessions[0].grandPrixName)

        val afterPractice = nextSession(listOf(race), instant("2026-03-13T03:30:00Z"))
        assertEquals(SessionType.SPRINT_QUALIFYING, afterPractice?.type)
        assertEquals(instant("2026-03-13T07:30:00Z"), afterPractice?.start)

        val afterSprintQualifying = nextSession(listOf(race), instant("2026-03-13T07:30:00Z"))
        assertEquals(SessionType.SPRINT, afterSprintQualifying?.type)
        assertEquals(instant("2026-03-14T03:00:00Z"), afterSprintQualifying?.start)

        val afterSprint = nextSession(listOf(race), instant("2026-03-14T03:00:00Z"))
        assertEquals(SessionType.QUALIFYING, afterSprint?.type)
        assertEquals(instant("2026-03-14T07:00:00Z"), afterSprint?.start)

        val afterQualifying = nextSession(listOf(race), instant("2026-03-14T07:00:00Z"))
        assertEquals(SessionType.RACE, afterQualifying?.type)
        assertEquals(instant("2026-03-15T07:00:00Z"), afterQualifying?.start)
    }

    @Test
    fun missingOrBlankTimesAreSkipped() {
        val base = race("1")
        val race = base.copy(
            firstPractice = base.firstPractice?.copy(time = null),
            qualifying = base.qualifying?.copy(time = "  ")
        )

        val sessions = scheduleFor(race)
        assertEquals(
            listOf(
                SessionType.SECOND_PRACTICE,
                SessionType.THIRD_PRACTICE,
                SessionType.RACE
            ),
            sessions.map { it.type }
        )

        val next = nextSession(listOf(race), instant("2026-03-05T00:00:00Z"))
        assertEquals(SessionType.SECOND_PRACTICE, next?.type)
        assertEquals(instant("2026-03-06T05:00:00Z"), next?.start)

        val noRaceTime = base.copy(
            firstPractice = null,
            secondPractice = null,
            thirdPractice = null,
            qualifying = null,
            time = null
        )
        assertEquals(emptyList<ScheduledSession>(), scheduleFor(noRaceTime))
        assertNull(nextSession(listOf(noRaceTime), instant("2026-03-01T00:00:00Z")))
    }

    @Test
    fun emptyRaceListReturnsNoSession() {
        assertNull(nextSession(emptyList(), instant("2026-03-05T00:00:00Z")))
    }

    @Test
    fun timeRemainingFormatsAsOfNow() {
        assertNull(formatTimeRemaining(instant("2026-03-08T04:00:00Z"), instant("2026-03-08T04:00:00Z")))
        assertNull(formatTimeRemaining(instant("2026-03-08T04:00:01Z"), instant("2026-03-08T04:00:00Z")))

        assertEquals(
            "in 2d 4h",
            formatTimeRemaining(instant("2026-03-06T00:00:00Z"), instant("2026-03-08T04:00:00Z"))
        )
        assertEquals(
            "in 3h 30m",
            formatTimeRemaining(instant("2026-03-06T00:00:00Z"), instant("2026-03-06T03:30:00Z"))
        )
        assertEquals(
            "in 45m",
            formatTimeRemaining(instant("2026-03-06T00:00:00Z"), instant("2026-03-06T00:45:00Z"))
        )
        assertEquals(
            "in <1m",
            formatTimeRemaining(instant("2026-03-06T00:00:00Z"), instant("2026-03-06T00:00:30Z"))
        )
    }
}
