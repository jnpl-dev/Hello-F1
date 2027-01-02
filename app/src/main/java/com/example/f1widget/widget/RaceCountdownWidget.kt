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
import com.example.f1widget.R
import com.example.f1widget.data.Repository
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

        provideContent {
            val shape = shapeFor(LocalSize.current)
            when {
                state.loading -> LoadingForShape(shape)
                state.error -> ErrorForShape(shape, state.errorNoConnection)
                next != null -> CountdownCard(next, remaining, live, state, shape)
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
