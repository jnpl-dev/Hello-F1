package com.example.f1widget.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.f1widget.AppTab
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.currentState
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.unit.ColorProvider
import androidx.glance.LocalContext
import com.example.f1widget.data.ConstructorStanding
import com.example.f1widget.data.DriverStanding
import com.example.f1widget.data.Repository
import com.example.f1widget.domain.driverName
import com.example.f1widget.domain.winsText
import com.example.f1widget.work.ensureRefreshScheduled
import java.time.Instant

/** Per widget instance; absent means "follow my favourite". */
val FavouriteChoice = stringPreferencesKey("favourite_choice")

class FavouriteDriverWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = Repository(context)
        val initial = repository.snapshot()
        if (!initial.hasCache) ensureRefreshScheduled(context)
        provideContent {
            val snapshot by repository.snapshots.collectAsState(initial)
            val now = Instant.now()
            val state = WidgetState(snapshot, now)
            val favId = currentState<Preferences>()[FavouriteChoice] ?: snapshot.favouriteDriverId
            val standing = favId?.let { fav ->
                snapshot.driverStandings.firstOrNull { it.driver.driverId == fav }
            }
            TapTarget(context, AppTab.FAVOURITES) {
                val shape = shapeFor(LocalSize.current)
                when {
                    state.loading -> LoadingForShape(shape)
                    state.error -> ErrorForShape(shape, state.errorNoConnection)
                    favId == null -> PickFavouriteCard(
                        label = "MY DRIVER",
                        title = "Pick your driver",
                        message = "Tap to choose your favourite driver in the app.",
                        accent = Pal.LightBlue,
                        state = state,
                        shape = shape
                    )
                    standing == null -> PickFavouriteCard(
                        label = "MY DRIVER",
                        title = "Driver not found",
                        message = "Your saved driver is not in the latest standings. Tap to change it.",
                        accent = Pal.LightBlue,
                        state = state,
                        shape = shape
                    )
                    else -> DriverCard(standing, state, shape)
                }
            }
        }
    }
}

class FavouriteTeamWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = Repository(context)
        val initial = repository.snapshot()
        if (!initial.hasCache) ensureRefreshScheduled(context)
        provideContent {
            val snapshot by repository.snapshots.collectAsState(initial)
            val now = Instant.now()
            val state = WidgetState(snapshot, now)
            val favId = currentState<Preferences>()[FavouriteChoice] ?: snapshot.favouriteConstructorId
            val standing = favId?.let { fav ->
                snapshot.constructorStandings.firstOrNull { it.constructor.constructorId == fav }
            }
            val drivers = if (favId != null) teamDrivers(snapshot.driverStandings, favId) else emptyList()
            TapTarget(context, AppTab.FAVOURITES) {
                val shape = shapeFor(LocalSize.current)
                when {
                    state.loading -> LoadingForShape(shape)
                    state.error -> ErrorForShape(shape, state.errorNoConnection)
                    favId == null -> PickFavouriteCard(
                        label = "MY TEAM",
                        title = "Pick your team",
                        message = "Tap to choose your favourite team in the app.",
                        accent = Pal.Gold,
                        state = state,
                        shape = shape
                    )
                    standing == null -> PickFavouriteCard(
                        label = "MY TEAM",
                        title = "Team not found",
                        message = "Your saved team is not in the latest standings. Tap to change it.",
                        accent = Pal.Gold,
                        state = state,
                        shape = shape
                    )
                    else -> TeamCard(standing, drivers, state, shape)
                }
            }
        }
    }
}

@Composable
private fun PickFavouriteCard(
    label: String,
    title: String,
    message: String,
    accent: Int,
    state: WidgetState,
    shape: WidgetShape
) {
    val metrics = widgetMetrics()
    if (shape.short) {
        val pad = 10
        val contentWidth = metrics.innerWidth(pad)
        DarkCard(
            padding = pad,
            modifier = GlanceModifier.clickable(openApp(LocalContext.current, AppTab.FAVOURITES))
        ) {
            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                F1Text(
                    text = if (shape.narrow) {
                        if (label.contains("TEAM")) "Pick team" else "Pick driver"
                    } else title,
                    size = 16f,
                    color = Pal.Text,
                    lineHeight = 22f,
                    maxWidth = if (shape.narrow) contentWidth * 0.68f else contentWidth * 0.75f,
                    maxLines = 1
                )
                Spacer(GlanceModifier.defaultWeight())
                if (!shape.narrow) {
                    F1Text("Open app", 11f, accent, bold = true, italic = false, lineHeight = 16f, maxLines = 1)
                }
            }
        }
    } else {
        val pad = if (shape.tall) 14 else if (shape.narrow) 10 else 12
        val contentWidth = metrics.innerWidth(pad)
        DarkCard(
            padding = pad,
            modifier = GlanceModifier.clickable(openApp(LocalContext.current, AppTab.FAVOURITES))
        ) {
            F1Text(label, 11f, accent, bold = true, italic = false, lineHeight = 16f, maxWidth = contentWidth, maxLines = 1)
            Spacer(GlanceModifier.height(metrics.dim(4f).dp))
            F1Text(
                text = title,
                size = if (shape.tall) 24f else 20f,
                color = Pal.Text,
                maxWidth = contentWidth,
                maxLines = 2,
                lineHeight = if (shape.tall) 30f else 26f
            )
            Spacer(GlanceModifier.height(metrics.dim(4f).dp))
            F1Text(
                text = message,
                size = 12f,
                color = Pal.Muted,
                bold = false,
                italic = false,
                maxWidth = contentWidth,
                maxLines = 3,
                lineHeight = 17f
            )
            Spacer(GlanceModifier.defaultWeight())
            F1Text("Open app", 12f, accent, bold = true, italic = false, lineHeight = 17f, maxWidth = contentWidth, maxLines = 1)
        }
    }
}

