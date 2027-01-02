package com.example.f1widget.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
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
import androidx.glance.layout.RowScope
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
import com.example.f1widget.data.Race
import com.example.f1widget.data.RaceResult
import com.example.f1widget.data.Repository
import com.example.f1widget.domain.formatDayTime
import com.example.f1widget.domain.raceStartOf
import com.example.f1widget.domain.shortRaceName
import com.example.f1widget.work.ensureRefreshScheduled
import java.time.Instant

class PodiumWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = Repository(context).snapshot()
        if (!snapshot.hasCache) ensureRefreshScheduled(context)
        val now = Instant.now()
        val state = WidgetState(snapshot, now)
        val lastRace = snapshot.lastRace
        val podium = podiumResults(lastRace)
        provideContent {
            val shape = shapeFor(LocalSize.current)
            when {
                state.loading -> LoadingForShape(shape)
                state.error -> ErrorForShape(shape, state.errorNoConnection)
                lastRace == null || podium.isEmpty() -> EmptyDataCard(
                    label = "LAST RACE",
                    title = "No race results yet",
                    message = "Results appear after the chequered flag.",
                    state = state,
                    shape = shape
                )
                shape.short || shape.narrow -> PodiumWinnerCard(lastRace, podium.first(), state)
                else -> PodiumBarsCard(lastRace, podium, state)
            }
        }
    }
}

