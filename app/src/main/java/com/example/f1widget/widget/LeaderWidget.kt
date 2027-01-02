package com.example.f1widget.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.f1widget.AppTab
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import com.example.f1widget.data.DriverStanding
import com.example.f1widget.data.Repository
import com.example.f1widget.work.ensureRefreshScheduled
import java.time.Instant

class LeaderWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = Repository(context)
        val initial = repository.snapshot()
        if (!initial.hasCache) ensureRefreshScheduled(context)
        provideContent {
            val snapshot by repository.snapshots.collectAsState(initial)
            val now = Instant.now()
            val state = WidgetState(snapshot, now)
            val next = nextRaceSession(snapshot.races, now)
            val leader = snapshot.driverStandings.firstOrNull()
            TapTarget(context, AppTab.STANDINGS) {
                val shape = shapeFor(LocalSize.current)
                when {
                    state.loading -> LoadingForShape(shape)
                    state.error -> ErrorForShape(shape, state.errorNoConnection)
                    leader == null -> EmptyDataCard(
                        label = "LEADER",
                        title = "Standings unavailable",
                        message = "No drivers' championship standings in the latest data.",
                        state = state,
                        shape = shape
                    )
                    isFinalStandings(next, snapshot.standingsSeason) -> ChampionCard(leader, state)
                    else -> LeaderCard(leader, state)
                }
            }
        }
    }
}

@Composable
private fun LeaderCard(leader: DriverStanding, state: WidgetState) {
    val metrics = widgetMetrics()
    val constructorId = leader.currentConstructor?.constructorId
    val palette = driverPalette(leader.driver.driverId, constructorId)
    val pad = metrics.dim(12f).toInt().coerceAtLeast(6)
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val gap = metrics.dim(6f)
    val textWidth = (contentWidth * 0.48f).coerceAtLeast(34f)
    val helmet = minOf(contentWidth * 0.42f, contentHeight * 0.62f).coerceIn(60f, 130f)
    val icon = metrics.dim(11f).toInt().coerceAtLeast(8)
    val iconGap = metrics.dim(4f).toInt().coerceAtLeast(2)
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
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(pad.dp)
        ) {
            if (state.offline) {
                OfflineIndicator(
                    state.offlineUpdated,
                    Pal.Secondary,
                    10,
                    icon,
                    maxWidth = (contentWidth - icon - iconGap).coerceAtLeast(20f)
                )
            } else {
                F1Text(
                    "LEADER",
                    10f,
                    Pal.Secondary,
                    bold = true,
                    italic = false,
                    lineHeight = 14f,
                    maxWidth = contentWidth,
                    maxLines = 1
                )
            }
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    F1Text(
                        text = rankLabel(driverStandingPosition(leader)),
                        size = 40f,
                        color = Pal.Text,
                        lineHeight = 42f,
                        maxWidth = textWidth,
                        maxLines = 1
                    )
                    F1Text(
                        text = leader.driver.familyName,
                        size = 18f,
                        color = Pal.Text,
                        bold = true,
                        italic = false,
                        lineHeight = 22f,
                        maxWidth = textWidth,
                        maxLines = 1
                    )
                    F1Text(
                        text = "${leader.points} pts",
                        size = 12f,
                        color = Pal.Secondary,
                        bold = false,
                        italic = false,
                        lineHeight = 16f,
                        maxWidth = textWidth,
                        maxLines = 1
                    )
                }
                Spacer(GlanceModifier.width(gap.dp))
                DriverHelmetImage(
                    driverId = leader.driver.driverId,
                    size = helmet.dp,
                    fallbackLabel = "DRV"
                )
            }
        }
    }
}

@Composable
private fun ChampionCard(leader: DriverStanding, state: WidgetState) {
    val metrics = widgetMetrics()
    val constructorId = leader.currentConstructor?.constructorId
    val palette = driverPalette(leader.driver.driverId, constructorId)
    val pad = metrics.dim(12f).toInt().coerceAtLeast(6)
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val gap = metrics.dim(6f)
    val textWidth = (contentWidth * 0.5f).coerceAtLeast(34f)
    val helmet = minOf(contentWidth * 0.42f, contentHeight * 0.66f).coerceIn(60f, 130f)
    val icon = metrics.dim(11f).toInt().coerceAtLeast(8)
    val iconGap = metrics.dim(4f).toInt().coerceAtLeast(2)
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
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(pad.dp)
        ) {
            F1Text(
                "SEASON OVER",
                10f,
                Pal.Secondary,
                bold = true,
                italic = false,
                lineHeight = 14f,
                maxWidth = contentWidth,
                maxLines = 1
            )
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    F1Text(
                        "CHAMPION",
                        10f,
                        Pal.Secondary,
                        bold = false,
                        italic = false,
                        lineHeight = 14f,
                        maxWidth = textWidth,
                        maxLines = 1
                    )
                    Spacer(GlanceModifier.height(metrics.dim(2f).dp))
                    F1Text(
                        text = leader.driver.familyName,
                        size = 24f,
                        color = Pal.Text,
                        lineHeight = 26f,
                        maxWidth = textWidth,
                        maxLines = 1
                    )
                    Spacer(GlanceModifier.height(metrics.dim(2f).dp))
                    F1Text(
                        "${leader.points} pts",
                        12f,
                        Pal.Secondary,
                        bold = false,
                        italic = false,
                        lineHeight = 16f,
                        maxWidth = textWidth,
                        maxLines = 1
                    )
                }
                Spacer(GlanceModifier.width(gap.dp))
                DriverHelmetImage(
                    driverId = leader.driver.driverId,
                    size = helmet.dp,
                    fallbackLabel = "DRV"
                )
            }
            if (state.offline) {
                OfflineIndicator(
                    state.offlineUpdated,
                    Pal.Secondary,
                    9,
                    icon,
                    maxWidth = (contentWidth - icon - iconGap).coerceAtLeast(20f)
                )
            }
        }
    }
}