@Composable
private fun DriverCard(standing: DriverStanding, state: WidgetState, shape: WidgetShape) {
    val rank = rankLabel(driverStandingPosition(standing))
    val number = standing.driver.permanentNumber?.takeIf { it.isNotBlank() } ?: "—"
    val family = driverName(standing.driver)
    val team = standing.currentConstructor
    val palette = driverPalette(standing.driver.driverId, team?.constructorId)
    when {
        shape.short && shape.narrow -> DriverPill(
            standing.driver.driverId, team?.constructorId, number, rank, palette, state
        )
        shape.short -> DriverStrip(
            standing.driver.driverId, team?.constructorId, number, family, rank,
            standing.points, palette, state
        )
        shape.tall && shape.narrow -> DriverTall(
            standing.driver.driverId, team?.constructorId, number, family, rank,
            standing.points, palette, state
        )
        shape.tall -> DriverBoard(
            standing.driver.driverId, team?.constructorId, number, family, team?.name ?: "—",
            rank, standing, palette, state
        )
        shape.narrow -> DriverSquare(
            standing.driver.driverId, team?.constructorId, number, family, rank, palette, state
        )
        else -> DriverWide(
            standing.driver.driverId, team?.constructorId, number, family, team?.name ?: "—",
            rank, standing, palette, state
        )
    }
}

@Composable
private fun DriverPill(
    driverId: String,
    constructorId: String?,
    number: String,
    rank: String,
    palette: TeamPalette,
    state: WidgetState
) {
    val metrics = widgetMetrics()
    val padH = metrics.dim(14f).toInt().coerceAtLeast(8)
    val contentWidth = metrics.innerWidth(padH)
    val contentHeight = metrics.innerHeight(0)
    val helmet = minOf(contentHeight * 1.06f, contentWidth * 0.46f).coerceAtLeast(24f)
    val icon = metrics.dim(11f).coerceAtLeast(7f)
    val gap = metrics.dim(4f).coerceAtLeast(1f)
    val rankWidth = contentWidth * 0.22f
    val numberWidth = contentWidth * 0.26f
    HeroCard(
        colors = listOf(heroColor(palette), Pal.Bg),
        dir = GradientDir.TO_R
    ) {
        WatermarkBackdrop(
            constructorId = constructorId,
            width = (helmet * 1.6f).dp,
            height = (contentHeight * 1.4f).dp,
            alignment = Alignment.CenterStart,
            startInset = (helmet * 0.6f).dp + padH.dp
        )
        Row(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = padH.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DriverHelmetImage(
                driverId = driverId,
                size = helmet.dp,
                fallbackLabel = "DRV"
            )
            Spacer(GlanceModifier.width(gap.dp))
            F1Text(number, 24f, Pal.Text, lineHeight = 28f, maxWidth = numberWidth, maxLines = 1)
            Spacer(GlanceModifier.defaultWeight())
            if (state.offline) {
                WidgetIcon(WIcon.CLOUD_OFF, icon.dp, Pal.Secondary)
                Spacer(GlanceModifier.width(metrics.dim(4f).dp))
            }
            F1Text(rank, 20f, Pal.Text, bold = true, italic = false, lineHeight = 26f, maxWidth = rankWidth, maxLines = 1)
        }
    }
}

