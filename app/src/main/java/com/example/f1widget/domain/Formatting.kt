package com.example.f1widget.domain

import com.example.f1widget.data.RaceResult
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

fun shortRaceName(raceName: String): String =
    raceName.replace(" Grand Prix", " GP").trim()

fun sessionCode(type: SessionType): String = when (type) {
    SessionType.FIRST_PRACTICE -> "FP1"
    SessionType.SECOND_PRACTICE -> "FP2"
    SessionType.THIRD_PRACTICE -> "FP3"
    SessionType.SPRINT_QUALIFYING -> "SQ"
    SessionType.SPRINT_SHOOTOUT -> "SO"
    SessionType.SPRINT -> "SPRINT"
    SessionType.QUALIFYING -> "QUALI"
    SessionType.RACE -> "RACE"
}

fun sessionFullLabel(type: SessionType): String = type.label.uppercase(Locale.getDefault())

fun sessionPillLabel(type: SessionType): String = when (type) {
    SessionType.FIRST_PRACTICE, SessionType.SECOND_PRACTICE, SessionType.THIRD_PRACTICE -> sessionCode(type)
    SessionType.SPRINT_QUALIFYING -> "SQ"
    SessionType.SPRINT_SHOOTOUT -> "SO"
    SessionType.SPRINT -> "SPRINT"
    SessionType.QUALIFYING -> "QUALI"
    SessionType.RACE -> "RACE"
}

fun sessionShortLabel(type: SessionType): String = when (type) {
    SessionType.FIRST_PRACTICE -> "FP1"
    SessionType.SECOND_PRACTICE -> "FP2"
    SessionType.THIRD_PRACTICE -> "FP3"
    SessionType.SPRINT_QUALIFYING -> "Sprint Quali"
    SessionType.SPRINT_SHOOTOUT -> "Shootout"
    SessionType.SPRINT -> "Sprint"
    SessionType.QUALIFYING -> "Quali"
    SessionType.RACE -> "Race"
}

fun formatCountdown(now: Instant, start: Instant): String? {
    val remaining = timeRemaining(now, start) ?: return null
    val days = remaining.toDays()
    val hours = remaining.minusDays(days).toHours()
    val minutes = remaining.minusDays(days).minusHours(hours).toMinutes()
    return when {
        days > 0 -> "${days}d ${hours}h"
        hours > 0 -> "${hours}h ${minutes}m"
        minutes > 0 -> "${minutes}m"
        else -> "<1m"
    }
}

/** The 24 hour setting, mirrored from preferences whenever a snapshot is read. */
@Volatile
var use24HourTime = true

fun formatDayTime(instant: Instant): String =
    DateTimeFormatter.ofPattern(if (use24HourTime) "EEE HH:mm" else "EEE h:mm a", Locale.getDefault())
        .format(instant.atZone(ZoneId.systemDefault()))

fun formatUpdatedShort(instant: Instant): String = formatDayTime(instant)

fun formatTemperature(temperatureC: Double): String =
    "${temperatureC.roundToInt()}°"

fun formatPercent(probability: Double): String =
    "${probability.roundToInt()}%"

fun raceStartOf(race: com.example.f1widget.data.Race): Instant? =
    scheduleFor(race).firstOrNull { it.type == SessionType.RACE }?.start

fun qualifyingStartOf(race: com.example.f1widget.data.Race): Instant? =
    scheduleFor(race).firstOrNull { it.type == SessionType.QUALIFYING }?.start

fun driverName(driver: com.example.f1widget.data.Driver): String =
    "${driver.givenName} ${driver.familyName}".trim()

fun winsText(wins: String): String = if (wins == "1") "1 win" else "$wins wins"
