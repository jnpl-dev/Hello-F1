package com.example.f1widget.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.f1widget.widget.myGridChoice
import com.example.f1widget.data.WidgetSnapshot
import com.example.f1widget.domain.driverName
import com.example.f1widget.domain.shortRaceName
import com.example.f1widget.widget.gridResults
import com.example.f1widget.widget.helmetRes
import com.example.f1widget.widget.nextWeekend
import com.example.f1widget.widget.podiumResults
import com.example.f1widget.widget.teamCarRes
import com.example.f1widget.widget.teamPalette
import com.example.f1widget.widget.trackRes
import com.example.f1widget.widget.weekendCountdown
import com.example.f1widget.widget.weekendDates
import java.time.LocalDate

/** A small in-app picture of what [kind] shows with the current data. [choice] overrides the favourite. */
@Composable
fun WidgetPreview(kind: WidgetKind, snapshot: WidgetSnapshot?, choice: String? = null) {
    val (gridDriver, gridTeam) = myGridChoice(choice.takeIf { kind == WidgetKind.MY_GRID })
    val driver = snapshot?.driverStandings?.firstOrNull {
        it.driver.driverId == (choice.takeIf { _ -> kind == WidgetKind.FAVOURITE_DRIVER } ?: gridDriver ?: snapshot.favouriteDriverId)
    } ?: snapshot?.driverStandings?.firstOrNull()
    val team = snapshot?.constructorStandings?.firstOrNull {
        it.constructor.constructorId == (choice.takeIf { _ -> kind == WidgetKind.FAVOURITE_TEAM } ?: gridTeam ?: snapshot.favouriteConstructorId)
    } ?: snapshot?.constructorStandings?.firstOrNull()
    val race = snapshot?.let { nextWeekend(it.calendar, LocalDate.now()) }
    val raceName = race?.let { shortRaceName(it.raceName) } ?: "Next race"

    val tint = when (kind) {
        WidgetKind.FAVOURITE_DRIVER, WidgetKind.MY_GRID -> driver?.currentConstructor?.constructorId
        WidgetKind.FAVOURITE_TEAM -> team?.constructor?.constructorId
        WidgetKind.LEADER -> snapshot?.driverStandings?.firstOrNull()?.currentConstructor?.constructorId
        else -> null
    }?.let { Color(teamPalette(it).primary).copy(alpha = 0.6f) }
        ?: if (kind == WidgetKind.COUNTDOWN) Accent.copy(alpha = 0.4f) else null

    var box = Modifier.fillMaxWidth().height(104.dp).clip(RoundedCornerShape(18.dp))
    box = if (tint != null) box.background(Brush.linearGradient(listOf(tint, Background))) else box.background(Background)

    Row(box.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            when (kind) {
                WidgetKind.COUNTDOWN, WidgetKind.WEEKEND, WidgetKind.WEATHER -> {
                    Label(raceName, 13, heading = true)
                    if (race != null) {
                        Label(weekendCountdown(race, LocalDate.now()).replaceFirstChar(Char::uppercase), 22, heading = true)
                        Label(if (kind == WidgetKind.WEATHER) "Forecast nearer the weekend" else weekendDates(race), 11, Muted)
                    }
                }
                WidgetKind.FAVOURITE_DRIVER, WidgetKind.MY_GRID -> {
                    Label(driver?.let { driverName(it.driver) } ?: "Your driver", 18, heading = true, maxLines = 1)
                    Label(driver?.let { "P${it.positionText} · ${it.points} pts" }.orEmpty(), 11)
                }
                WidgetKind.FAVOURITE_TEAM -> {
                    Label(team?.constructor?.name ?: "Your team", 18, heading = true, maxLines = 1)
                    Label(team?.let { "P${it.positionText} · ${it.points} pts" }.orEmpty(), 11)
                }
                WidgetKind.LEADER -> {
                    val leader = snapshot?.driverStandings?.firstOrNull()
                    Label("Championship leader", 11, Muted)
                    Label(leader?.let { driverName(it.driver) } ?: "Leader", 16, heading = true, maxLines = 1)
                    Label(leader?.let { "${it.points} pts" }.orEmpty(), 11)
                }
                WidgetKind.DRIVERS -> snapshot?.driverStandings.orEmpty().take(3).forEach {
                    Label("${it.positionText}  ${driverName(it.driver)} · ${it.points}", 12)
                }
                WidgetKind.TEAMS -> snapshot?.constructorStandings.orEmpty().take(3).forEach {
                    Label("${it.positionText}  ${it.constructor.name} · ${it.points}", 12)
                }
                WidgetKind.PODIUM -> {
                    Label("Latest podium", 13, Accent, heading = true)
                    podiumResults(snapshot?.lastRace).forEach { Label("P${it.position}  ${it.driver.familyName}", 12) }
                }
                WidgetKind.GRID -> {
                    val grid = gridResults(snapshot?.qualifyingRace).take(3)
                    Label("Starting grid", 13, heading = true)
                    if (grid.isEmpty()) Label("After qualifying", 11, Muted)
                    grid.forEach { Label("P${it.position}  ${it.driver.familyName}", 12) }
                }
            }
        }
        val image = Modifier.size(80.dp)
        when (kind) {
            WidgetKind.FAVOURITE_DRIVER -> PreviewImage(helmetRes(driver?.driver?.driverId), image)
            WidgetKind.LEADER -> PreviewImage(helmetRes(snapshot?.driverStandings?.firstOrNull()?.driver?.driverId), image)
            WidgetKind.FAVOURITE_TEAM -> PreviewImage(teamCarRes(team?.constructor?.constructorId), Modifier.width(150.dp))
            WidgetKind.MY_GRID -> Column(horizontalAlignment = Alignment.End) {
                PreviewImage(helmetRes(driver?.driver?.driverId), Modifier.size(52.dp))
                PreviewImage(teamCarRes(team?.constructor?.constructorId), Modifier.width(120.dp).height(28.dp))
            }
            WidgetKind.COUNTDOWN, WidgetKind.WEEKEND -> PreviewImage(race?.let(::trackRes), image, Color.White)
            else -> Box(Modifier)
        }
    }
}

@Composable
private fun PreviewImage(res: Int?, modifier: Modifier, tint: Color? = null) {
    if (res != null) {
        Image(painterResource(res), null, modifier, colorFilter = tint?.let { ColorFilter.tint(it) })
    }
}