@Composable
private fun DriverStrip(
    driverId: String,
    constructorId: String?,
    number: String,
    family: String,
    rank: String,
    points: String,
    palette: TeamPalette,
    state: WidgetState
) {
    val metrics = widgetMetrics()
    val pad = 10
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val helmet = minOf(contentHeight * 1.06f, contentWidth * 0.20f).coerceAtLeast(26f)
    val gap = metrics.dim(8f)
    val icon = metrics.dim(11f).coerceAtLeast(7f)
    val iconReserve = if (state.offline) icon + metrics.dim(4f) else 0f
    val rankWidth = contentWidth * 0.28f
    val nameWidth = (contentWidth - helmet - gap - metrics.dim(8f) - iconReserve - rankWidth).coerceAtLeast(24f)
    HeroCard(
        colors = listOf(heroColor(palette), Pal.Bg),
        dir = GradientDir.TO_R
    ) {
        WatermarkBackdrop(
            constructorId = constructorId,
            width = (helmet * 1.2f).dp,
            height = (contentHeight * 1.4f).dp,
            alignment = Alignment.CenterStart,
            startInset = (helmet * 0.6f).dp + pad.dp
        )
        Row(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = pad.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DriverHelmetImage(
                driverId = driverId,
                size = helmet.dp,
                fallbackLabel = "DRV"
            )
            Spacer(GlanceModifier.width(gap.dp))
            F1Text(
                text = family,
                size = 19f,
                color = Pal.Text,
                bold = true,
                italic = false,
                lineHeight = 24f,
                maxWidth = nameWidth,
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(GlanceModifier.width(metrics.dim(6f).dp))
            if (state.offline) {
                WidgetIcon(WIcon.CLOUD_OFF, icon.dp, Pal.Secondary)
                Spacer(GlanceModifier.width(metrics.dim(4f).dp))
            }
            F1Text(
                text = "$rank · $points",
                size = 18f,
                color = palette.tint,
                bold = true,
                italic = false,
                lineHeight = 24f,
                maxWidth = rankWidth,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DriverSquare(
    driverId: String,
    constructorId: String?,
    number: String,
    family: String,
    rank: String,
    palette: TeamPalette,
    state: WidgetState
) {
    val metrics = widgetMetrics()
    val pad = 10
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val helmet = minOf(contentWidth * 0.60f, contentHeight * 0.48f).coerceIn(56f, 120f)
    val gap = metrics.dim(4f)
    val numberWidth = contentWidth * 0.30f
    val icon = metrics.dim(11f).coerceAtLeast(7f)
    val nameWidth = (contentWidth - numberWidth - gap - metrics.dim(4f)).coerceAtLeast(24f)
    HeroCard(
        colors = listOf(heroColor(palette), Pal.Bg),
        dir = GradientDir.TO_BR
    ) {
        WatermarkBackdrop(
            constructorId = constructorId,
            width = helmet.dp,
            height = helmet.dp,
            alignment = Alignment.BottomEnd,
            endInset = (helmet * 0.65f).dp
        )
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(pad.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    F1Text(
                        text = "MY DRIVER",
                        size = 10f,
                        color = palette.tint,
                        bold = true,
                        italic = false,
                        lineHeight = 14f,
                        maxWidth = nameWidth,
                        maxLines = 1
                    )
                    F1Text(
                        text = family,
                        size = 18f,
                        color = Pal.Text,
                        bold = true,
                        italic = false,
                        lineHeight = 22f,
                        maxWidth = nameWidth,
                        maxLines = 1
                    )
                }
                Spacer(GlanceModifier.width(gap.dp))
                if (state.offline) {
                    WidgetIcon(WIcon.CLOUD_OFF, icon.dp, Pal.Secondary)
                    Spacer(GlanceModifier.width(metrics.dim(3f).dp))
                }
                F1Text(number, 32f, Pal.Text, lineHeight = 34f, maxWidth = numberWidth, maxLines = 1)
            }
            Spacer(GlanceModifier.defaultWeight())
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    F1Text(
                        text = "RANK",
                        size = 9f,
                        color = Pal.Muted,
                        bold = false,
                        italic = false,
                        lineHeight = 12f,
                        maxWidth = contentWidth * 0.34f,
                        maxLines = 1
                    )
                    F1Text(
                        text = rank,
                        size = 30f,
                        color = palette.tint,
                        bold = true,
                        italic = false,
                        lineHeight = 32f,
                        maxWidth = contentWidth * 0.34f,
                        maxLines = 1
                    )
                }
                Spacer(GlanceModifier.width(gap.dp))
                DriverHelmetImage(
                    driverId = driverId,
                    size = helmet.dp,
                    fallbackLabel = "DRV"
                )
            }
        }
    }
}

@Composable
private fun DriverWide(
    driverId: String,
    constructorId: String?,
    number: String,
    family: String,
    team: String,
    rank: String,
    standing: DriverStanding,
    palette: TeamPalette,
    state: WidgetState
) {
    val metrics = widgetMetrics()
    val pad = 12
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val gap = metrics.dim(8f)
    val helmet = minOf(contentHeight * 0.88f, contentWidth * 0.34f).coerceIn(64f, 124f)
    val leftWidth = (contentWidth - helmet - gap).coerceAtLeast(40f)
    val icon = metrics.dim(11f).coerceAtLeast(7f)
    val iconReserve = if (state.offline) icon + metrics.dim(4f) else 0f
    val labelWidth = (leftWidth - iconReserve).coerceAtLeast(24f)
    val rankWidth = leftWidth * 0.36f
    val pointsWidth = (leftWidth - rankWidth - metrics.dim(6f)).coerceAtLeast(24f)
    HeroCard(
        colors = listOf(heroColor(palette), Pal.Bg),
        dir = GradientDir.TO_BR
    ) {
        WatermarkBackdrop(
            constructorId = constructorId,
            width = (helmet * 0.95f).dp,
            height = (helmet * 0.95f).dp,
            alignment = Alignment.CenterEnd,
            endInset = (pad + helmet * 0.65f).dp
        )
        Row(
            modifier = GlanceModifier.fillMaxSize().padding(pad.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    F1Text(
                        text = "MY DRIVER · ${team.uppercase()}",
                        size = 10f,
                        color = palette.tint,
                        bold = true,
                        italic = false,
                        lineHeight = 14f,
                        maxWidth = labelWidth,
                        maxLines = 1
                    )
                    if (state.offline) {
                        Spacer(GlanceModifier.width(metrics.dim(4f).dp))
                        WidgetIcon(WIcon.CLOUD_OFF, icon.dp, Pal.Secondary)
                    }
                }
                Spacer(GlanceModifier.height(metrics.dim(2f).dp))
                F1Text(
                    text = family,
                    size = 28f,
                    color = Pal.Text,
                    lineHeight = 32f,
                    maxWidth = leftWidth,
                    maxLines = 1
                )
                F1Text(number, 24f, palette.tint, lineHeight = 26f, maxWidth = leftWidth, maxLines = 1)
                Spacer(GlanceModifier.defaultWeight())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    F1Text(rank, 44f, Pal.Text, bold = true, italic = false, lineHeight = 46f, maxWidth = rankWidth, maxLines = 1)
                    Spacer(GlanceModifier.width(metrics.dim(6f).dp))
                    F1Text(
                        text = "${standing.points} pts · ${winsText(standing.wins)}",
                        size = 14f,
                        color = Pal.Secondary,
                        bold = false,
                        italic = false,
                        lineHeight = 20f,
                        maxWidth = pointsWidth,
                        maxLines = 1
                    )
                }
            }
            Spacer(GlanceModifier.width(gap.dp))
            DriverHelmetImage(
                driverId = driverId,
                size = helmet.dp,
                fallbackLabel = "DRV"
            )
        }
    }
}

