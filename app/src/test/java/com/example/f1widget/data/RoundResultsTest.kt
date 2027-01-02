package com.example.f1widget.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoundResultsTest {
    @Test
    fun readsResultsFromTheFixtureAndToleratesNothing() {
        val raw = checkNotNull(javaClass.classLoader?.getResource("results.json")).readText()
        assertEquals("1", roundResultsOf(raw).first().position)
        assertTrue(roundResultsOf("""{"MRData":{"RaceTable":{"season":"2027","Races":[]}}}""").isEmpty())
        assertTrue(roundResultsOf("not json").isEmpty())
    }
}
