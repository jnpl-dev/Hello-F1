package com.example.f1widget.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import com.example.f1widget.data.Race
import com.example.f1widget.data.RaceResult
import java.io.IOException
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.f1widget.R
import com.example.f1widget.data.ConstructorStanding
import com.example.f1widget.data.DriverStanding
import com.example.f1widget.data.WidgetSnapshot
import com.example.f1widget.domain.driverName
import com.example.f1widget.domain.flagOf
import com.example.f1widget.domain.formatCountdown
import com.example.f1widget.domain.formatDayTime
import com.example.f1widget.domain.scheduleFor
import com.example.f1widget.domain.shortRaceName
import com.example.f1widget.domain.winsText
import com.example.f1widget.widget.constructorStandingPosition
import com.example.f1widget.widget.driverStandingPosition
import com.example.f1widget.widget.helmetRes
import com.example.f1widget.widget.isFinalStandings
import com.example.f1widget.widget.nextRaceSession
import com.example.f1widget.widget.nextWeekend
import com.example.f1widget.widget.raceDayDate
import com.example.f1widget.widget.teamCarRes
import com.example.f1widget.widget.teamPalette
import com.example.f1widget.widget.trackRes
import com.example.f1widget.widget.weekendCountdown
import com.example.f1widget.widget.weekendDates
import java.time.Instant
import java.time.LocalDate

@Composable
private fun Screen(content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
private fun Asset(@DrawableRes res: Int?, modifier: Modifier, tint: Color? = null) {
    if (res == null) {
        Box(modifier)
    } else {
        Image(
            painter = painterResource(res),
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Fit,
            colorFilter = tint?.let { ColorFilter.tint(it) }
        )
    }
}

@Composable
fun Loading() {
    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Accent)
    }
}

@Composable
private fun Empty(snapshot: WidgetSnapshot, what: String) {
    if (!snapshot.hasCache && !snapshot.refreshFailed) {
        Loading()
    } else {
        Card {
            Label("No $what yet", 18, heading = true)
            Label(
                if (snapshot.refreshFailed) "Couldn't refresh. Check your connection and try again."
                else "It will appear when the data is published.",
                13, Muted
            )
        }
    }
}

@Composable
fun HomeScreen(
    snapshot: WidgetSnapshot,
    accent: Color,
    now: Instant,
    status: String?,
    onRefresh: () -> Unit,
    onFavourites: () -> Unit
) = Screen {
    val next = nextRaceSession(snapshot.races, now)
    val today = LocalDate.now()
    val race = next?.race ?: nextWeekend(snapshot.calendar, today)
    item {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label("P1", 22, accent, family = Wide, heading = true, modifier = Modifier.weight(1f))
            Label(status ?: "Refresh", 13, Muted, modifier = Modifier.clickable(onClick = onRefresh).padding(8.dp))
        }
    }
    if (snapshot.refreshFailed) {
        item { Label("Couldn't refresh · showing saved data", 12, Muted) }
    }
    if (race == null) {
        item { Empty(snapshot, "upcoming race") }
        item { FavouriteStatus(snapshot, accent, onFavourites) }
        return@Screen
    }
    item {
        Column {
            Label(listOfNotNull("Round ${race.round}", race.circuit?.location?.country, flagOf(race)).joinToString(" · "), 13, Muted)
            Label(shortRaceName(race.raceName), 28, heading = true)
        }
    }
    item {
        Card(tint = accent.copy(alpha = 0.35f)) {
            val track = trackRes(race)
            Box(Modifier.fillMaxWidth().height(260.dp), contentAlignment = Alignment.Center) {
                if (track != null) {
                    Asset(track, Modifier.size(240.dp), tint = Color.White)
                } else {
                    Label(flagOf(race) ?: "🏁", 96)
                }
            }
            val weekendIn = if (next == null) weekendCountdown(race, today) else ""
            Label(
                when {
                    next != null -> "${next.session.type.label} in"
                    weekendIn.startsWith("in ") -> "Race weekend in"
                    else -> "Race weekend"
                }, 13, Muted
            )
            Label(
                if (next != null) formatCountdown(now, next.session.start) ?: "Live now"
                else weekendIn.removePrefix("in ").replaceFirstChar(Char::uppercase),
                44, heading = true
            )
        }
    }
    item {
        Card(corner = 16.dp) {
            if (next == null) {
                Label(weekendDates(race), 16, heading = true)
                Label("Session times to be announced", 12, Muted)
            } else {
                scheduleFor(race).forEach {
                    Row(Modifier.padding(vertical = 3.dp)) {
                        val color = if (it.start == next.session.start) accent else Color.White
                        Label(it.type.label, 14, color, modifier = Modifier.weight(1f))
                        Label(formatDayTime(it.start), 14, color)
                    }
                }
            }
        }
    }
    item { FavouriteStatus(snapshot, accent, onFavourites) }
}

