package com.example.f1widget.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.unit.ColorProvider
import androidx.compose.ui.graphics.Color
import com.example.f1widget.R
import com.example.f1widget.data.Repository
import com.example.f1widget.data.WidgetSnapshot
import com.example.f1widget.domain.ScheduledSession
import com.example.f1widget.domain.SessionType
import com.example.f1widget.domain.driverName
import com.example.f1widget.domain.formatCountdown
import com.example.f1widget.domain.formatDayTime
import com.example.f1widget.domain.raceStartOf
import com.example.f1widget.domain.scheduleFor
import com.example.f1widget.domain.sessionShortLabel
import com.example.f1widget.domain.shortRaceName
import com.example.f1widget.domain.toSessionLabel
import com.example.f1widget.work.ensureRefreshScheduled
import java.time.Instant

class RaceWeekendWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = Repository(context).snapshot()
        if (!snapshot.hasCache) ensureRefreshScheduled(context)
        val now = Instant.now()
        val state = WidgetState(snapshot, now)
        val next = nextRaceSession(snapshot.races, now)
        val sessions = next?.let { scheduleFor(it.race) }.orEmpty()

        provideContent {
            val shape = shapeFor(LocalSize.current)
            when {
                state.loading -> LoadingForShape(shape)
                state.error -> ErrorForShape(shape, state.errorNoConnection)
                next == null -> OffSeasonWeekend(snapshot, state, shape)
                else -> WeekendContent(next, sessions, state, shape, now)
            }
        }
    }
}

@Composable
private fun WeekendContent(
    next: NextRaceSession,
    sessions: List<ScheduledSession>,
    state: WidgetState,
    shape: WidgetShape,
    now: Instant
) {
    when {
        shape.narrow && !shape.tall -> WeekendSmall(next, state, now)
        shape.tall -> WeekendTall(next, state, now)
        else -> WeekendWide(next, sessions, state, now)
    }
}

