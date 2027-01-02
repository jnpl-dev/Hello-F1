package com.example.f1widget.data

import java.io.IOException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RefreshTest {

    @Test
    fun notFoundIsNotAFailureButOtherErrorsAre() = runBlocking {
        val failures = mutableListOf<Exception>()
        assertNull(attempt(failures) { throw HttpException(404, "off-season") })
        assertTrue(failures.isEmpty())
        assertNull(attempt(failures) { throw HttpException(500, "server") })
        assertNull(attempt(failures) { throw IOException("offline") })
        assertEquals(2, failures.size)
        assertEquals("ok", attempt(failures) { "ok" })
    }

    @Test
    fun emptyStandingsAreNotStorable() {
        val json = Json { ignoreUnknownKeys = true }
        fun load(text: String) = json.decodeFromString<F1Response>(text)
        assertFalse(hasStandings(load("""{"MRData":{"StandingsTable":{"season":"2027","round":null,"StandingsLists":[]}}}""")))
        val fixture = checkNotNull(javaClass.classLoader?.getResource("driverstandings.json")).readText()
        assertTrue(hasStandings(load(fixture)))
    }
}