@Composable
private fun DriverTall(
    driverId: String,
    constructorId: String?,
    number: String,
    family: String,
    rank: String,
    points: String,
    palette: TeamPalette,
    state: WidgetState
) {
    val metrics = widgetMetrics()
    val pad = 12
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val compact = contentHeight < 170f
    val helmet = minOf(contentWidth * 0.76f, contentHeight * 0.32f).coerceIn(64f, 140f)
    val icon = metrics.dim(11f).coerceAtLeast(7f)
    val labelWidth = (contentWidth - if (state.offline) icon * 2f else 0f).coerceAtLeast(24f)
    HeroCard(
        colors = listOf(heroColor(palette), Pal.Bg),
        dir = GradientDir.TO_B
    ) {
        WatermarkBackdrop(
            constructorId = constructorId,
            width = (contentWidth * 0.42f).dp,
            height = (contentWidth * 0.42f).dp,
            alignment = Alignment.TopEnd,
            topInset = 10.dp
        )
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(pad.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                F1Text(
                    text = "MY DRIVER",
                    size = 10f,
                    color = palette.tint,
                    bold = true,
                    italic = false,
                    lineHeight = 14f,
                    maxWidth = labelWidth,
                    maxLines = 1
                )
                if (state.offline) {
                    Spacer(GlanceModifier.defaultWeight())
                    WidgetIcon(WIcon.CLOUD_OFF, icon.dp, Pal.Secondary)
                }
            }
            F1Text(
                text = number,
                size = if (compact) 42f else 60f,
                color = Pal.Text,
                lineHeight = if (compact) 44f else 62f,
                maxWidth = contentWidth,
                maxLines = 1
            )
            Spacer(GlanceModifier.defaultWeight())
            DriverHelmetImage(
                driverId = driverId,
                size = helmet.dp,
                fallbackLabel = "DRV"
            )
            Spacer(GlanceModifier.defaultWeight())
            F1Text(
                text = family,
                size = if (compact) 20f else 22f,
                color = Pal.Text,
                lineHeight = if (compact) 24f else 28f,
                maxWidth = contentWidth,
                maxLines = if (compact) 1 else 2
            )
            Spacer(GlanceModifier.height(metrics.dim(2f).dp))
            F1Text(
                text = "$rank · $points pts",
                size = 13f,
                color = palette.tint,
                bold = true,
                italic = false,
                lineHeight = 18f,
                maxWidth = contentWidth,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DriverBoard(
    driverId: String,
    constructorId: String?,
    number: String,
    family: String,
    team: String,
    rank: String,
    standing: DriverStanding,
    palette: TeamPalette,
    state: WidgetState
) {
    val metrics = widgetMetrics()
    val pad = 12
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val gap = metrics.dim(8f)
    val helmet = minOf(contentWidth * 0.42f, contentHeight * 0.40f).coerceIn(64f, 140f)
    val leftWidth = (contentWidth - helmet - gap).coerceAtLeast(60f)
    val icon = metrics.dim(12f).coerceAtLeast(8f)
    val tileGap = metrics.dim(8f)
    val tileWidth = ((contentWidth - tileGap * 2f) / 3f).coerceAtLeast(24f)
    HeroCard(
        colors = listOf(heroColor(palette), Pal.Bg),
        dir = GradientDir.TO_BR
    ) {
        WatermarkBackdrop(
            constructorId = constructorId,
            width = helmet.dp,
            height = helmet.dp,
            alignment = Alignment.TopEnd,
            topInset = 10.dp,
            endInset = (helmet * 0.65f).dp
        )
        Column(modifier = GlanceModifier.fillMaxSize().padding(pad.dp)) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        F1Text(
                            text = "MY DRIVER · ${team.uppercase()}",
                            size = 11f,
                            color = palette.tint,
                            bold = true,
                            italic = false,
                            lineHeight = 16f,
                            maxWidth = (leftWidth - if (state.offline) icon + metrics.dim(4f) else 0f).coerceAtLeast(24f),
                            maxLines = 1
                        )
                        if (state.offline) {
                            Spacer(GlanceModifier.width(metrics.dim(4f).dp))
                            WidgetIcon(WIcon.CLOUD_OFF, icon.dp, Pal.Secondary)
                        }
                    }
                    Spacer(GlanceModifier.height(metrics.dim(2f).dp))
                    F1Text(family, 30f, Pal.Text, lineHeight = 36f, maxWidth = leftWidth, maxLines = 2)
                    Spacer(GlanceModifier.height(metrics.dim(2f).dp))
                    F1Text(number, 32f, palette.tint, lineHeight = 34f, maxWidth = leftWidth, maxLines = 1)
                }
                Spacer(GlanceModifier.width(gap.dp))
                DriverHelmetImage(
                    driverId = driverId,
                    size = helmet.dp,
                    fallbackLabel = "DRV"
                )
            }
            Spacer(GlanceModifier.height(metrics.dim(4f).dp))
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                DriverStatTile(rank, "RANK", tileWidth, GlanceModifier.defaultWeight())
                Spacer(GlanceModifier.width(tileGap.dp))
                DriverStatTile(standing.points, "POINTS", tileWidth, GlanceModifier.defaultWeight())
                Spacer(GlanceModifier.width(tileGap.dp))
                DriverStatTile(standing.wins, if (standing.wins == "1") "WIN" else "WINS", tileWidth, GlanceModifier.defaultWeight())
            }
        }
    }
}

