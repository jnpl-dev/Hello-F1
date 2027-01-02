package com.example.f1widget.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun load(name: String): String =
        checkNotNull(javaClass.classLoader?.getResource(name)) { "Missing fixture $name" }.readText()

    @Test
    fun racesParse() {
        val response = json.decodeFromString<F1Response>(load("races.json"))
        val table = response.mrData.raceTable!!

        assertEquals("2026", table.season)
        assertNull(table.round)
        assertEquals(23, table.races.size)

        val first = table.races[0]
        assertEquals("2026", first.season)
        assertEquals("1", first.round)
        assertEquals("Australian Grand Prix", first.raceName)
        assertEquals("albert_park", first.circuit?.circuitId)
        assertEquals("Albert Park Grand Prix Circuit", first.circuit?.circuitName)
        assertEquals("144.968", first.circuit?.location?.longitude)
        assertEquals("Melbourne", first.circuit?.location?.locality)
        assertEquals("2026-03-08", first.date)
        assertEquals("04:00:00Z", first.time)
        assertEquals("2026-03-06", first.firstPractice?.date)
        assertEquals("01:30:00Z", first.firstPractice?.time)
        assertEquals("2026-03-07", first.qualifying?.date)
        assertNotNull(first.thirdPractice)
        assertNull(first.sprint)
        assertNull(first.sprintQualifying)
        assertNull(first.sprintShootout)

        val sprintRace = table.races.first { it.round == "2" }
        assertEquals("2026-03-14", sprintRace.sprint?.date)
        assertEquals("03:00:00Z", sprintRace.sprint?.time)
        assertEquals("2026-03-13", sprintRace.sprintQualifying?.date)
        assertEquals("07:30:00Z", sprintRace.sprintQualifying?.time)
        assertNull(sprintRace.thirdPractice)
        assertNull(sprintRace.sprintShootout)

        assertTrue(table.races.any { it.round == "17" && it.sprint != null && it.sprintQualifying != null })
        assertTrue(table.races.none { it.sprintShootout != null })
    }

    @Test
    fun racesAllowMissingOptionalFieldsAndEmptyList() {
        val minimal = json.decodeFromString<F1Response>(
            """
            {"MRData":{"RaceTable":{"season":"2026","Races":[
              {"season":"2026","round":"1","raceName":"Test GP",
               "Circuit":{"circuitId":"test","circuitName":"Test Circuit",
                 "Location":{"lat":"0","long":"0","locality":"Testville","country":"Testland"}},
               "date":"2026-01-01"}
            ]}}}
            """.trimIndent()
        )
        val race = minimal.mrData.raceTable!!.races.single()
        assertNull(race.time)
        assertNull(race.firstPractice)
        assertNull(race.qualifying)
        assertNull(race.sprint)
        assertNull(race.url)
        assertNull(race.circuit?.url)

        val empty = json.decodeFromString<F1Response>(
            """
            {"MRData":{"RaceTable":{"season":"2026","Races":[]},
              "StandingsTable":{"season":"2026","StandingsLists":[]}}}
            """.trimIndent()
        )
        assertTrue(empty.mrData.raceTable!!.races.isEmpty())
        assertTrue(empty.mrData.standingsTable!!.standingsLists.isEmpty())
    }

    @Test
    fun driverStandingsParse() {
        val response = json.decodeFromString<F1Response>(load("driverstandings.json"))
        val table = response.mrData.standingsTable!!
        assertEquals("2026", table.season)
        assertEquals("23", table.round)
        assertEquals(1, table.standingsLists.size)

        val standings = table.standingsLists[0].driverStandings
        assertEquals(25, standings.size)

        val first = standings[0]
        assertEquals("1", first.position)
        assertEquals("1", first.positionText)
        assertEquals("442", first.points)
        assertEquals("10", first.wins)
        assertEquals("antonelli", first.driver.driverId)
        assertEquals("Andrea Kimi", first.driver.givenName)
        assertEquals("Antonelli", first.driver.familyName)
        assertEquals("ANT", first.driver.code)
        assertEquals("12", first.driver.permanentNumber)
        assertEquals(1, first.constructors.size)
        assertEquals("mercedes", first.constructors[0].constructorId)
        assertEquals("Mercedes", first.constructors[0].name)

        val lawson = standings.first { it.driver.driverId == "lawson" }
        assertEquals(2, lawson.constructors.size)
        assertEquals("RB F1 Team", lawson.constructors.first().name)
        assertEquals("Red Bull", lawson.constructors.last().name)
    }

    @Test
    fun constructorStandingsParse() {
        val response = json.decodeFromString<F1Response>(load("constructorstandings.json"))
        val table = response.mrData.standingsTable!!
        assertEquals(1, table.standingsLists.size)

        val standings = table.standingsLists[0].constructorStandings
        assertEquals(11, standings.size)

        val first = standings[0]
        assertEquals("1", first.position)
        assertEquals("1", first.positionText)
        assertEquals("736", first.points)
        assertEquals("13", first.wins)
        assertEquals("mercedes", first.constructor.constructorId)
        assertEquals("Mercedes", first.constructor.name)
    }

    @Test
    fun resultsParse() {
        val response = json.decodeFromString<F1Response>(load("results.json"))
        val table = response.mrData.raceTable!!
        assertEquals("2026", table.season)
        assertEquals("23", table.round)
        assertEquals(1, table.races.size)

        val race = table.races[0]
        assertEquals("Abu Dhabi Grand Prix", race.raceName)
        assertEquals(22, race.results.size)

        val first = race.results[0]
        assertEquals("3", first.number)
        assertEquals("1", first.position)
        assertEquals("1", first.positionText)
        assertEquals("25", first.points)
        assertEquals("max_verstappen", first.driver.driverId)
        assertEquals("Max", first.driver.givenName)
        assertEquals("Verstappen", first.driver.familyName)
        assertEquals("red_bull", first.constructor.constructorId)
        assertEquals("Red Bull", first.constructor.name)
        assertEquals("4", first.grid)
        assertEquals("58", first.laps)
        assertEquals("Finished", first.status)
        assertEquals("5256635", first.time?.millis)
        assertEquals("1:27:36.635", first.time?.time)
        assertEquals("1", first.fastestLap?.rank)
        assertEquals("36", first.fastestLap?.lap)
        assertEquals("1:27.335", first.fastestLap?.time?.time)
        assertNull(first.fastestLap?.time?.millis)
    }

    @Test
    fun qualifyingParse() {
        val response = json.decodeFromString<F1Response>(load("qualifying.json"))
        val table = response.mrData.raceTable!!
        assertEquals("2026", table.season)
        assertEquals("23", table.round)
        assertEquals(1, table.races.size)

        val race = table.races[0]
        assertEquals("Abu Dhabi Grand Prix", race.raceName)
        assertEquals(22, race.qualifyingResults.size)

        val first = race.qualifyingResults[0]
        assertEquals("6", first.number)
        assertEquals("1", first.position)
        assertEquals("hadjar", first.driver.driverId)
        assertEquals("red_bull", first.constructor.constructorId)
        assertEquals("1:24.544", first.q1)
        assertEquals("1:24.110", first.q2)
        assertEquals("1:23.956", first.q3)

        val blankQ2 = race.qualifyingResults.first { it.position == "16" }
        assertEquals("1:25.476", blankQ2.q1)
        assertEquals("", blankQ2.q2)
        assertNull(blankQ2.q3)

        val outInQ2 = race.qualifyingResults.first { it.position == "17" }
        assertEquals("1:26.102", outInQ2.q1)
        assertNull(outInQ2.q2)
        assertNull(outInQ2.q3)

        val outInQ3 = race.qualifyingResults.first { it.position == "11" }
        assertEquals("1:25.503", outInQ3.q1)
        assertEquals("1:25.169", outInQ3.q2)
        assertNull(outInQ3.q3)
    }
}
