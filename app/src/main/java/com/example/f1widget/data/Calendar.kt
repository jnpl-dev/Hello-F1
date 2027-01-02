package com.example.f1widget.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class SeedRound(val round: Int, val name: String, val start: String, val end: String)

/** 2027 weekends without session times, shown only while the API has no races. */
val bundledCalendar: List<Race> by lazy {
    val text = checkNotNull(SeedRound::class.java.getResource("/calendar_2027.json")).readText()
    Json.decodeFromString<List<SeedRound>>(text).map {
        Race(
            season = it.start.take(4),
            round = it.round.toString(),
            raceName = "${it.name} Grand Prix",
            date = it.end,
            startDate = it.start
        )
    }
}
