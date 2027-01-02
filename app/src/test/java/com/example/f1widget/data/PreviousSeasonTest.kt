package com.example.f1widget.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviousSeasonTest {
    private val empty = Json.decodeFromString<F1Response>(
        """{"MRData":{"StandingsTable":{"season":"2027","StandingsLists":[]}}}"""
    )

    @Test
    fun lastSeasonIsFetchedOnlyForAnEmptyAnswerWithNothingCached() {
        assertTrue(needsPreviousSeason(empty, null))
        assertFalse(needsPreviousSeason(empty, "cached"))
        assertFalse(needsPreviousSeason(null, null))
    }
}