@Composable
private fun DriverStatTile(
    value: String,
    label: String,
    tileWidth: Float,
    modifier: GlanceModifier = GlanceModifier
) {
    val metrics = widgetMetrics()
    val tileHeight = metrics.dim(56f).coerceAtLeast(24f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(tileHeight.dp)
            .background(ColorProvider(Color(Pal.Surface)))
            .cornerRadius(metrics.dim(12f).toInt().coerceAtLeast(6).dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            F1Text(value, 20f, Pal.Text, lineHeight = 24f, maxWidth = tileWidth * 0.86f, maxLines = 1)
            Spacer(GlanceModifier.height(1.dp))
            F1Text(label, 11f, Pal.Muted, bold = false, italic = false, lineHeight = 16f, maxWidth = tileWidth * 0.86f, maxLines = 1)
        }
    }
}

@Composable
private fun TeamCard(standing: ConstructorStanding, drivers: List<DriverStanding>, state: WidgetState, shape: WidgetShape) {
    val rank = rankLabel(constructorStandingPosition(standing))
    val name = standing.constructor.name
    val constructorId = standing.constructor.constructorId
    val palette = teamPalette(constructorId)
    val code = teamCode(constructorId, name)
    when {
        shape.short && shape.narrow -> TeamPill(constructorId, code, rank, palette, state)
        shape.short -> TeamStrip(constructorId, name, rank, standing.points, palette, state)
        shape.tall && shape.narrow -> TeamTall(constructorId, name, rank, standing.points, palette, state)
        shape.tall -> TeamBoard(constructorId, name, rank, standing, drivers, palette, state)
        shape.narrow -> TeamSquare(constructorId, name, rank, standing.points, palette, state)
        else -> TeamWide(constructorId, name, rank, standing.points, drivers, palette, state)
    }
}