@Composable
private fun FavouriteStatus(snapshot: WidgetSnapshot, accent: Color, onClick: () -> Unit) {
    val driver = snapshot.driverStandings.firstOrNull { it.driver.driverId == snapshot.favouriteDriverId }
    val team = snapshot.constructorStandings.firstOrNull {
        it.constructor.constructorId == snapshot.favouriteConstructorId
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (driver == null && team == null) {
            Card(corner = 16.dp, onClick = onClick) {
                Label("Pick your favourites", 16, heading = true)
                Label("See your driver and team here.", 12, Muted)
            }
        }
        driver?.let {
            val id = it.driver.driverId
            Card(tint = teamColor(it.currentConstructor?.constructorId).copy(alpha = 0.5f), onClick = onClick) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Label("My driver", 11, Muted)
                        Label(driverName(it.driver), 20, heading = true)
                        Label("P${driverStandingPosition(it)} · ${it.points} pts · ${winsText(it.wins)}", 13)
                    }
                    Asset(helmetRes(id), Modifier.size(84.dp))
                }
            }
        }
        team?.let {
            val id = it.constructor.constructorId
            Card(tint = teamColor(id).copy(alpha = 0.5f), onClick = onClick) {
                Label("My team", 11, Muted)
                Label(it.constructor.name, 20, heading = true)
                Label("P${constructorStandingPosition(it)} · ${it.points} pts · ${winsText(it.wins)}", 13)
                Asset(teamCarRes(id), Modifier.fillMaxWidth().height(52.dp))
            }
        }
    }
}

@Composable
fun StandingsScreen(
    snapshot: WidgetSnapshot,
    accent: Color,
    now: Instant,
    teams: Boolean,
    onTeams: (Boolean) -> Unit
) = Screen {
    item {
        Column {
            Label("Standings", 28, heading = true)
            val season = snapshot.standingsSeason?.toIntOrNull()
            if (season != null && isFinalStandings(nextRaceSession(snapshot.races, now), snapshot.standingsSeason)) {
                Label("Final $season. ${season + 1} starts after Round 1.", 12, Muted)
            }
        }
    }
    item {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(Surface).padding(4.dp)) {
            listOf("Drivers" to false, "Teams" to true).forEach { (title, value) ->
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(50))
                        .background(if (teams == value) accent else Color.Transparent)
                        .clickable { onTeams(value) }.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Label(title, 14, heading = true)
                }
            }
        }
    }
    if (teams) {
        val rows = snapshot.constructorStandings
        if (rows.isEmpty()) {
            item { Empty(snapshot, "team standings") }
        } else {
            item { TeamHero(rows.first()) }
            // The leader already has the hero card.
            items(rows.drop(1)) {
                val id = it.constructor.constructorId
                StandingRow(
                    constructorStandingPosition(it), id, it.constructor.name, it.points,
                    selected = accent.takeIf { _ -> id == snapshot.favouriteConstructorId }
                ) { Asset(teamCarRes(id), Modifier.size(width = 72.dp, height = 20.dp)) }
            }
        }
    } else {
        val rows = snapshot.driverStandings
        if (rows.isEmpty()) {
            item { Empty(snapshot, "driver standings") }
        } else {
            item { DriverHero(rows.first()) }
            items(rows.drop(1)) {
                StandingRow(
                    driverStandingPosition(it), it.currentConstructor?.constructorId, driverName(it.driver), it.points,
                    selected = accent.takeIf { _ -> it.driver.driverId == snapshot.favouriteDriverId }
                ) { Asset(helmetRes(it.driver.driverId), Modifier.size(32.dp)) }
            }
        }
    }
}

private fun teamColor(constructorId: String?) = Color(teamPalette(constructorId).primary)

@Composable
private fun DriverHero(standing: DriverStanding) {
    val team = standing.currentConstructor
    Card(tint = teamColor(team?.constructorId).copy(alpha = 0.6f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Label(driverName(standing.driver), 24, heading = true)
                Label("${standing.points} pts · ${team?.name.orEmpty()}", 13)
            }
            Asset(helmetRes(standing.driver.driverId), Modifier.size(110.dp))
        }
    }
}

