package com.example.f1widget.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.datastore.preferences.core.Preferences
import androidx.glance.currentState
import com.example.f1widget.AppTab
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.LocalContext
import com.example.f1widget.data.ConstructorStanding
import com.example.f1widget.data.DriverStanding
import com.example.f1widget.data.Repository
import com.example.f1widget.domain.driverName
import com.example.f1widget.work.ensureRefreshScheduled
import java.time.Instant

/** My Grid stores both picks in one value, "driver|team"; an empty half follows the app favourite. */
fun myGridChoice(choice: String?): Pair<String?, String?> {
    val parts = choice.orEmpty().split('|')
    return parts[0].ifEmpty { null } to parts.getOrNull(1)?.ifEmpty { null }
}

fun myGridChoiceOf(driverId: String?, teamId: String?): String? =
    if (driverId == null && teamId == null) null else "${driverId.orEmpty()}|${teamId.orEmpty()}"

class MyGridWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = Repository(context)
        val initial = repository.snapshot()
        if (!initial.hasCache) ensureRefreshScheduled(context)
        provideContent {
            val snapshot by repository.snapshots.collectAsState(initial)
            val state = WidgetState(snapshot, Instant.now())
            val (pickedDriver, pickedTeam) = myGridChoice(currentState<Preferences>()[FavouriteChoice])
            val driverId = pickedDriver ?: snapshot.favouriteDriverId
            val teamId = pickedTeam ?: snapshot.favouriteConstructorId
            val driverStanding = driverId?.let { fav ->
                snapshot.driverStandings.firstOrNull { it.driver.driverId == fav }
            }
            val teamStanding = teamId?.let { fav ->
                snapshot.constructorStandings.firstOrNull { it.constructor.constructorId == fav }
            }
            TapTarget(context, AppTab.FAVOURITES) {
                val shape = shapeFor(LocalSize.current)
                when {
                    state.loading -> LoadingForShape(shape)
                    state.error -> ErrorForShape(shape, state.errorNoConnection)
                    driverId == null || teamId == null -> PickMyGridCard(state, shape)
                    driverStanding == null || teamStanding == null -> PickMyGridCard(
                        state,
                        shape,
                        missing = true
                    )
                    else -> MyGridCard(driverStanding, teamStanding, state, shape)
                }
            }
        }
    }
}

@Composable
private fun PickMyGridCard(state: WidgetState, shape: WidgetShape, missing: Boolean = false) {
    val title = if (missing) "Favourites not found" else "Pick your favourites"
    val message = if (missing) {
        "Your saved driver or team is not in the latest standings. Tap to change them."
    } else {
        "Tap to choose your favourite driver and team in the app."
    }
    val metrics = widgetMetrics()
    if (shape.short) {
        val pad = metrics.dim(12f).toInt().coerceAtLeast(6)
        val contentWidth = metrics.innerWidth(pad)
        val gap = metrics.dim(8f)
        val labelWidth = (contentWidth * 0.18f).coerceAtLeast(20f)
        val openWidth = (contentWidth * 0.2f).coerceAtLeast(20f)
        val titleWidth = (contentWidth - labelWidth - openWidth - gap * 2f).coerceAtLeast(24f)
        DarkCard(
            padding = pad,
            modifier = GlanceModifier.clickable(openApp(LocalContext.current, AppTab.FAVOURITES))
        ) {
            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                F1Text("MY GRID", 11f, Pal.Muted, bold = true, italic = false, maxWidth = labelWidth, maxLines = 1)
                Spacer(GlanceModifier.width(gap.dp))
                F1Text(
                    title,
                    size = 15f,
                    color = Pal.Text,
                    modifier = GlanceModifier.defaultWeight(),
                    bold = true,
                    italic = true,
                    lineHeight = 20f,
                    maxWidth = titleWidth,
                    maxLines = 1
                )
                Spacer(GlanceModifier.width(gap.dp))
                F1Text("Open app", 11f, Pal.LightBlue, bold = true, italic = false, maxWidth = openWidth, maxLines = 1)
            }
        }
    } else {
        val tall = shape.tall
        val pad = metrics.dim(if (tall) 16f else 12f).toInt().coerceAtLeast(6)
        val contentWidth = metrics.innerWidth(pad)
        DarkCard(
            padding = pad,
            modifier = GlanceModifier.clickable(openApp(LocalContext.current, AppTab.FAVOURITES))
        ) {
            F1Text("MY GRID", 11f, Pal.LightBlue, bold = true, italic = false, maxWidth = contentWidth, maxLines = 1)
            Spacer(GlanceModifier.height(metrics.dim(4f).dp))
            F1Text(
                text = title,
                size = if (tall) 24f else 20f,
                color = Pal.Text,
                lineHeight = if (tall) 30f else 26f,
                maxWidth = contentWidth,
                maxLines = 2
            )
            Spacer(GlanceModifier.height(metrics.dim(4f).dp))
            F1Text(
                text = message,
                size = 12f,
                color = Pal.Muted,
                lineHeight = 18f,
                maxWidth = contentWidth,
                maxLines = if (tall) 3 else 2,
                bold = false,
                italic = false
            )
            Spacer(GlanceModifier.defaultWeight())
            F1Text("Open app", 12f, Pal.LightBlue, bold = true, italic = false, maxWidth = contentWidth, maxLines = 1)
            if (state.offline) {
                Spacer(GlanceModifier.height(metrics.dim(4f).dp))
                OfflineIndicator(
                    state.offlineUpdated,
                    Pal.Muted,
                    10,
                    metrics.dim(12f).toInt().coerceAtLeast(8)
                )
            }
        }
    }
}

