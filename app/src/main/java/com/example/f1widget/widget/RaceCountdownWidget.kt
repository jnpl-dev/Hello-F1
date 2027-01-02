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
import com.example.f1widget.R
import com.example.f1widget.data.Repository
import com.example.f1widget.domain.formatCountdown
import com.example.f1widget.domain.formatDayTime
import com.example.f1widget.domain.sessionFullLabel
import com.example.f1widget.domain.sessionPillLabel
import com.example.f1widget.domain.shortRaceName
import com.example.f1widget.work.ensureRefreshScheduled
import java.time.Instant
import java.time.LocalDate
import com.example.f1widget.data.Race

class RaceCountdownWidget : GlanceAppWidget() {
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
            val remaining = next?.let { formatCountdown(now, it.session.start) }
            val live = next != null && !next.session.start.isAfter(now)
            val today = LocalDate.now()
            val weekend = nextWeekend(snapshot.calendar, today)

            TapTarget(context, AppTab.HOME) {
                val shape = shapeFor(LocalSize.current)
                when {
                    state.loading -> LoadingForShape(shape)
                    state.error -> ErrorForShape(shape, state.errorNoConnection)
                    next != null -> WithTrack(next.race) { CountdownCard(next, remaining, live, state, shape) }
                    weekend != null -> WithTrack(weekend) { DaysCard(weekend, today, state, shape) }
                    else -> EmptyDataCard(
                        label = "NEXT RACE",
                        title = "Date to be announced",
                        message = "No upcoming race in the calendar.",
                        state = state,
                        shape = shape
                    )
                }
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
private fun DaysCard(race: Race, today: LocalDate, state: WidgetState, shape: WidgetShape) {
    val metrics = widgetMetrics()
    val pad = if (metrics.narrow || metrics.short) 10 else 12
    val width = metrics.innerWidth(pad)
    val countdown = weekendCountdown(race, today).replaceFirstChar { it.uppercase() }
    ImageCard(
        background = if (state.offline) R.drawable.bg_red_diag_off else R.drawable.bg_red_diag,
        padding = pad
    ) {
        F1Text(shortRaceName(race.raceName), 14f, Pal.Text, maxWidth = width, maxLines = if (shape.short) 1 else 2, lineHeight = 20f)
        Spacer(GlanceModifier.defaultWeight())
        F1Text(countdown, if (shape.short) 18f else 30f, Pal.Text, maxWidth = width, lineHeight = if (shape.short) 22f else 36f)
        if (!shape.short) {
            F1Text(weekendDates(race), 13f, Pal.Text, bold = false, italic = false, maxWidth = width, lineHeight = 18f)
            Spacer(GlanceModifier.defaultWeight())
        }
        F1Text("Times to be announced", 11f, Pal.Secondary, bold = false, italic = false, maxWidth = width, lineHeight = 15f)
        if (state.offline && !shape.short) {
            OfflineIndicator(state.offlineUpdated, Pal.Muted, 10, metrics.dim(12f).toInt().coerceAtLeast(8))
        }
    }
}