@Composable
private fun TeamPill(
    constructorId: String,
    code: String,
    rank: String,
    palette: TeamPalette,
    state: WidgetState
) {
    val metrics = widgetMetrics()
    val padH = metrics.dim(14f).toInt().coerceAtLeast(8)
    val contentWidth = metrics.innerWidth(padH)
    val contentHeight = metrics.innerHeight(0)
    val carWidth = minOf(contentWidth, contentHeight * 0.56f * 4.44f).coerceAtLeast(32f)
    val carHeight = (carWidth / 4.44f).coerceAtLeast(8f)
    val icon = metrics.dim(11f).coerceAtLeast(7f)
    val rankWidth = contentWidth * 0.24f
    HeroCard(
        colors = listOf(heroColor(palette), Pal.Bg),
        dir = GradientDir.TO_R
    ) {
        WatermarkBackdrop(
            constructorId = constructorId,
            width = (contentWidth * 0.45f).dp,
            height = (contentHeight * 1.5f).dp,
            alignment = Alignment.CenterEnd
        )
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = padH.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                F1Text(
                    text = code,
                    size = 20f,
                    color = Pal.Text,
                    lineHeight = 24f,
                    maxWidth = contentWidth * 0.5f,
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                if (state.offline) {
                    WidgetIcon(WIcon.CLOUD_OFF, icon.dp, Pal.Secondary)
                    Spacer(GlanceModifier.width(metrics.dim(4f).dp))
                }
                F1Text(rank, 20f, Pal.Text, bold = true, italic = false, lineHeight = 24f, maxWidth = rankWidth, maxLines = 1)
            }
            Box(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                contentAlignment = Alignment.Center
            ) {
                TeamCarImage(
                    constructorId = constructorId,
                    modifier = GlanceModifier.width(carWidth.dp).height(carHeight.dp),
                    fallbackLabel = code
                )
            }
        }
    }
}