@Composable
private fun PodiumWinnerCard(race: Race, winner: RaceResult, state: WidgetState) {
    val metrics = widgetMetrics()
    val palette = driverPalette(winner.driver.driverId, winner.constructor.constructorId)
    val pad = metrics.dim(12f).toInt().coerceAtLeast(6)
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val gap = metrics.dim(8f)
    val dateText = raceStartOf(race)?.let(::formatDayTime) ?: race.date

    if (metrics.short) {
        val helmetSize = minOf(contentWidth * 0.28f, contentHeight * 1.08f).coerceAtLeast(24f)
        val leftWidth = (contentWidth - helmetSize - gap).coerceAtLeast(40f)
        val icon = metrics.dim(12f).coerceAtLeast(8f)
        val iconGap = metrics.dim(4f).coerceAtLeast(2f)
        val rightWidth = (leftWidth * 0.36f).coerceAtLeast(28f)
        HeroCard(
            colors = listOf(heroColor(palette), Pal.Bg),
            dir = GradientDir.TO_BR
        ) {
            WatermarkBackdrop(
                constructorId = winner.constructor.constructorId,
                width = (contentWidth * 0.42f).dp,
                height = (contentHeight * 1.8f).dp,
                alignment = Alignment.CenterEnd
            )
            Row(
                modifier = GlanceModifier.fillMaxSize().padding(pad.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        F1Text(
                            text = winner.driver.familyName,
                            size = 22f,
                            color = Pal.Text,
                            lineHeight = 28f,
                            maxWidth = leftWidth * 0.54f,
                            maxLines = 1
                        )
                        Spacer(GlanceModifier.defaultWeight())
                        F1Text(
                            text = shortRaceName(race.raceName),
                            size = 14f,
                            color = Pal.Text,
                            bold = false,
                            italic = false,
                            lineHeight = 21f,
                            maxWidth = leftWidth * 0.42f,
                            maxLines = 1
                        )
                    }
                    Spacer(GlanceModifier.height(metrics.dim(2f).dp))
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        F1Text(
                            text = "LATEST PODIUM",
                            size = 11f,
                            color = Pal.Secondary,
                            bold = true,
                            italic = false,
                            lineHeight = 17f,
                            maxWidth = leftWidth * 0.5f,
                            maxLines = 1
                        )
                        Spacer(GlanceModifier.defaultWeight())
                        if (state.offline) {
                            OfflineIndicator(
                                state.offlineUpdated,
                                Pal.Secondary,
                                10,
                                metrics.dim(12f).toInt().coerceAtLeast(8),
                                modifier = GlanceModifier.width(rightWidth.dp),
                                maxWidth = (rightWidth - icon - iconGap).coerceAtLeast(16f)
                            )
                        } else {
                            F1Text(
                                text = dateText,
                                size = 13f,
                                color = Pal.Muted,
                                bold = false,
                                italic = false,
                                lineHeight = 20f,
                                maxWidth = rightWidth,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(GlanceModifier.width(gap.dp))
                DriverHelmetImage(
                    driverId = winner.driver.driverId,
                    size = helmetSize.dp,
                    fallbackLabel = "DRV"
                )
            }
        }
    } else {
        val compact = contentHeight < 200f
        val helmetSize = minOf(contentWidth * 0.88f, contentHeight * 0.46f).coerceAtLeast(40f)
        val icon = metrics.dim(12f).toInt().coerceAtLeast(8)
        val iconGap = metrics.dim(4f).toInt().coerceAtLeast(2)
        val number = winner.driver.permanentNumber?.takeIf { it.isNotBlank() } ?: ""
        HeroCard(
            colors = listOf(heroColor(palette), Pal.Bg),
            dir = GradientDir.TO_B
        ) {
            WatermarkBackdrop(
                constructorId = winner.constructor.constructorId,
                width = (contentWidth * 0.98f).dp,
                height = (contentHeight * 0.48f).dp,
                alignment = Alignment.Center
            )
            if (number.isNotEmpty()) {
                Box(
                    modifier = GlanceModifier.fillMaxSize().padding(end = metrics.dim(2f).dp),
                    contentAlignment = Alignment.TopEnd
                ) {
                    F1Text(
                        text = number,
                        size = if (compact) 56f else 84f,
                        color = 0x2EFFFFFF,
                        lineHeight = if (compact) 58f else 86f,
                        maxWidth = contentWidth * 0.7f,
                        maxLines = 1
                    )
                }
            }
            Column(
                modifier = GlanceModifier.fillMaxSize().padding(pad.dp)
            ) {
                F1Text(
                    text = "LATEST PODIUM",
                    size = 10f,
                    color = Pal.Accent,
                    bold = true,
                    italic = false,
                    lineHeight = 14f,
                    maxWidth = contentWidth,
                    maxLines = 1
                )
                F1Text(
                    text = winner.driver.familyName,
                    size = if (compact) 22f else 28f,
                    color = Pal.Text,
                    lineHeight = if (compact) 26f else 32f,
                    maxWidth = contentWidth,
                    maxLines = 1
                )
                F1Text(
                    text = shortRaceName(race.raceName),
                    size = 14f,
                    color = Pal.Secondary,
                    bold = false,
                    italic = false,
                    lineHeight = 20f,
                    maxWidth = contentWidth,
                    maxLines = 1
                )
                Spacer(GlanceModifier.defaultWeight())
                Box(
                    modifier = GlanceModifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    DriverHelmetImage(
                        driverId = winner.driver.driverId,
                        size = helmetSize.dp,
                        fallbackLabel = "DRV"
                    )
                }
                Spacer(GlanceModifier.defaultWeight())
                if (state.offline) {
                    OfflineIndicator(
                        state.offlineUpdated,
                        Pal.Secondary,
                        10,
                        icon,
                        maxWidth = (contentWidth - icon - iconGap).coerceAtLeast(16f)
                    )
                } else {
                    F1Text(
                        text = dateText,
                        size = 13f,
                        color = Pal.Muted,
                        bold = false,
                        italic = false,
                        lineHeight = 20f,
                        maxWidth = contentWidth,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun PodiumBarsCard(race: Race, podium: List<RaceResult>, state: WidgetState) {
    val metrics = widgetMetrics()
    val pad = metrics.dim(12f).toInt().coerceAtLeast(6)
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val gap = metrics.dim(8f).toInt().coerceAtLeast(2)
    val barWidth = ((contentWidth - gap * 2f) / 3f).coerceAtLeast(30f)
    val barTextWidth = (barWidth * 0.86f).coerceAtLeast(20f)
    val headerHeight = metrics.dim(18f)
    val offlineHeight = if (state.offline) metrics.dim(15f) else 0f
    val spacing = metrics.dim(4f)
    val remaining = (contentHeight - headerHeight - offlineHeight - spacing * 2f).coerceAtLeast(40f)
    val helmetHeight = (remaining * 0.30f).coerceIn(metrics.dim(22f), metrics.dim(56f))
    val barMaxHeight = (remaining - helmetHeight - metrics.dim(2f)).coerceAtLeast(24f)
    val p1BarHeight = barMaxHeight
    val p2BarHeight = minOf(barMaxHeight, maxOf((36f + 17f) * metrics.scale + 4f, barMaxHeight * 0.66f))
    val p3BarHeight = minOf(barMaxHeight, maxOf((30f + 17f) * metrics.scale + 4f, barMaxHeight * 0.56f))
        val icon = metrics.dim(12f).toInt().coerceAtLeast(8)
        val iconGap = metrics.dim(4f).toInt().coerceAtLeast(2)
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color(Pal.Bg)))
            .cornerRadius(metrics.dim(24f).toInt().coerceAtLeast(8).dp)
            .padding(pad.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().height(headerHeight.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            F1Text(
                text = "LATEST PODIUM",
                size = 11f,
                color = Pal.Accent,
                bold = true,
                italic = false,
                lineHeight = 17f,
                maxWidth = contentWidth * 0.42f,
                maxLines = 1
            )
            Spacer(GlanceModifier.defaultWeight())
            F1Text(
                text = shortRaceName(race.raceName),
                size = 12f,
                color = Pal.Text,
                bold = false,
                italic = false,
                lineHeight = 18f,
                maxWidth = contentWidth * 0.54f,
                maxLines = 1
            )
        }
        if (state.offline) {
            Spacer(GlanceModifier.height(spacing.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(offlineHeight.dp),
                horizontalAlignment = Alignment.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OfflineIndicator(
                    state.offlineUpdated,
                    Pal.Muted,
                    10,
                    metrics.dim(11f).toInt().coerceAtLeast(8),
                    maxWidth = (contentWidth - icon - iconGap).coerceAtLeast(24f)
                )
            }
        }
        Spacer(GlanceModifier.height(spacing.dp))
        Row(
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
            verticalAlignment = Alignment.Bottom
        ) {
            podium.getOrNull(1)?.let {
                PodiumBar(
                    result = it,
                    background = R.drawable.bg_bar_p2,
                    barHeight = p2BarHeight.toInt().coerceAtLeast(24),
                    helmetHeight = helmetHeight,
                    rankSize = 24,
                    rankLine = 36,
                    rankColor = Pal.Bg,
                    textColor = Pal.Bg,
                    maxWidth = barTextWidth
                )
                Spacer(GlanceModifier.width(gap.dp))
            }
            podium.getOrNull(0)?.let {
                PodiumBar(
                    result = it,
                    background = R.drawable.bg_bar_p1,
                    barHeight = p1BarHeight.toInt().coerceAtLeast(24),
                    helmetHeight = helmetHeight,
                    rankSize = 36,
                    rankLine = 54,
                    rankColor = Pal.Text,
                    textColor = Pal.Text,
                    maxWidth = barTextWidth
                )
                if (podium.getOrNull(2) != null) Spacer(GlanceModifier.width(gap.dp))
            }
            podium.getOrNull(2)?.let {
                PodiumBar(
                    result = it,
                    background = R.drawable.bg_bar_p3,
                    barHeight = p3BarHeight.toInt().coerceAtLeast(24),
                    helmetHeight = helmetHeight,
                    rankSize = 20,
                    rankLine = 30,
                    rankColor = Pal.Bg,
                    textColor = Pal.Bg,
                    maxWidth = barTextWidth
                )
            }
        }
    }
}

@Composable
private fun RowScope.PodiumBar(
    result: RaceResult,
    background: Int,
    barHeight: Int,
    helmetHeight: Float,
    rankSize: Int,
    rankLine: Int,
    rankColor: Int,
    textColor: Int,
    maxWidth: Float
) {
    val metrics = widgetMetrics()
    Column(
        modifier = GlanceModifier.defaultWeight(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        DriverHelmetImage(
            driverId = result.driver.driverId,
            size = helmetHeight.dp,
            fallbackLabel = "DRV"
        )
        Spacer(GlanceModifier.height(metrics.dim(2f).dp))
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(barHeight.dp)
                .background(ImageProvider(background), contentScale = ContentScale.FillBounds),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                F1Text(
                    text = rankLabel(result.position),
                    size = rankSize.toFloat(),
                    color = rankColor,
                    bold = true,
                    italic = false,
                    lineHeight = rankLine.toFloat(),
                    maxWidth = maxWidth,
                    maxLines = 1
                )
                F1Text(
                    text = "${result.driver.familyName} · ${result.points}",
                    size = 11f,
                    color = textColor,
                    bold = true,
                    italic = false,
                    lineHeight = 17f,
                    maxWidth = maxWidth,
                    maxLines = 1
                )
            }
        }
    }
}