@Composable
private fun MyGridCard(
    driver: DriverStanding,
    team: ConstructorStanding,
    state: WidgetState,
    shape: WidgetShape
) {
    val driverId = driver.driver.driverId
    val teamId = team.constructor.constructorId
    val driverPal = driverPalette(driverId, driver.currentConstructor?.constructorId)
    val teamPal = teamPalette(teamId)
    when {
        shape.short -> MyGridStrip(driver, team, driverPal, teamPal, state)
        shape.tall -> MyGridBoard(driver, team, driverPal, teamPal, state)
        else -> MyGridSplit(driver, team, driverPal, teamPal, state)
    }
}

@Composable
private fun MyGridStrip(
    driver: DriverStanding,
    team: ConstructorStanding,
    driverPal: TeamPalette,
    teamPal: TeamPalette,
    state: WidgetState
) {
    val metrics = widgetMetrics()
    val number = driver.driver.permanentNumber?.takeIf { it.isNotBlank() } ?: "—"
    val driverRank = rankLabel(driverStandingPosition(driver))
    val teamRank = rankLabel(constructorStandingPosition(team))
    val code = teamCode(team.constructor.constructorId, team.constructor.name)
    val driverTeamId = driver.currentConstructor?.constructorId
    val pad = metrics.dim(14f).toInt().coerceAtLeast(8)
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val gap = metrics.dim(6f)
    val icon = metrics.dim(11f).coerceAtLeast(7f)
    val helmet = minOf(contentHeight * 1.06f, contentWidth * 0.20f).coerceAtLeast(26f)
    val carWidth = minOf(contentWidth * 0.24f, contentHeight * 4.44f * 0.55f).coerceAtLeast(36f)
    val carHeight = (carWidth / 4.44f).coerceAtLeast(8f)
    val middleWidth = (contentWidth * 0.12f).coerceAtLeast(28f)
    val sideWidth = ((contentWidth - middleWidth - gap * 2f - if (state.offline) icon else 0f) / 2f)
        .coerceAtLeast(40f)
    val driverTextWidth = (sideWidth - helmet - gap).coerceAtLeast(20f)
    val teamTextWidth = (sideWidth - carWidth - gap).coerceAtLeast(20f)
    HeroCard(
        colors = listOf(driverPal.deep, Pal.Bg, teamPal.deep),
        dir = GradientDir.TO_R
    ) {
        WatermarkBackdrop(
            constructorId = driverTeamId,
            width = (helmet * 1.2f).dp,
            height = (contentHeight * 1.4f).dp,
            alignment = Alignment.CenterStart,
            startInset = (pad + helmet * 0.6f).dp
        )
        Row(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = pad.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DriverHelmetImage(
                driverId = driver.driver.driverId,
                size = helmet.dp,
                fallbackLabel = "DRV"
            )
            Spacer(GlanceModifier.width(gap.dp))
            F1Text(
                "$number · $driverRank",
                size = 16f,
                color = Pal.Text,
                lineHeight = 22f,
                maxWidth = driverTextWidth,
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(GlanceModifier.width(gap.dp))
            F1Text("MY GRID", 10f, Pal.Muted, bold = true, italic = false, maxWidth = middleWidth, maxLines = 1)
            Spacer(GlanceModifier.width(gap.dp))
            if (state.offline) {
                WidgetIcon(WIcon.CLOUD_OFF, icon.dp, Pal.Secondary)
                Spacer(GlanceModifier.width(metrics.dim(4f).dp))
            }
            F1Text(
                "$code · $teamRank",
                size = 16f,
                color = Pal.Text,
                lineHeight = 22f,
                maxWidth = teamTextWidth,
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(GlanceModifier.width(gap.dp))
            TeamCarImage(
                constructorId = team.constructor.constructorId,
                modifier = GlanceModifier.width(carWidth.dp).height(carHeight.dp),
                fallbackLabel = code
            )
        }
    }
}

@Composable
private fun MyGridSplit(
    driver: DriverStanding,
    team: ConstructorStanding,
    driverPal: TeamPalette,
    teamPal: TeamPalette,
    state: WidgetState
) {
    val metrics = widgetMetrics()
    val outerPad = metrics.dim(8f).toInt().coerceAtLeast(4)
    val gap = metrics.dim(8f)
    val innerPad = metrics.dim(12f).toInt().coerceAtLeast(6)
    val usableWidth = metrics.innerWidth(outerPad)
    val cardWidth = ((usableWidth - gap) / 2f).coerceAtLeast(40f)
    val cardContentWidth = (cardWidth - innerPad * 2f).coerceAtLeast(24f)
    val outerHeight = metrics.innerHeight(outerPad)
    val cardContentHeight = (outerHeight - innerPad * 2f).coerceAtLeast(24f)
    val photo = minOf(cardContentWidth * 0.48f, cardContentHeight * 0.78f).coerceAtLeast(24f)
    val driverTextWidth = (cardContentWidth - photo - metrics.dim(4f)).coerceAtLeast(22f)
    val teamCarWidth = (cardContentWidth * 0.94f).coerceAtLeast(32f)
    val teamCarHeight = (teamCarWidth / 4.44f).coerceAtLeast(8f)
    val driverTeamId = driver.currentConstructor?.constructorId
    val icon = metrics.dim(11f).coerceAtLeast(7f)
    val corner = metrics.dim(18f).toInt().coerceAtLeast(8)
    val teamPointsRowWidth = (cardContentWidth - if (state.offline) icon + metrics.dim(4f) else 0f)
        .coerceAtLeast(24f)
    DarkCard(padding = outerPad) {
        Row(modifier = GlanceModifier.fillMaxSize()) {
            HeroCard(
                colors = listOf(heroColor(driverPal), driverPal.deep),
                dir = GradientDir.TO_B,
                radius = corner,
                modifier = GlanceModifier.defaultWeight().fillMaxHeight()
            ) {
                WatermarkBackdrop(
                    constructorId = driverTeamId,
                    width = (photo * 0.9f).dp,
                    height = (photo * 0.9f).dp,
                    alignment = Alignment.CenterStart,
                    startInset = (innerPad + photo * 0.65f).dp
                )
                Row(
                    modifier = GlanceModifier.fillMaxSize().padding(innerPad.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DriverHelmetImage(
                        driverId = driver.driver.driverId,
                        size = photo.dp,
                        fallbackLabel = "DRV"
                    )
                    Spacer(GlanceModifier.width(metrics.dim(4f).dp))
                    Column(modifier = GlanceModifier.defaultWeight(), horizontalAlignment = Alignment.End) {
                        F1Text("MY DRIVER", 10f, driverPal.tint, bold = true, italic = false, lineHeight = 14f, maxWidth = driverTextWidth, maxLines = 1)
                        Spacer(GlanceModifier.height(metrics.dim(2f).dp))
                        F1Text(
                            text = driver.driver.familyName,
                            size = 15f,
                            color = Pal.Text,
                            lineHeight = 19f,
                            maxWidth = driverTextWidth,
                            maxLines = 1
                        )
                        Spacer(GlanceModifier.height(metrics.dim(2f).dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            F1Text(
                                "${driver.points}",
                                24f,
                                Pal.Text,
                                lineHeight = 28f,
                                italic = false,
                                maxWidth = (driverTextWidth * 0.65f).coerceAtLeast(16f),
                                maxLines = 1
                            )
                            Spacer(GlanceModifier.width(metrics.dim(4f).dp))
                            F1Text(
                                "pts",
                                11f,
                                Pal.Secondary,
                                bold = false,
                                italic = false,
                                lineHeight = 16f,
                                maxWidth = (driverTextWidth * 0.3f).coerceAtLeast(12f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Spacer(GlanceModifier.width(gap.dp))
            HeroCard(
                colors = listOf(heroColor(teamPal), teamPal.deep),
                dir = GradientDir.TO_B,
                radius = corner,
                modifier = GlanceModifier.defaultWeight().fillMaxHeight()
            ) {
                WatermarkBackdrop(
                    constructorId = team.constructor.constructorId,
                    width = (cardContentWidth * 0.45f).dp,
                    height = (cardContentWidth * 0.45f).dp,
                    alignment = Alignment.TopEnd,
                    topInset = 10.dp
                )
                Column(
                    modifier = GlanceModifier.fillMaxSize().padding(innerPad.dp)
                ) {
                    F1Text("MY TEAM", 10f, teamPal.tint, bold = true, italic = false, lineHeight = 14f, maxWidth = cardContentWidth, maxLines = 1)
                    F1Text(
                        text = team.constructor.name,
                        size = 15f,
                        color = Pal.Text,
                        lineHeight = 19f,
                        maxWidth = cardContentWidth,
                        maxLines = 1
                    )
                    Spacer(GlanceModifier.defaultWeight())
                    Box(
                        modifier = GlanceModifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        TeamCarImage(
                            constructorId = team.constructor.constructorId,
                            modifier = GlanceModifier.width(teamCarWidth.dp).height(teamCarHeight.dp)
                        )
                    }
                    Spacer(GlanceModifier.height(metrics.dim(2f).dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        if (state.offline) {
                            WidgetIcon(WIcon.CLOUD_OFF, icon.dp, Pal.Secondary)
                            Spacer(GlanceModifier.width(metrics.dim(4f).dp))
                        }
                        F1Text(
                            "${team.points}",
                            24f,
                            Pal.Text,
                            lineHeight = 28f,
                            italic = false,
                            maxWidth = (teamPointsRowWidth * 0.65f).coerceAtLeast(16f),
                            maxLines = 1
                        )
                        Spacer(GlanceModifier.width(metrics.dim(4f).dp))
                        F1Text(
                            "pts",
                            11f,
                            Pal.Secondary,
                            bold = false,
                            italic = false,
                            lineHeight = 16f,
                            maxWidth = (teamPointsRowWidth * 0.3f).coerceAtLeast(12f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MyGridBoard(
    driver: DriverStanding,
    team: ConstructorStanding,
    driverPal: TeamPalette,
    teamPal: TeamPalette,
    state: WidgetState
) {
    val metrics = widgetMetrics()
    val number = driver.driver.permanentNumber?.takeIf { it.isNotBlank() } ?: "—"
    val driverRank = rankLabel(driverStandingPosition(driver))
    val teamRank = rankLabel(constructorStandingPosition(team))
    val pad = metrics.dim(12f).toInt().coerceAtLeast(6)
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val half = ((contentHeight - 14f) / 2f).coerceAtLeast(40f)
    val helmet = minOf(half * 0.98f, contentWidth * 0.36f).coerceIn(56f, 115f)
    val helmetUnit = helmet * 1.4f
    val inset = 10f
    val driverText = (contentWidth - helmetUnit - inset).coerceAtLeast(60f)
    val carWidth = minOf(contentWidth * 0.6f, half * 3.2f).coerceIn(minOf(140f, contentWidth), 260f)
    val logo = (half * 0.72f).coerceIn(36f, 90f)
    val teamText = (contentWidth - carWidth - inset).coerceAtLeast(96f)
    val driverTeamId = driver.currentConstructor?.constructorId
    val teamId = team.constructor.constructorId
    // The tall-widget text scale would make these unreadably small, so cancel it.
    val px = 1f / metrics.scale
    HeroCard(
        colors = listOf(driverPal.deep, Pal.Bg, teamPal.deep),
        dir = GradientDir.TO_B
    ) {
        Column(modifier = GlanceModifier.fillMaxSize().padding(pad.dp)) {
            Box(modifier = GlanceModifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                F1Text("MY GRID", 11f * px, Pal.Muted, italic = false, lineHeight = 14f * px, maxWidth = contentWidth)
            }
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = GlanceModifier.width(helmetUnit.dp).height(helmet.dp)) {
                    Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
                        TeamWatermarkImage(driverTeamId, GlanceModifier.width((helmet * 0.85f).dp).height((helmet * 0.85f).dp))
                    }
                    Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                        DriverHelmetImage(driverId = driver.driver.driverId, size = helmet.dp, fallbackLabel = "DRV")
                    }
                }
                Column(
                    modifier = GlanceModifier.defaultWeight().padding(end = inset.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    F1Text("MY DRIVER · $driverRank", 11f * px, driverPal.tint, italic = false, lineHeight = 14f * px, maxWidth = driverText)
                    F1Text(driverName(driver.driver), 19f * px, Pal.Text, lineHeight = 23f * px, maxWidth = driverText)
                    F1Text("$number · ${driver.points} pts", 15f * px, Pal.Secondary, italic = false, lineHeight = 19f * px, maxWidth = driverText)
                }
            }
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = GlanceModifier.defaultWeight().padding(start = inset.dp, bottom = 10.dp)) {
                    F1Text("MY TEAM · $teamRank", 11f * px, teamPal.tint, italic = false, lineHeight = 14f * px, maxWidth = teamText)
                    F1Text(team.constructor.name, 19f * px, Pal.Text, lineHeight = 23f * px, maxWidth = teamText)
                    F1Text("${team.points} pts", 15f * px, Pal.Secondary, italic = false, lineHeight = 19f * px, maxWidth = teamText)
                }
                CarOverLogo(teamId, carWidth = carWidth, logo = logo, logoAlignment = Alignment.TopEnd)
            }
            if (state.offline) {
                OfflineIndicator(state.offlineUpdated, Pal.Muted, 10, metrics.dim(12f).toInt().coerceAtLeast(8))
            }
        }
    }
}
