package com.example.f1widget.work

import com.example.f1widget.data.Race
import com.example.f1widget.data.Session
import com.example.f1widget.domain.SessionType
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemindersTest {
    private val race = Race(
        season = "2027", round = "1", raceName = "Test Grand Prix",
        date = "2027-03-14", time = "15:00:00Z",
        firstPractice = Session("2027-03-12", "12:00:00Z"),
        qualifying = Session("2027-03-13", "15:00:00Z")
    )
    private val quali = Instant.parse("2027-03-13T15:00:00Z")

    @Test
    fun remindsOncePerQualifyingAndRaceAnHourBefore() {
        val before = Instant.parse("2027-03-10T00:00:00Z")
        val first = nextReminder(listOf(race), before, null)!!
        assertEquals(SessionType.QUALIFYING, first.type)
        assertEquals(quali.minusSeconds(3600), reminderTime(first, before))
        // Already within the hour: due now, and gone once reminded.
        val late = quali.minusSeconds(600)
        assertEquals(late, reminderTime(nextReminder(listOf(race), late, null)!!, late))
        assertEquals(SessionType.RACE, nextReminder(listOf(race), late, quali)?.type)
        assertNull(nextReminder(listOf(race), Instant.parse("2027-03-14T15:00:00Z"), null))
    }

    @Test
    fun unknownTimesAreSkipped() {
        assertNull(nextReminder(listOf(race.copy(time = null, qualifying = null)), Instant.EPOCH, null))
    }
}