@Composable
private fun TeamHero(standing: ConstructorStanding) {
    val id = standing.constructor.constructorId
    Card(tint = teamColor(id).copy(alpha = 0.6f)) {
        Label(standing.constructor.name, 24, heading = true)
        Label("${standing.points} pts", 13)
        Asset(teamCarRes(id), Modifier.fillMaxWidth().aspectRatio(4.44f))
    }
}

@Composable
private fun StandingRow(
    position: String,
    constructorId: String?,
    name: String,
    points: String,
    selected: Color?,
    image: @Composable () -> Unit
) {
    Card(corner = 14.dp, selected = selected, padding = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Label(position, 14, heading = true, modifier = Modifier.width(24.dp))
            Box(Modifier.size(width = 4.dp, height = 24.dp).background(teamColor(constructorId)))
            image()
            Label(name, 14, modifier = Modifier.weight(1f), maxLines = 1)
            Label(points, 14, heading = true)
        }
    }
}

@Composable
fun CalendarScreen(snapshot: WidgetSnapshot, accent: Color, results: suspend (Race) -> List<RaceResult>) {
    val today = LocalDate.now()
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val season = snapshot.season
    val next = season.firstOrNull { !raceDayDate(it).isBefore(today) }
    val list = rememberLazyListState()
    LaunchedEffect(next?.round) {
        // Past rounds stay reachable above; open at the next one.
        val index = season.indexOf(next)
        if (index > 0) list.scrollToItem(index + 2)
    }
    LazyColumn(
        state = list,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Label("${season.firstOrNull()?.season.orEmpty()} Calendar", 28, heading = true) }
        if (next != null) {
            item {
                Card(tint = accent.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Label("Next · Round ${next.round} ${flagOf(next).orEmpty()}", 12, Muted)
                            Label(shortRaceName(next.raceName), 22, heading = true)
                            Label("${weekendDates(next)} · ${weekendCountdown(next, today)}", 13, accent)
                        }
                        Asset(trackRes(next), Modifier.size(90.dp), tint = Color.White)
                    }
                }
            }
        }
        items(season) {
            val past = raceDayDate(it).isBefore(today)
            val color = if (past) Muted else Color.White
            // Finished rounds open their results.
            val toggle = { open = if (open == it.round) null else it.round }
            Card(corner = 14.dp, padding = 12.dp, onClick = toggle.takeIf { _ -> past }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Label(it.round, 14, color, heading = true, modifier = Modifier.width(24.dp))
                    Label(flagOf(it) ?: "🏁", 14)
                    Label(shortRaceName(it.raceName), 14, color, modifier = Modifier.weight(1f), maxLines = 1)
                    Label(weekendDates(it), 12, Muted)
                }
                if (past && open == it.round) RoundResults(it, results)
            }
        }
    }
}

@Composable
private fun RoundResults(race: Race, load: suspend (Race) -> List<RaceResult>) {
    var attempt by remember { mutableStateOf(0) }
    val state by produceState<Result<List<RaceResult>>?>(null, race.season, race.round, attempt) {
        value = null
        value = try {
            Result.success(load(race))
        } catch (e: IOException) {
            Result.failure(e)
        }
    }
    val rows = state?.getOrNull()
    Spacer(Modifier.height(8.dp))
    when {
        state == null -> Label("Loading results…", 12, Muted)
        rows == null -> Label(
            "Couldn't load results. Tap to retry.", 12, Muted,
            modifier = Modifier.clickable { attempt++ }.padding(vertical = 6.dp)
        )
        rows.isEmpty() -> Label("Results are not published yet.", 12, Muted)
        else -> rows.forEach {
            Row(Modifier.padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Label(it.positionText ?: it.position, 12, heading = true, modifier = Modifier.width(24.dp))
                Label(driverName(it.driver), 12, modifier = Modifier.weight(1f), maxLines = 1)
                Label(it.time?.time ?: it.status.orEmpty(), 12, Muted, maxLines = 1)
                Label(it.points, 12, heading = true)
            }
        }
    }
}