@Composable
private fun WeekendSmall(next: NextRaceSession, state: WidgetState, now: Instant) {
    val countdown = formatCountdown(now, next.session.start) ?: "LIVE"
    val metrics = widgetMetrics()
    val pad = if (metrics.narrow) 10 else 12
    val contentWidth = metrics.innerWidth(pad)
    DarkCard(pad) {
        F1Text(
            shortRaceName(next.session.grandPrixName),
            18f,
            Pal.Text,
            maxWidth = contentWidth,
            maxLines = 2,
            lineHeight = 24f
        )
        Spacer(GlanceModifier.defaultWeight())
        F1Text(
            countdown,
            34f,
            Pal.Accent,
            lineHeight = 42f,
            maxWidth = contentWidth,
            maxLines = 1
        )
        Spacer(GlanceModifier.height(metrics.dim(2f).dp))
        F1Text(
            toSessionLabel(next.session.type),
            11f,
            Pal.Muted,
            bold = false,
            italic = false,
            lineHeight = 16f,
            maxWidth = contentWidth,
            maxLines = 1
        )
        Spacer(GlanceModifier.defaultWeight())
        if (state.offline) {
            OfflineIndicator(
                state.offlineUpdated,
                Pal.Muted,
                10,
                metrics.dim(12f).toInt().coerceAtLeast(8)
            )
        } else {
            F1Text(
                formatDayTime(next.session.start),
                13f,
                Pal.Text,
                bold = false,
                italic = false,
                lineHeight = 20f,
                maxWidth = contentWidth,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun WeekendWide(
    next: NextRaceSession,
    sessions: List<ScheduledSession>,
    state: WidgetState,
    now: Instant
) {
    val countdown = formatCountdown(now, next.session.start) ?: "LIVE"
    val metrics = widgetMetrics()
    val padH = if (metrics.short) 12 else 14
    val padV = if (metrics.short) 8 else 12
    val contentWidth = metrics.innerWidth(padH)
    val gap = metrics.dim(16f).dp
    val rightWidth = (contentWidth * 0.43f).coerceAtLeast(56f).dp
    val leftWidth = (contentWidth - rightWidth.value - gap.value).coerceAtLeast(40f)
    if (state.offline) {
        DarkCard(paddingHorizontal = padH, paddingVertical = padV) {
            Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                Column(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
                    F1Text(
                        shortRaceName(next.session.grandPrixName),
                        18f,
                        Pal.Text,
                        maxWidth = leftWidth,
                        maxLines = 2,
                        lineHeight = 25f
                    )
                    Spacer(GlanceModifier.defaultWeight())
                    F1Text(
                        countdown,
                        34f,
                        Pal.Accent,
                        lineHeight = 44f,
                        maxWidth = leftWidth,
                        maxLines = 1
                    )
                    Spacer(GlanceModifier.height(1.dp))
                    F1Text(
                        toSessionLabel(next.session.type),
                        11f,
                        Pal.Muted,
                        bold = false,
                        italic = false,
                        lineHeight = 16f,
                        maxWidth = leftWidth,
                        maxLines = 1
                    )
                }
                Spacer(GlanceModifier.width(gap))
                Column(
                    modifier = GlanceModifier.width(rightWidth).fillMaxHeight(),
                    horizontalAlignment = Alignment.Start
                ) {
                    Spacer(GlanceModifier.defaultWeight())
                    NextSessionRows(next, sessions, now, showAll = false, maxWidth = rightWidth.value)
                    Spacer(GlanceModifier.defaultWeight())
                }
            }
            Spacer(GlanceModifier.height(metrics.dim(6f).dp))
            OfflineBar(state.offlineSentence, paddingVertical = 4)
        }
    } else {
        DarkCard(paddingHorizontal = padH, paddingVertical = padV) {
            Row(modifier = GlanceModifier.fillMaxSize()) {
                Column(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
                    F1Text(
                        shortRaceName(next.session.grandPrixName),
                        18f,
                        Pal.Text,
                        maxWidth = leftWidth,
                        maxLines = 2,
                        lineHeight = 25f
                    )
                    Spacer(GlanceModifier.defaultWeight())
                    F1Text(
                        countdown,
                        34f,
                        Pal.Accent,
                        lineHeight = 44f,
                        maxWidth = leftWidth,
                        maxLines = 1
                    )
                    Spacer(GlanceModifier.height(1.dp))
                    F1Text(
                        toSessionLabel(next.session.type),
                        11f,
                        Pal.Muted,
                        bold = false,
                        italic = false,
                        lineHeight = 16f,
                        maxWidth = leftWidth,
                        maxLines = 1
                    )
                }
                Spacer(GlanceModifier.width(gap))
                Column(
                    modifier = GlanceModifier.width(rightWidth).fillMaxHeight(),
                    horizontalAlignment = Alignment.Start
                ) {
                    Spacer(GlanceModifier.defaultWeight())
                    NextSessionRows(next, sessions, now, showAll = true, maxWidth = rightWidth.value)
                    Spacer(GlanceModifier.defaultWeight())
                }
            }
        }
    }
}

@Composable
private fun NextSessionRows(
    next: NextRaceSession,
    sessions: List<ScheduledSession>,
    now: Instant,
    showAll: Boolean,
    maxWidth: Float
) {
    val metrics = widgetMetrics()
    val rows = if (showAll) {
        sessions.take(5)
    } else {
        buildList {
            if (next.session.type != SessionType.RACE) add(next.session)
            sessions.firstOrNull { it.type == SessionType.RACE }?.let { if (it.start != next.session.start) add(it) }
        }
    }
    val gap = (if (showAll) 4f else 6f) * metrics.scale
    Column(modifier = GlanceModifier.fillMaxWidth()) {
        rows.forEachIndexed { index, session ->
            if (index > 0) Spacer(GlanceModifier.height(gap.dp))
            val isNext = session.type == next.session.type && session.start == next.session.start
            val isRace = session.type == SessionType.RACE
            val color = when {
                isNext -> Pal.Accent
                isRace -> Pal.Text
                else -> Pal.Muted
            }
            F1Text(
                text = "${sessionShortLabel(session.type)} · ${formatDayTime(session.start)}",
                size = 13f,
                color = color,
                bold = isNext,
                italic = false,
                lineHeight = 19f,
                maxWidth = maxWidth,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OfflineBar(text: String, paddingVertical: Int = 4) {
    val metrics = widgetMetrics()
    val icon = metrics.dim(12f).toInt().coerceAtLeast(8)
    val gap = metrics.dim(8f)
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(ColorProvider(Color(Pal.Surface)))
            .cornerRadius(12.dp)
            .padding(horizontal = metrics.dim(12f).toInt().coerceAtLeast(6).dp, vertical = paddingVertical.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WidgetIcon(WIcon.CLOUD_OFF, icon.dp, Pal.Secondary)
        Spacer(GlanceModifier.width(gap.dp))
        F1Text(
            text,
            11f,
            Pal.Secondary,
            bold = false,
            italic = false,
            lineHeight = 16f,
            maxWidth = (metrics.innerWidth(12) - icon - gap).coerceAtLeast(32f),
            maxLines = 1
        )
    }
}

@Composable
private fun WeekendTall(next: NextRaceSession, state: WidgetState, now: Instant) {
    val countdown = formatCountdown(now, next.session.start) ?: "LIVE"
    val raceStart = raceStartOf(next.race)
    val nextRow = if (next.session.type != SessionType.RACE) {
        "${sessionShortLabel(next.session.type)} · ${formatDayTime(next.session.start)}"
    } else {
        null
    }
    val metrics = widgetMetrics()
    val pad = 14
    val contentWidth = metrics.innerWidth(pad)
    val mapHeight = metrics.heightFraction(0.48f, pad).coerceAtLeast(36f)
    GradientCard(
        colors = listOf(Pal.RedDeep, Pal.Bg),
        dir = GradientDir.TO_B,
        padding = pad
    ) {
        F1Text(
            shortRaceName(next.session.grandPrixName),
            24f,
            Pal.Text,
            maxWidth = contentWidth,
            maxLines = 2,
            lineHeight = 36f
        )
        Spacer(GlanceModifier.defaultWeight())
        MediaSlot(
            label = if (state.offline) "TRACK MAP (CACHED)" else "TRACK MAP",
            shape = MediaShape.TRACK,
            modifier = GlanceModifier.fillMaxWidth().height(mapHeight.dp),
            labelSize = 11f,
            maxWidth = metrics.innerWidth(pad) * 0.7f
        )
        Spacer(GlanceModifier.defaultWeight())
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            F1Text(
                countdown,
                48f,
                Pal.Text,
                lineHeight = 58f,
                maxWidth = contentWidth * 0.6f,
                maxLines = 1
            )
            Spacer(GlanceModifier.defaultWeight())
            if (nextRow != null) {
                F1Text(
                    nextRow,
                    13f,
                    Pal.Secondary,
                    bold = false,
                    italic = false,
                    lineHeight = 20f,
                    maxWidth = contentWidth * 0.38f,
                    maxLines = 2
                )
            }
        }
        Spacer(GlanceModifier.height(metrics.dim(2f).dp))
        if (raceStart != null) {
            F1Text(
                "Race · ${formatDayTime(raceStart)}",
                13f,
                Pal.Muted,
                bold = false,
                italic = false,
                lineHeight = 20f,
                maxWidth = contentWidth,
                maxLines = 1
            )
        }
        if (state.offline) {
            Spacer(GlanceModifier.height(metrics.dim(8f).dp))
            OfflineBar(state.offlineSentence, paddingVertical = 6)
        }
    }
}

@Composable
private fun OffSeasonWeekend(snapshot: WidgetSnapshot, state: WidgetState, shape: WidgetShape) {
    val drivers = snapshot.driverStandings
    val teams = snapshot.constructorStandings
    when {
        shape.narrow && !shape.tall -> OffSeasonSmall(snapshot, state)
        !shape.tall -> OffSeasonWide(snapshot, state)
        else -> OffSeasonTall(drivers, teams, state)
    }
}

@Composable
private fun OffSeasonSmall(snapshot: WidgetSnapshot, state: WidgetState) {
    val champion = snapshot.driverStandings.firstOrNull()
    val metrics = widgetMetrics()
    val pad = if (metrics.narrow) 10 else 12
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val driver = champion?.driver
    val constructorId = champion?.constructors?.firstOrNull()?.constructorId
    val palette = driverPalette(driver?.driverId, constructorId)
    val helmet = minOf(contentWidth * 0.38f, contentHeight * 0.52f).coerceAtLeast(28f)
    val gap = metrics.dim(4f).coerceAtLeast(2f)
    val textWidth = (contentWidth - helmet - gap).coerceAtLeast(30f)
    HeroCard(
        colors = listOf(heroColor(palette), Pal.Bg),
        dir = GradientDir.TO_BR
    ) {
        WatermarkBackdrop(
            constructorId = constructorId,
            width = (contentWidth * 0.95f).dp,
            height = (contentHeight * 0.95f).dp,
            alignment = Alignment.CenterEnd
        )
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(pad.dp)
        ) {
            F1Text("SEASON OVER", 10f, Pal.Secondary, bold = true, italic = false, lineHeight = 14f, maxWidth = contentWidth, maxLines = 1)
            Spacer(GlanceModifier.defaultWeight())
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    F1Text("CHAMPION", 10f, palette.tint, bold = true, italic = false, lineHeight = 14f, maxWidth = textWidth, maxLines = 1)
                    Spacer(GlanceModifier.height(metrics.dim(2f).dp))
                    F1Text(
                        driver?.let { driverName(it) } ?: "—",
                        24f,
                        Pal.Text,
                        lineHeight = 26f,
                        maxWidth = textWidth,
                        maxLines = 1
                    )
                    Spacer(GlanceModifier.height(metrics.dim(2f).dp))
                    F1Text("${champion?.points ?: "0"} pts", 12f, Pal.Secondary, bold = false, italic = false, lineHeight = 16f, maxWidth = textWidth, maxLines = 1)
                }
                Spacer(GlanceModifier.width(gap.dp))
                DriverHelmetImage(
                    driverId = driver?.driverId,
                    size = helmet.dp,
                    fallbackLabel = "DRV"
                )
            }
            Spacer(GlanceModifier.defaultWeight())
            if (state.offline) {
                OfflineIndicator(
                    state.offlineUpdated,
                    Pal.Muted,
                    10,
                    metrics.dim(12f).toInt().coerceAtLeast(8)
                )
            } else {
                F1Text("Next race date TBA", 11f, Pal.Muted, bold = false, italic = false, lineHeight = 16f, maxWidth = contentWidth, maxLines = 2)
            }
        }
    }
}

@Composable
private fun OffSeasonWide(snapshot: WidgetSnapshot, state: WidgetState) {
    val championDriver = snapshot.driverStandings.firstOrNull()
    val championTeam = snapshot.constructorStandings.firstOrNull()
    val metrics = widgetMetrics()
    val padH = 14
    val padV = if (metrics.short) 8 else 12
    val contentWidth = metrics.innerWidth(padH)
    val contentHeight = metrics.innerHeight(padV)
    val compact = contentHeight < 100f
    val gap = metrics.dim(16f).dp
    val rightWidth = (contentWidth * 0.43f).coerceAtLeast(56f).dp
    val leftWidth = (contentWidth - rightWidth.value - gap.value).coerceAtLeast(40f)
    DarkCard(paddingHorizontal = padH, paddingVertical = padV) {
        Row(modifier = GlanceModifier.fillMaxSize()) {
            Column(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
                F1Text("Season over", 18f, Pal.Text, lineHeight = 27f, maxWidth = leftWidth, maxLines = 1)
                Spacer(GlanceModifier.defaultWeight())
                F1Text(
                    "See you next season",
                    22f,
                    Pal.Accent,
                    lineHeight = 28f,
                    maxWidth = leftWidth,
                    maxLines = 2
                )
                Spacer(GlanceModifier.defaultWeight())
                if (state.offline) {
                    OfflineIndicator(
                        state.offlineUpdated,
                        Pal.Muted,
                        10,
                        metrics.dim(12f).toInt().coerceAtLeast(8)
                    )
                } else {
                    F1Text("NEXT RACE DATE TBA", 11f, Pal.Muted, bold = false, italic = false, lineHeight = 16f, maxWidth = leftWidth, maxLines = 2)
                }
            }
            Spacer(GlanceModifier.width(gap))
            Column(modifier = GlanceModifier.width(rightWidth).fillMaxHeight()) {
                Spacer(GlanceModifier.defaultWeight())
                val driver = championDriver?.driver
                val teamId = championTeam?.constructor?.constructorId
                val driverHelmet = minOf(rightWidth.value * 0.34f, metrics.dim(52f), contentHeight * 0.28f).coerceAtLeast(18f)
                val carWidth = minOf(rightWidth.value * 0.52f, metrics.dim(96f)).coerceAtLeast(32f)
                val carHeight = (carWidth / 4.44f).coerceAtLeast(8f)
                val textGap = metrics.dim(4f).coerceAtLeast(1f)
                val rowGap = metrics.dim(if (compact) 1f else 4f).coerceAtLeast(1f)
                val driverTextWidth = (rightWidth.value - driverHelmet - textGap).coerceAtLeast(28f)
                val teamTextWidth = (rightWidth.value - carWidth - textGap).coerceAtLeast(28f)
                F1Text("CHAMPIONS", if (compact) 10f else 11f, Pal.Accent, bold = true, italic = false, lineHeight = if (compact) 14f else 16f, maxWidth = rightWidth.value, maxLines = 1)
                Spacer(GlanceModifier.height(rowGap.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DriverHelmetImage(
                        driverId = driver?.driverId,
                        size = driverHelmet.dp,
                        fallbackLabel = "DRV"
                    )
                    Spacer(GlanceModifier.width(textGap.dp))
                    if (compact) {
                        F1Text(
                            "${driver?.let { driverName(it) } ?: "—"} · ${championDriver?.points ?: "0"} pts",
                            13f,
                            Pal.Text,
                            bold = true,
                            italic = false,
                            lineHeight = 18f,
                            maxWidth = driverTextWidth,
                            maxLines = 1
                        )
                    } else {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            F1Text(
                                driver?.let { driverName(it) } ?: "—",
                                14f,
                                Pal.Text,
                                bold = true,
                                italic = false,
                                lineHeight = 21f,
                                maxWidth = driverTextWidth,
                                maxLines = 1
                            )
                            F1Text(
                                "${championDriver?.points ?: "0"} pts",
                                13f,
                                Pal.Muted,
                                bold = false,
                                italic = false,
                                lineHeight = 20f,
                                maxWidth = driverTextWidth,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(GlanceModifier.height(rowGap.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TeamCarImage(
                        constructorId = teamId,
                        modifier = GlanceModifier.width(carWidth.dp).height(carHeight.dp)
                    )
                    Spacer(GlanceModifier.width(textGap.dp))
                    if (compact) {
                        F1Text(
                            "${championTeam?.constructor?.name ?: "—"} · ${championTeam?.points ?: "0"} pts",
                            13f,
                            Pal.Text,
                            bold = true,
                            italic = false,
                            lineHeight = 18f,
                            maxWidth = teamTextWidth,
                            maxLines = 1
                        )
                    } else {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            F1Text(
                                championTeam?.constructor?.name ?: "—",
                                14f,
                                Pal.Text,
                                bold = true,
                                italic = false,
                                lineHeight = 21f,
                                maxWidth = teamTextWidth,
                                maxLines = 1
                            )
                            F1Text(
                                "${championTeam?.points ?: "0"} pts",
                                13f,
                                Pal.Muted,
                                bold = false,
                                italic = false,
                                lineHeight = 20f,
                                maxWidth = teamTextWidth,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(GlanceModifier.defaultWeight())
            }
        }
    }
}

@Composable
private fun OffSeasonTall(
    drivers: List<com.example.f1widget.data.DriverStanding>,
    teams: List<com.example.f1widget.data.ConstructorStanding>,
    state: WidgetState
) {
    val metrics = widgetMetrics()
    val pad = 14
    val contentWidth = metrics.innerWidth(pad)
    GradientCard(
        colors = listOf(Pal.DeepBlue, Pal.Bg),
        dir = GradientDir.TO_B,
        padding = pad
    ) {
        F1Text("Final standings", 24f, Pal.Text, lineHeight = 36f, maxWidth = contentWidth, maxLines = 2)
        Spacer(GlanceModifier.defaultWeight())
        Column {
            F1Text("DRIVERS", 11f, Pal.LightBlue, bold = true, italic = false, lineHeight = 16f, maxWidth = contentWidth, maxLines = 1)
            Spacer(GlanceModifier.height(metrics.dim(8f).dp))
            val leaderHelmet = minOf(metrics.dim(64f), contentWidth * 0.18f).coerceAtLeast(26f)
            val leaderGap = metrics.dim(4f).coerceAtLeast(2f)
            val leaderTextWidth = (contentWidth - leaderHelmet - leaderGap).coerceAtLeast(40f)
            drivers.take(3).forEachIndexed { index, standing ->
                if (index > 0) Spacer(GlanceModifier.height(metrics.dim(8f).dp))
                val pos = positionOf(standing.position, standing.positionText)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (index == 0) {
                        DriverHelmetImage(
                            driverId = standing.driver.driverId,
                            size = leaderHelmet.dp,
                            fallbackLabel = "DRV"
                        )
                        Spacer(GlanceModifier.width(leaderGap.dp))
                    }
                    F1Text(
                        text = "$pos · ${driverName(standing.driver)} · ${standing.points}",
                        size = if (index == 0) 18f else 14f,
                        color = Pal.Text,
                        bold = index == 0,
                        italic = false,
                        lineHeight = if (index == 0) 27f else 21f,
                        maxWidth = if (index == 0) leaderTextWidth else contentWidth,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(GlanceModifier.defaultWeight())
        Column {
            F1Text("TEAMS", 11f, Pal.Gold, bold = true, italic = false, lineHeight = 16f, maxWidth = contentWidth, maxLines = 1)
            Spacer(GlanceModifier.height(metrics.dim(8f).dp))
            val leaderCarWidth = minOf(metrics.dim(96f), contentWidth * 0.32f).coerceAtLeast(36f)
            val leaderCarHeight = (leaderCarWidth / 4.44f).coerceAtLeast(10f)
            val leaderGap = metrics.dim(4f).coerceAtLeast(2f)
            val leaderTextWidth = (contentWidth - leaderCarWidth - leaderGap).coerceAtLeast(40f)
            teams.take(2).forEachIndexed { index, standing ->
                if (index > 0) Spacer(GlanceModifier.height(metrics.dim(8f).dp))
                val pos = positionOf(standing.position, standing.positionText)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (index == 0) {
                        TeamCarImage(
                            constructorId = standing.constructor.constructorId,
                            modifier = GlanceModifier.width(leaderCarWidth.dp).height(leaderCarHeight.dp)
                        )
                        Spacer(GlanceModifier.width(leaderGap.dp))
                    }
                    F1Text(
                        text = "$pos · ${standing.constructor.name} · ${standing.points}",
                        size = if (index == 0) 18f else 14f,
                        color = Pal.Text,
                        bold = index == 0,
                        italic = false,
                        lineHeight = if (index == 0) 27f else 21f,
                        maxWidth = if (index == 0) leaderTextWidth else contentWidth,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(GlanceModifier.defaultWeight())
        if (state.offline) {
            OfflineIndicator(
                state.offlineUpdated,
                Pal.Muted,
                10,
                metrics.dim(12f).toInt().coerceAtLeast(8)
            )
        } else {
            F1Text("Next race date TBA", 13f, Pal.Muted, bold = false, italic = false, lineHeight = 20f, maxWidth = contentWidth, maxLines = 2)
        }
    }
}
