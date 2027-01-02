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
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import com.example.f1widget.data.Repository
import com.example.f1widget.domain.SessionType
import com.example.f1widget.domain.formatDayTime
import com.example.f1widget.domain.sessionShortLabel
import com.example.f1widget.domain.shortRaceName
import com.example.f1widget.work.ensureRefreshScheduled
import java.time.Instant
import java.time.LocalDate

class RaceWeekendWidget : GlanceAppWidget() {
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
            val today = LocalDate.now()
            val race = next?.race ?: nextWeekend(snapshot.calendar, today)
            val pending = race?.takeIf { next == null }
                ?.let { "${weekendCountdown(it, today).replaceFirstChar(Char::uppercase)} · Times to be announced" }

            TapTarget(context, AppTab.HOME) {
                val shape = shapeFor(LocalSize.current)
                when {
                    state.loading -> LoadingForShape(shape)
                    state.error -> ErrorForShape(shape, state.errorNoConnection)
                    else -> Timetable(
                        title = race?.let { shortRaceName(it.raceName) } ?: "Race weekend",
                        rows = timetable(race),
                        nextStart = next?.session?.start,
                        pending = pending,
                        track = race?.let(::trackRes),
                        state = state,
                        shape = shape
                    )
                }
            }
        }
    }
}

private fun rowText(row: Pair<SessionType, Instant?>): String =
    "${sessionShortLabel(row.first)} · ${row.second?.let(::formatDayTime) ?: "—"}"

@Composable
private fun Timetable(
    title: String,
    rows: List<Pair<SessionType, Instant?>>,
    nextStart: Instant?,
    pending: String?,
    track: Int?,
    state: WidgetState,
    shape: WidgetShape
) {
    val metrics = widgetMetrics()
    val pad = if (metrics.short || metrics.narrow) 10 else 14
    val width = metrics.innerWidth(pad)
    val icon = metrics.dim(11f).toInt().coerceAtLeast(8)
    val note: @Composable (Float) -> Unit = { maxWidth ->
        if (pending != null) {
            F1Text(pending, 11f, Pal.Secondary, bold = false, italic = false, maxWidth = maxWidth, maxLines = 2, lineHeight = 15f)
        }
        if (state.offline) {
            OfflineIndicator(state.offlineUpdated, Pal.Muted, 10, icon, maxWidth = maxWidth - icon * 2)
        }
    }
    when {
        shape.short -> DarkCard(paddingHorizontal = pad, paddingVertical = 8) {
            val upcoming = rows.firstOrNull { it.second != null && it.second == nextStart } ?: rows.first()
            val summary = listOf(upcoming, rows.last()).distinct().joinToString("   ", transform = ::rowText)
            F1Text(title, 15f, Pal.Text, maxWidth = width, lineHeight = 20f)
            Spacer(GlanceModifier.defaultWeight())
            F1Text(pending ?: summary, 13f, Pal.Secondary, bold = false, italic = false, maxWidth = width, lineHeight = 18f)
        }
        shape.tall -> GradientCard(listOf(Pal.RedDeep, Pal.Bg), GradientDir.TO_B, padding = pad) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    F1Text(title, 24f, Pal.Text, maxWidth = width * 0.6f, maxLines = 2, lineHeight = 32f)
                }
                track?.let { TrackImage(it, width * 0.34f) }
            }
            Spacer(GlanceModifier.defaultWeight())
            SessionRows(rows, nextStart, 18f, 10f, width)
            Spacer(GlanceModifier.defaultWeight())
            note(width)
        }
        shape.narrow -> DarkCard(pad) {
            F1Text(title, 15f, Pal.Text, maxWidth = width, lineHeight = 20f)
            Spacer(GlanceModifier.defaultWeight())
            SessionRows(rows, nextStart, 12f, 1f, width)
            Spacer(GlanceModifier.defaultWeight())
            note(width)
        }
        else -> DarkCard(paddingHorizontal = pad, paddingVertical = 10) {
            val right = width * 0.46f
            Row(modifier = GlanceModifier.fillMaxSize()) {
                Column(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
                    F1Text(title, 20f, Pal.Text, maxWidth = width - right - 12f, maxLines = 2, lineHeight = 27f)
                    Spacer(GlanceModifier.defaultWeight())
                    track?.let {
                        TrackImage(it, minOf(width - right - 12f, metrics.innerHeight(10) * 0.5f))
                        Spacer(GlanceModifier.defaultWeight())
                    }
                    note(width - right - 12f)
                }
                Spacer(GlanceModifier.width(12.dp))
                Column(
                    modifier = GlanceModifier.width(right.dp).fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SessionRows(rows, nextStart, 13f, 3f, right)
                }
            }
        }
    }
}

@Composable
private fun SessionRows(
    rows: List<Pair<SessionType, Instant?>>,
    nextStart: Instant?,
    size: Float,
    gap: Float,
    maxWidth: Float
) {
    val metrics = widgetMetrics()
    // Glance Columns allow 10 children; rows plus spacers stay within 9.
    Column(modifier = GlanceModifier.fillMaxWidth()) {
        rows.take(5).forEachIndexed { index, row ->
            if (index > 0) Spacer(GlanceModifier.height(metrics.dim(gap).dp))
            val isNext = row.second != null && row.second == nextStart
            F1Text(
                rowText(row),
                size,
                when {
                    isNext -> Pal.Accent
                    row.first == SessionType.RACE -> Pal.Text
                    else -> Pal.Muted
                },
                bold = isNext,
                italic = false,
                lineHeight = size * 1.35f,
                maxWidth = maxWidth,
                maxLines = 1
            )
        }
    }
}