@Composable
fun FavouritesScreen(
    snapshot: WidgetSnapshot,
    accent: Color,
    onDriver: (String?) -> Unit,
    onTeam: (String?) -> Unit,
    onTeamAccent: (Boolean) -> Unit,
    on24Hour: (Boolean) -> Unit,
    onReminders: (Boolean) -> Unit
) {
    var allDrivers by rememberSaveable { mutableStateOf(false) }
    var allTeams by rememberSaveable { mutableStateOf(false) }
    val drivers = snapshot.driverStandings
    Screen {
    item { Label("Favourites", 28, heading = true) }
    item { Label("Driver", 16, heading = true) }
    if (drivers.isEmpty()) {
        item { Empty(snapshot, "drivers") }
    } else {
        // The chosen driver first, so it is visible without expanding.
        val ordered = drivers.sortedByDescending { it.driver.driverId == snapshot.favouriteDriverId }
        items((if (allDrivers) ordered else ordered.take(3)).chunked(3)) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach {
                    val id = it.driver.driverId
                    val chosen = id == snapshot.favouriteDriverId
                    Card(
                        Modifier.weight(1f), corner = 16.dp, selected = accent.takeIf { _ -> chosen },
                        onClick = { onDriver(if (chosen) null else id) }
                    ) {
                        Asset(helmetRes(id), Modifier.fillMaxWidth().height(64.dp))
                        Label(it.driver.familyName, 12, modifier = Modifier.fillMaxWidth(), align = TextAlign.Center, maxLines = 1)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        item {
            Label(
                if (allDrivers) "Show fewer" else "See all drivers", 13, accent,
                modifier = Modifier.clickable { allDrivers = !allDrivers }.padding(vertical = 6.dp)
            )
        }
    }
    item { Label("Team", 16, heading = true) }
    val teams = snapshot.constructorStandings
    if (teams.isEmpty()) {
        item { Empty(snapshot, "teams") }
    } else {
        val orderedTeams = teams.sortedByDescending { it.constructor.constructorId == snapshot.favouriteConstructorId }
        items(if (allTeams) orderedTeams else orderedTeams.take(3)) {
            val id = it.constructor.constructorId
            val chosen = id == snapshot.favouriteConstructorId
            Card(
                tint = teamColor(id).copy(alpha = 0.35f), corner = 16.dp, padding = 12.dp,
                selected = accent.takeIf { _ -> chosen }, onClick = { onTeam(if (chosen) null else id) }
            ) {
                Label(it.constructor.name, 14, heading = chosen)
                Asset(teamCarRes(id), Modifier.fillMaxWidth().height(56.dp))
            }
        }
        item {
            Label(
                if (allTeams) "Show fewer" else "See all teams", 13, accent,
                modifier = Modifier.clickable { allTeams = !allTeams }.padding(vertical = 6.dp)
            )
        }
    }
    item { Toggle("Use team colour as accent", snapshot.teamAccent, accent, onTeamAccent) }
    item { Toggle("24 hour times", snapshot.use24Hour, accent, on24Hour) }
    item { Toggle("Remind me 1 hour before qualifying and race", snapshot.reminders, accent, onReminders) }
    item { Label("Race data: Jolpica F1 (CC BY-NC-SA 4.0). Weather data by Open-Meteo.com", 11, Muted) }
    item {
        Label(
            "Unofficial fan app, not affiliated with Formula 1, the FIA or any team. " +
                "No account, ads or tracking: your choices stay on this phone. " +
                "The app contacts Jolpica for race data and Open-Meteo for weather.",
            11, Muted
        )
    }
    }
}

@Composable
private fun Toggle(title: String, checked: Boolean, accent: Color, onChange: (Boolean) -> Unit) {
    Card(corner = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label(title, 14, modifier = Modifier.weight(1f))
            Switch(checked, onChange, colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = Color.White))
        }
    }
}

@Composable
fun WidgetsScreen(snapshot: WidgetSnapshot, accent: Color, onAdd: (WidgetKind) -> Unit) = Screen {
    item {
        Column {
            Label("Widgets", 28, heading = true)
            Label("Or long-press your home screen, choose Widgets and look for the Formula widgets.", 12, Muted)
        }
    }
    items(WidgetKind.entries) { kind ->
        Card {
            WidgetPreview(kind, snapshot)
            Spacer(Modifier.height(8.dp))
            Label(stringResource(kind.title), 16, heading = true)
            Label(stringResource(kind.description), 12, Muted)
            Spacer(Modifier.height(10.dp))
            Pill("Add to home screen", accent) { onAdd(kind) }
        }
    }
}
