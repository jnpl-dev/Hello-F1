package com.example.f1widget.domain

import com.example.f1widget.data.Race
import java.time.Duration
import java.time.Instant

private val RACE_WINDOW: Duration = Duration.ofHours(3)

enum class SessionType(val label: String) {
    FIRST_PRACTICE("First Practice"),
    SECOND_PRACTICE("Second Practice"),
    THIRD_PRACTICE("Third Practice"),
    SPRINT_QUALIFYING("Sprint Qualifying"),
    SPRINT_SHOOTOUT("Sprint Shootout"),
    SPRINT("Sprint"),
    QUALIFYING("Qualifying"),
    RACE("Race")
}

data class ScheduledSession(
    val grandPrixName: String,
    val type: SessionType,
    val start: Instant
)

fun scheduleFor(race: Race): List<ScheduledSession> {
    val result = mutableListOf<ScheduledSession>()
    fun add(type: SessionType, date: String, time: String?) {
        val start = parseInstant(date, time) ?: return
        result += ScheduledSession(race.raceName, type, start)
    }

    race.firstPractice?.let { add(SessionType.FIRST_PRACTICE, it.date, it.time) }
    race.secondPractice?.let { add(SessionType.SECOND_PRACTICE, it.date, it.time) }
    race.thirdPractice?.let { add(SessionType.THIRD_PRACTICE, it.date, it.time) }
    race.sprintQualifying?.let { add(SessionType.SPRINT_QUALIFYING, it.date, it.time) }
    race.sprintShootout?.let { add(SessionType.SPRINT_SHOOTOUT, it.date, it.time) }
    race.sprint?.let { add(SessionType.SPRINT, it.date, it.time) }
    race.qualifying?.let { add(SessionType.QUALIFYING, it.date, it.time) }
    add(SessionType.RACE, race.date, race.time)

    return result.sortedBy { it.start }
}

fun nextSession(races: List<Race>, now: Instant): ScheduledSession? {
    val sessions = races.flatMap(::scheduleFor)

    sessions
        .filter { it.start.isAfter(now) }
        .minByOrNull { it.start }
        ?.let { return it }

    return sessions
        .filter { it.type == SessionType.RACE }
        .filter { !it.start.isAfter(now) && now.isBefore(it.start.plus(RACE_WINDOW)) }
        .maxByOrNull { it.start }
}

fun timeRemaining(now: Instant, start: Instant): Duration? {
    val remaining = Duration.between(now, start)
    return if (remaining.isNegative || remaining.isZero) null else remaining
}

fun formatTimeRemaining(now: Instant, start: Instant): String? {
    val remaining = timeRemaining(now, start) ?: return null
    val days = remaining.toDays()
    val hours = remaining.minusDays(days).toHours()
    val minutes = remaining.minusDays(days).minusHours(hours).toMinutes()
    return when {
        days > 0 -> "in ${days}d ${hours}h"
        hours > 0 -> "in ${hours}h ${minutes}m"
        minutes > 0 -> "in ${minutes}m"
        else -> "in <1m"
    }
}

private fun parseInstant(date: String, time: String?): Instant? {
    if (time.isNullOrBlank()) return null
    return runCatching { Instant.parse("${date}T${time}") }.getOrNull()
}
