package com.example.f1widget.widget

import com.example.f1widget.data.Constructor
import com.example.f1widget.data.ConstructorStanding
import com.example.f1widget.data.Driver
import com.example.f1widget.data.DriverStanding
import com.example.f1widget.data.QualifyingResult
import com.example.f1widget.data.Race
import com.example.f1widget.data.RaceResult
import com.example.f1widget.data.RaceTime
import com.example.f1widget.data.Circuit
import com.example.f1widget.data.Location
import com.example.f1widget.data.Session
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetDataTest {

    private val redBull = Constructor(constructorId = "red_bull", name = "Red Bull")
    private val ferrari = Constructor(constructorId = "ferrari", name = "Ferrari")
    private val max = Driver(driverId = "ver", code = "VER", givenName = "Max", familyName = "Verstappen")
    private val charles = Driver(driverId = "lec", code = "LEC", givenName = "Charles", familyName = "Leclerc")

    @Test
    fun timetableDashesUnknownSessions() {
        val rows = timetable(null)
        assertEquals(5, rows.size)
        assertEquals(true, rows.all { it.second == null })
    }

    @Test
    fun winsAreSingularForOne() {
        assertEquals("1 win", com.example.f1widget.domain.winsText("1"))
        assertEquals("0 wins", com.example.f1widget.domain.winsText("0"))
    }

    @Test
    fun currentConstructorIsTheLastOne() {
        val standing = DriverStanding(positionText = "1", points = "0", wins = "0", driver = max, constructors = listOf(ferrari, redBull))
        assertEquals("red_bull", standing.currentConstructor?.constructorId)
        assertEquals(emptyList<DriverStanding>(), teamDrivers(listOf(standing), "ferrari"))
    }

    @Test
    fun rankLabelFormatsNumericPositions() {
        assertEquals("P1", rankLabel("1"))
        assertEquals("P12", rankLabel("12"))
        assertEquals("DSQ", rankLabel("dsq"))
        assertEquals("—", rankLabel(" "))
    }

    @Test
    fun sortsPodiumAndGridByPosition() {
        val race = race(
            results = listOf(
                result("3", charles),
                result("1", max),
                result("2", Driver(driverId = "pia", givenName = "Oscar", familyName = "Piastri"))
            ),
            qualifyingResults = listOf(
                QualifyingResult(position = "2", driver = charles, constructor = ferrari),
                QualifyingResult(position = "1", driver = max, constructor = redBull)
            )
        )
        val podium = podiumResults(race)
        assertEquals(listOf("1", "2", "3"), podium.map { it.position })
        assertEquals("Verstappen", podium.first().driver.familyName)
        val grid = gridResults(race)
        assertEquals(listOf("1", "2"), grid.map { it.position })
        assertEquals("Verstappen", grid.first().driver.familyName)
    }

    @Test
    fun findsTeamDrivers() {
        val standings = listOf(
            DriverStanding(position = "1", positionText = "1", points = "442", wins = "8", driver = max, constructors = listOf(redBull)),
            DriverStanding(position = "5", positionText = "5", points = "283", wins = "2", driver = charles, constructors = listOf(ferrari))
        )
        assertEquals(listOf("ver"), teamDrivers(standings, "red_bull").map { it.driver.driverId })
        assertEquals(emptyList<String>(), teamDrivers(standings, "mclaren").map { it.driver.driverId })
    }

    @Test
    fun weekendDatesAreDistinctAndCappedAtThree() {
        val weekend = race(
            firstPractice = Session(date = "2027-03-05", time = "12:30:00Z"),
            secondPractice = Session(date = "2027-03-05", time = "16:00:00Z"),
            thirdPractice = Session(date = "2027-03-06", time = "12:30:00Z"),
            qualifyingSession = Session(date = "2027-03-06", time = "16:00:00Z"),
            raceDate = "2027-03-07",
            raceTime = "15:00:00Z"
        )
        assertEquals(
            listOf(LocalDate.parse("2027-03-05"), LocalDate.parse("2027-03-06"), LocalDate.parse("2027-03-07")),
            raceWeekendDates(weekend)
        )
        assertEquals(LocalDate.parse("2027-03-07"), raceDayDate(weekend))
        assertEquals("SUN", weekdayLabel(raceDayDate(weekend)))
    }

    @Test
    fun nextRaceSessionFindsSessionAndRace() {
        val past = race(raceDate = "2027-02-28", raceTime = "15:00:00Z")
        val upcoming = race(
            firstPractice = Session(date = "2027-03-05", time = "12:30:00Z"),
            qualifyingSession = Session(date = "2027-03-06", time = "16:00:00Z"),
            raceDate = "2027-03-07",
            raceTime = "15:00:00Z"
        )
        val next = nextRaceSession(listOf(past, upcoming), Instant.parse("2027-03-06T10:00:00Z"))
        assertEquals("2027-03-06T16:00:00Z", next?.session?.start.toString())
        assertEquals("Test Grand Prix", next?.race?.raceName)
        assertNull(nextRaceSession(listOf(past), Instant.parse("2027-03-06T10:00:00Z")))
    }

    private fun race(
        firstPractice: Session? = null,
        secondPractice: Session? = null,
        thirdPractice: Session? = null,
        qualifyingSession: Session? = null,
        raceDate: String = "2027-03-07",
        raceTime: String? = "15:00:00Z",
        results: List<RaceResult> = emptyList(),
        qualifyingResults: List<QualifyingResult> = emptyList()
    ): Race = Race(
        season = "2027",
        round = "1",
        raceName = "Test Grand Prix",
        circuit = Circuit(
            circuitId = "test",
            circuitName = "Test Circuit",
            location = Location(locality = "Testville", country = "Testland")
        ),
        date = raceDate,
        time = raceTime,
        firstPractice = firstPractice,
        secondPractice = secondPractice,
        thirdPractice = thirdPractice,
        qualifying = qualifyingSession,
        results = results,
        qualifyingResults = qualifyingResults
    )
}

private fun result(position: String, driver: Driver): RaceResult = RaceResult(
    position = position,
    points = "0",
    driver = driver,
    constructor = Constructor(constructorId = "team", name = "Team"),
    time = RaceTime(time = "1:00:00.000")
)
