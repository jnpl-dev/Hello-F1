package com.example.f1widget.widget

import com.example.f1widget.data.ConstructorStanding
import com.example.f1widget.data.DriverStanding
import com.example.f1widget.data.QualifyingResult
import com.example.f1widget.data.Race
import com.example.f1widget.data.RaceResult
import com.example.f1widget.domain.DayWeather
import com.example.f1widget.domain.ScheduledSession
import com.example.f1widget.domain.SessionType
import com.example.f1widget.domain.dailyWeather
import com.example.f1widget.domain.nextSession
import com.example.f1widget.domain.raceStartOf
import com.example.f1widget.domain.scheduleFor
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.format.TextStyle
import java.util.Locale

data class NextRaceSession(val race: Race, val session: ScheduledSession)

fun nextRaceSession(races: List<Race>, now: Instant): NextRaceSession? {
    val session = nextSession(races, now) ?: return null
    val race = races.firstOrNull { race ->
        scheduleFor(race).any { it.start == session.start && it.type == session.type }
    } ?: return null
    return NextRaceSession(race, session)
}

fun podiumResults(race: Race?): List<RaceResult> =
    race?.results.orEmpty()
        .sortedBy { it.position.toIntOrNull() ?: Int.MAX_VALUE }
        .take(3)

fun gridResults(race: Race?): List<QualifyingResult> =
    race?.qualifyingResults.orEmpty()
        .sortedBy { it.position.toIntOrNull() ?: Int.MAX_VALUE }
        .take(10)

fun teamDrivers(
    driverStandings: List<DriverStanding>,
    constructorId: String
): List<DriverStanding> = driverStandings.filter { standing ->
    standing.currentConstructor?.constructorId == constructorId
}

fun positionOf(value: String?, fallback: String): String =
    value?.takeIf { it.isNotBlank() } ?: fallback

fun rankLabel(position: String): String {
    val value = position.trim()
    if (value.isEmpty()) return "—"
    return if (value.toIntOrNull() != null) "P$value" else value.uppercase()
}

fun driverStandingPosition(standing: DriverStanding): String =
    positionOf(standing.position, standing.positionText)

fun constructorStandingPosition(standing: ConstructorStanding): String =
    positionOf(standing.position, standing.positionText)

fun raceWeekendDates(race: Race): List<LocalDate> {
    val dates = scheduleFor(race)
        .map { it.start.atZone(ZoneOffset.UTC).toLocalDate() }
        .distinct()
        .sorted()
    return if (dates.size <= 3) dates else dates.takeLast(3)
}

fun raceDayDate(race: Race): LocalDate =
    raceStartOf(race)?.atZone(ZoneOffset.UTC)?.toLocalDate() ?: LocalDate.parse(race.date)

fun weekdayLabel(date: LocalDate): String =
    date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase(Locale.ENGLISH)

fun dayWeatherFor(
    snapshotWeather: com.example.f1widget.data.WeatherResponse?,
    date: LocalDate
): DayWeather? = dailyWeather(snapshotWeather, date)

/** Next race known only by date (no session times). */
fun nextWeekend(races: List<Race>, today: LocalDate): Race? =
    races.firstOrNull { it.time == null && !LocalDate.parse(it.date).isBefore(today) }

fun weekendCountdown(race: Race, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(today, LocalDate.parse(race.startDate ?: race.date))
    return when {
        days <= 0 -> "this weekend"
        days == 1L -> "in 1 day"
        else -> "in $days days"
    }
}

fun weekendDates(race: Race): String {
    val format = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    val end = LocalDate.parse(race.date)
    val start = LocalDate.parse(race.startDate ?: race.date)
    return if (start == end) end.format(format) else "${start.format(format)} - ${end.format(format)}"
}

/** Standings still belong to a finished season until the new one has its own. */
fun isFinalStandings(next: NextRaceSession?, standingsSeason: String?): Boolean =
    next == null || (standingsSeason != null && next.race.season != standingsSeason)

private val DefaultSessions = listOf(
    SessionType.FIRST_PRACTICE,
    SessionType.SECOND_PRACTICE,
    SessionType.THIRD_PRACTICE,
    SessionType.QUALIFYING,
    SessionType.RACE
)

/** Session rows for a weekend; a null time means it is not known yet. */
fun timetable(race: Race?): List<Pair<SessionType, Instant?>> {
    val timed = race?.let(::scheduleFor).orEmpty()
    if (timed.any { it.type != SessionType.RACE }) return timed.map { it.type to it.start }
    return DefaultSessions.map { type -> type to timed.firstOrNull { it.type == type }?.start }
}

fun sessionByType(race: Race, type: SessionType): ScheduledSession? =
    scheduleFor(race).firstOrNull { it.type == type }
