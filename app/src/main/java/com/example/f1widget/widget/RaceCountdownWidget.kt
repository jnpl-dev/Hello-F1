package com.example.f1widget.widget

import android.content.Context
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
import com.example.f1widget.R
import com.example.f1widget.data.Repository
import com.example.f1widget.domain.driverName
import com.example.f1widget.domain.formatCountdown
import com.example.f1widget.domain.formatDayTime
import com.example.f1widget.domain.sessionFullLabel
import com.example.f1widget.domain.sessionPillLabel
import com.example.f1widget.domain.shortRaceName
import com.example.f1widget.work.ensureRefreshScheduled
import java.time.Instant

class RaceCountdownWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = Repository(context).snapshot()
        if (!snapshot.hasCache) ensureRefreshScheduled(context)
        val now = Instant.now()
        val state = WidgetState(snapshot, now)
        val next = nextRaceSession(snapshot.races, now)
        val remaining = next?.let { formatCountdown(now, it.session.start) }
        val live = next != null && !next.session.start.isAfter(now)
        val champion = snapshot.driverStandings.firstOrNull()

        provideContent {
            val shape = shapeFor(LocalSize.current)
            when {
                state.loading -> LoadingForShape(shape)
                state.error -> ErrorForShape(shape, state.errorNoConnection)
                next != null -> CountdownCard(next, remaining, live, state, shape)
                else -> OffSeasonCountdown(champion, state, shape)
            }
        }
    }
}

@Composable
private fun CountdownCard(
    next: NextRaceSession,
    remaining: String?,
    live: Boolean,
    state: WidgetState,
    shape: WidgetShape
) {
    val countdown = remaining ?: if (live) "LIVE" else "—"
    val raceName = shortRaceName(next.session.grandPrixName)
    val sessionLabel = sessionPillLabel(next.session.type)
    val fullLabel = sessionFullLabel(next.session.type)
    val timeText = if (live) "LIVE NOW" else formatDayTime(next.session.start)
    val metrics = widgetMetrics()
    if (shape.short) {
        val pad = if (metrics.short) 10 else 12
        if (state.offline) {
            ImageCard(
                background = R.drawable.bg_red_h_off,
                padding = pad
            ) {
                androidx.glance.layout.Box(
                    modifier = GlanceModifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(modifier = GlanceModifier.fillMaxWidth()) {
                        Row(modifier = GlanceModifier.fillMaxWidth()) {
                            F1Text(
                                sessionLabel,
                                13f,
                                Pal.Text,
                                lineHeight = 20f,
                                maxWidth = metrics.innerWidth(pad) * 0.55f,
                                maxLines = 1
                            )
                            Spacer(GlanceModifier.defaultWeight())
                            F1Text(countdown, 20f, Pal.Text, italic = false, lineHeight = 26f, maxLines = 1)
                        }
                        Spacer(GlanceModifier.height(2.dp))
                        F1Text(
                            state.offlineShort,
                            11f,
                            Pal.Secondary,
                            bold = false,
                            italic = false,
                            lineHeight = 16f,
                            maxWidth = metrics.innerWidth(pad),
                            maxLines = 1
                        )
                    }
                }
            }
        } else {
            ImageCard(background = R.drawable.bg_red_h, padding = pad) {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    F1Text(
                        sessionLabel,
                        13f,
                        Pal.Text,
                        lineHeight = 20f,
                        maxWidth = metrics.innerWidth(pad) * 0.55f,
                        maxLines = 1
                    )
                    Spacer(GlanceModifier.defaultWeight())
                    F1Text(countdown, 20f, Pal.Text, italic = false, lineHeight = 26f, maxLines = 1)
                }
            }
        }
    } else {
        val pad = if (metrics.narrow) 10 else 12
        val contentWidth = metrics.innerWidth(pad)
        ImageCard(
            background = if (state.offline) R.drawable.bg_red_diag_off else R.drawable.bg_red_diag,
            padding = pad
        ) {
            F1Text(
                text = raceName,
                size = 14f,
                color = Pal.Text,
                lineHeight = 21f,
                maxWidth = contentWidth,
                maxLines = 2
            )
            Spacer(GlanceModifier.defaultWeight())
            Column {
                F1Text(
                    fullLabel,
                    11f,
                    Pal.Secondary,
                    bold = false,
                    italic = false,
                    lineHeight = 16f,
                    maxWidth = contentWidth,
                    maxLines = 1
                )
                F1Text(
                    text = countdown,
                    size = 34f,
                    color = Pal.Text,
                    lineHeight = if (state.offline) 40f else 42f,
                    maxWidth = contentWidth,
                    maxLines = 1
                )
                Spacer(GlanceModifier.height(2.dp))
                F1Text(
                    timeText,
                    13f,
                    Pal.Text,
                    bold = false,
                    italic = false,
                    lineHeight = 20f,
                    maxWidth = contentWidth,
                    maxLines = 1
                )
            }
            Spacer(GlanceModifier.defaultWeight())
            if (state.offline) {
                OfflineIndicator(
                    text = state.offlineUpdated,
                    color = Pal.Muted,
                    textSize = 11,
                    iconSize = metrics.dim(12f).toInt().coerceAtLeast(8)
                )
            }
        }
    }
}