@Composable
private fun TeamStrip(
    constructorId: String,
    name: String,
    rank: String,
    points: String,
    palette: TeamPalette,
    state: WidgetState
) {
    val metrics = widgetMetrics()
    val pad = 10
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val carWidth = minOf(contentWidth * 0.36f, contentHeight * 4.44f * 0.85f).coerceAtLeast(36f)
    val carHeight = (carWidth / 4.44f).coerceAtLeast(8f)
    val gap = metrics.dim(8f)
    val icon = metrics.dim(11f).coerceAtLeast(7f)
    val iconReserve = if (state.offline) icon + metrics.dim(4f) else 0f
    val rankWidth = contentWidth * 0.27f
    val nameWidth = (contentWidth - carWidth - gap * 2f - iconReserve - rankWidth).coerceAtLeast(24f)
    HeroCard(
        colors = listOf(heroColor(palette), Pal.Bg),
        dir = GradientDir.TO_R
    ) {
        Row(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = pad.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            F1Text(
                text = name,
                size = 20f,
                color = Pal.Text,
                lineHeight = 24f,
                maxWidth = nameWidth,
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(GlanceModifier.width(gap.dp))
            TeamCarImage(
                constructorId = constructorId,
                modifier = GlanceModifier.width(carWidth.dp).height(carHeight.dp),
                fallbackLabel = teamCode(constructorId)
            )
            Spacer(GlanceModifier.width(gap.dp))
            if (state.offline) {
                WidgetIcon(WIcon.CLOUD_OFF, icon.dp, Pal.Secondary)
                Spacer(GlanceModifier.width(metrics.dim(3f).dp))
            }
            F1Text(
                text = "$rank · $points",
                size = 18f,
                color = palette.secondary,
                bold = true,
                italic = false,
                lineHeight = 24f,
                maxWidth = rankWidth,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TeamSquare(
    constructorId: String,
    name: String,
    rank: String,
    points: String,
    palette: TeamPalette,
    state: WidgetState
) {
    val metrics = widgetMetrics()
    val pad = 10
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val carWidth = contentWidth.coerceAtLeast(36f)
    val carHeight = (carWidth / 4.44f).coerceAtLeast(8f)
    val icon = metrics.dim(11f).coerceAtLeast(7f)
    HeroCard(
        colors = listOf(heroColor(palette), Pal.Bg),
        dir = GradientDir.TO_BR
    ) {
        WatermarkBackdrop(
            constructorId = constructorId,
            width = (contentWidth * 0.34f).dp,
            height = (contentWidth * 0.34f).dp,
            alignment = Alignment.TopEnd,
            topInset = 10.dp
        )
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(pad.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                F1Text(
                    text = "MY TEAM · $rank",
                    size = 10f,
                    color = palette.tint,
                    bold = true,
                    italic = false,
                    lineHeight = 14f,
                    maxWidth = (contentWidth - if (state.offline) icon + metrics.dim(4f) else 0f).coerceAtLeast(24f),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                if (state.offline) {
                    WidgetIcon(WIcon.CLOUD_OFF, icon.dp, Pal.Secondary)
                }
            }
            F1Text(
                text = name,
                size = 20f,
                color = Pal.Text,
                lineHeight = 24f,
                maxWidth = contentWidth,
                maxLines = 2
            )
            Spacer(GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TeamCarImage(
                    constructorId = constructorId,
                    modifier = GlanceModifier.width(carWidth.dp).height(carHeight.dp),
                    fallbackLabel = teamCode(constructorId)
                )
            }
            Spacer(GlanceModifier.height(metrics.dim(2f).dp))
            F1Text(
                text = "$points pts",
                size = 26f,
                color = palette.secondary,
                bold = true,
                italic = false,
                lineHeight = 28f,
                maxWidth = contentWidth,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TeamWide(
    constructorId: String,
    name: String,
    rank: String,
    points: String,
    drivers: List<DriverStanding>,
    palette: TeamPalette,
    state: WidgetState
) {
    val metrics = widgetMetrics()
    val pad = 12
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val icon = metrics.dim(11f).coerceAtLeast(7f)
    val iconReserve = if (state.offline) icon + metrics.dim(4f) else 0f
    val pointsWidth = contentWidth * 0.32f
    val nameWidth = (contentWidth - pointsWidth - iconReserve - metrics.dim(6f)).coerceAtLeast(30f)
    val carWidth = minOf(contentWidth * 0.88f, contentHeight * 0.56f * 4.44f)
        .coerceIn(minOf(190f, contentWidth), 300f)
    val carHeight = (carWidth / 4.44f).coerceAtLeast(12f)
    val driversLine = drivers.take(2).joinToString("  ·  ") { "${it.driver.familyName} ${it.points}" }
        .ifEmpty { "No drivers listed" }
    HeroCard(
        colors = listOf(heroColor(palette), Pal.Bg),
        dir = GradientDir.TO_BR
    ) {
        WatermarkBackdrop(
            constructorId = constructorId,
            width = (contentHeight * 0.55f).dp,
            height = (contentHeight * 0.55f).dp,
            alignment = Alignment.TopCenter,
            topInset = 10.dp
        )
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(pad.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    F1Text(
                        text = name,
                        size = 24f,
                        color = Pal.Text,
                        lineHeight = 28f,
                        maxWidth = nameWidth,
                        maxLines = 1
                    )
                    F1Text(
                        text = driversLine,
                        size = 11f,
                        color = Pal.Secondary,
                        bold = false,
                        italic = false,
                        lineHeight = 14f,
                        maxWidth = nameWidth,
                        maxLines = 1
                    )
                }
                if (state.offline) {
                    Spacer(GlanceModifier.width(metrics.dim(4f).dp))
                    WidgetIcon(WIcon.CLOUD_OFF, icon.dp, Pal.Secondary)
                }
                Spacer(GlanceModifier.width(metrics.dim(6f).dp))
                F1Text(
                    text = "$rank · $points pts",
                    size = 18f,
                    color = palette.secondary,
                    bold = true,
                    italic = false,
                    lineHeight = 24f,
                    maxWidth = pointsWidth,
                    maxLines = 1
                )
            }
            Spacer(GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterEnd
            ) {
                TeamCarImage(
                    constructorId = constructorId,
                    modifier = GlanceModifier.width(carWidth.dp).height(carHeight.dp)
                )
            }
        }
    }
}

@Composable
private fun TeamTall(
    constructorId: String,
    name: String,
    rank: String,
    points: String,
    palette: TeamPalette,
    state: WidgetState
) {
    val metrics = widgetMetrics()
    val pad = 12
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val compact = contentHeight < 220f
    val carWidth = contentWidth.coerceAtLeast(36f)
    val carHeight = (carWidth / 4.44f).coerceAtLeast(8f)
    val icon = metrics.dim(11f).coerceAtLeast(7f)
    val labelWidth = (contentWidth - if (state.offline) icon + metrics.dim(4f) else 0f).coerceAtLeast(24f)
    HeroCard(
        colors = listOf(heroColor(palette), Pal.Bg),
        dir = GradientDir.TO_T
    ) {
        WatermarkBackdrop(
            constructorId = constructorId,
            width = (contentWidth * 0.42f).dp,
            height = (contentWidth * 0.42f).dp,
            alignment = Alignment.TopEnd,
            topInset = 10.dp
        )
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(pad.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                F1Text(
                    text = "MY TEAM",
                    size = 10f,
                    color = palette.tint,
                    bold = true,
                    italic = false,
                    lineHeight = 14f,
                    maxWidth = labelWidth,
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                if (state.offline) {
                    WidgetIcon(WIcon.CLOUD_OFF, icon.dp, Pal.Secondary)
                }
            }
            F1Text(
                text = rank,
                size = if (compact) 62f else 92f,
                color = palette.secondary,
                lineHeight = if (compact) 64f else 94f,
                maxWidth = contentWidth,
                maxLines = 1
            )
            Spacer(GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TeamCarImage(
                    constructorId = constructorId,
                    modifier = GlanceModifier.width(carWidth.dp).height(carHeight.dp),
                    fallbackLabel = teamCode(constructorId)
                )
            }
            Spacer(GlanceModifier.height(metrics.dim(4f).dp))
            F1Text(
                text = name,
                size = if (compact) 20f else 24f,
                color = Pal.Text,
                lineHeight = if (compact) 24f else 28f,
                maxWidth = contentWidth,
                maxLines = if (compact) 1 else 2
            )
            Spacer(GlanceModifier.height(metrics.dim(2f).dp))
            F1Text(
                text = "$points pts",
                size = 14f,
                color = Pal.Secondary,
                bold = false,
                italic = false,
                lineHeight = 18f,
                maxWidth = contentWidth,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TeamBoard(
    constructorId: String,
    name: String,
    rank: String,
    standing: ConstructorStanding,
    drivers: List<DriverStanding>,
    palette: TeamPalette,
    state: WidgetState
) {
    val metrics = widgetMetrics()
    val pad = 12
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val icon = metrics.dim(12f).coerceAtLeast(8f)
    val iconReserve = if (state.offline) icon + metrics.dim(4f) else 0f
    val rankWidth = contentWidth * 0.32f
    val nameWidth = (contentWidth - rankWidth - iconReserve - metrics.dim(6f)).coerceAtLeast(30f)
    val carWidth = minOf(contentWidth * 0.98f, contentHeight * 0.46f * 4.44f)
        .coerceIn(minOf(150f, contentWidth), 320f)
    val carHeight = (carWidth / 4.44f).coerceAtLeast(12f)
    val tileGap = metrics.dim(8f)
    val tileWidth = ((contentWidth - tileGap) / 2f).coerceAtLeast(30f)
    val tileHeight = metrics.dim(120f).coerceAtLeast(76f)
    HeroCard(
        colors = listOf(heroColor(palette), Pal.Bg),
        dir = GradientDir.TO_BR
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(pad.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                F1Text(
                    text = name,
                    size = 30f,
                    color = Pal.Text,
                    lineHeight = 34f,
                    maxWidth = nameWidth,
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                if (state.offline) {
                    Spacer(GlanceModifier.width(metrics.dim(4f).dp))
                    WidgetIcon(WIcon.CLOUD_OFF, icon.dp, Pal.Secondary)
                }
                Spacer(GlanceModifier.width(metrics.dim(6f).dp))
                F1Text(
                    text = "$rank · ${standing.points} pts",
                    size = 20f,
                    color = palette.secondary,
                    bold = true,
                    italic = false,
                    lineHeight = 26f,
                    maxWidth = rankWidth,
                    maxLines = 1
                )
            }
            Box(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                contentAlignment = Alignment.Center
            ) {
                WatermarkBackdrop(
                    constructorId = constructorId,
                    width = (contentWidth * 0.82f).dp,
                    height = (contentHeight * 0.4f).dp,
                    alignment = Alignment.CenterEnd
                )
                TeamCarImage(
                    constructorId = constructorId,
                    modifier = GlanceModifier.width(carWidth.dp).height(carHeight.dp)
                )
            }
            Spacer(GlanceModifier.height(metrics.dim(6f).dp))
            val shown = drivers.take(2)
            if (shown.isEmpty()) {
                F1Text("No drivers listed", 11f, Pal.Muted, bold = false, italic = false, lineHeight = 16f, maxWidth = contentWidth, maxLines = 1)
            } else {
                Row(
                    modifier = GlanceModifier.fillMaxWidth().height(tileHeight.dp)
                ) {
                    shown.forEachIndexed { index, driver ->
                        if (index > 0) Spacer(GlanceModifier.width(tileGap.dp))
                        TeamDriverTile(
                            standing = driver,
                            constructorId = constructorId,
                            tileWidth = tileWidth,
                            modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamDriverTile(
    standing: DriverStanding,
    constructorId: String,
    tileWidth: Float,
    modifier: GlanceModifier = GlanceModifier
) {
    val metrics = widgetMetrics()
    val helmet = minOf(metrics.dim(74f), tileWidth * 0.44f).coerceAtLeast(24f)
    Box(
        modifier = modifier
            .background(ColorProvider(Color(Pal.Surface)))
            .cornerRadius(metrics.dim(16f).toInt().coerceAtLeast(8).dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            DriverHelmetImage(
                driverId = standing.driver.driverId,
                size = helmet.dp,
                fallbackLabel = "DRV"
            )
            Spacer(GlanceModifier.height(metrics.dim(4f).dp))
            F1Text(
                text = standing.driver.familyName,
                size = 13f,
                color = Pal.Text,
                bold = true,
                italic = false,
                lineHeight = 18f,
                maxWidth = tileWidth * 0.86f,
                maxLines = 1
            )
            Spacer(GlanceModifier.height(metrics.dim(1f).dp))
            F1Text(
                text = "${standing.points} pts",
                size = 11f,
                color = Pal.Muted,
                bold = false,
                italic = false,
                lineHeight = 16f,
                maxWidth = tileWidth * 0.86f,
                maxLines = 1
            )
        }
    }
}