@Composable
private fun OffSeasonCountdown(
    champion: com.example.f1widget.data.DriverStanding?,
    state: WidgetState,
    shape: WidgetShape
) {
    val metrics = widgetMetrics()
    val driver = champion?.driver
    val constructorId = champion?.constructors?.firstOrNull()?.constructorId
    val palette = driverPalette(driver?.driverId, constructorId)
    if (shape.short) {
        val pad = metrics.dim(10f).toInt().coerceAtLeast(6)
        val contentWidth = metrics.innerWidth(pad)
        val contentHeight = metrics.innerHeight(pad)
        val helmet = minOf(contentWidth * 0.20f, contentHeight * 0.95f).coerceAtLeast(24f)
        val icon = metrics.dim(10f).toInt().coerceAtLeast(7)
        val iconGap = metrics.dim(4f).toInt().coerceAtLeast(2)
        val textWidth = (contentWidth - helmet - metrics.dim(4f)).coerceAtLeast(28f)
        HeroCard(
            colors = listOf(heroColor(palette), palette.deep),
            dir = GradientDir.TO_BR
        ) {
            WatermarkBackdrop(
                constructorId = constructorId,
                width = (contentWidth * 0.5f).dp,
                height = (contentHeight * 0.95f).dp,
                alignment = Alignment.CenterEnd
            )
            Row(
                modifier = GlanceModifier.fillMaxSize().padding(pad.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    F1Text("SEASON OVER", 10f, palette.tint, bold = true, italic = false, lineHeight = 14f, maxWidth = textWidth, maxLines = 1)
                    F1Text(
                        driver?.familyName ?: "—",
                        20f,
                        Pal.Text,
                        lineHeight = 24f,
                        maxWidth = textWidth,
                        maxLines = 1
                    )
                }
                if (state.offline) {
                    Spacer(GlanceModifier.width(metrics.dim(4f).dp))
                    WidgetIcon(WIcon.CLOUD_OFF, icon.dp, Pal.Secondary)
                    Spacer(GlanceModifier.width(iconGap.dp))
                } else {
                    Spacer(GlanceModifier.width(metrics.dim(4f).dp))
                }
                DriverHelmetImage(
                    driverId = driver?.driverId,
                    size = helmet.dp,
                    fallbackLabel = "DRV"
                )
            }
        }
    } else {
        val pad = metrics.dim(12f).toInt().coerceAtLeast(8)
        val contentWidth = metrics.innerWidth(pad)
        val contentHeight = metrics.innerHeight(pad)
        val helmet = minOf(contentWidth * 0.42f, contentHeight * 0.66f).coerceAtLeast(36f)
        val gap = metrics.dim(6f).coerceAtLeast(2f)
        val textWidth = (contentWidth - helmet - gap).coerceAtLeast(34f)
        val icon = metrics.dim(12f).toInt().coerceAtLeast(8)
        val iconGap = metrics.dim(4f).toInt().coerceAtLeast(2)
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
                Row(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        F1Text("CHAMPION", 10f, palette.tint, bold = true, italic = false, lineHeight = 14f, maxWidth = textWidth, maxLines = 1)
                        Spacer(GlanceModifier.height(metrics.dim(2f).dp))
                        F1Text(
                            text = driver?.let(::driverName) ?: "—",
                            size = 24f,
                            color = Pal.Text,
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
                if (state.offline) {
                    OfflineIndicator(
                        state.offlineUpdated,
                        Pal.Muted,
                        10,
                        icon,
                        maxWidth = (contentWidth - icon - iconGap).coerceAtLeast(20f)
                    )
                } else {
                    F1Text("Next race date TBA", 11f, Pal.Muted, bold = false, italic = false, lineHeight = 16f, maxWidth = contentWidth, maxLines = 2)
                }
            }
        }
    }
}


