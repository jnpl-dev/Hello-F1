package com.example.f1widget.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.f1widget.AppTab
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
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
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.unit.ColorProvider
import com.example.f1widget.R
import com.example.f1widget.data.QualifyingResult
import com.example.f1widget.data.Race
import com.example.f1widget.data.Repository
import com.example.f1widget.domain.formatDayTime
import com.example.f1widget.domain.qualifyingStartOf
import com.example.f1widget.domain.raceStartOf
import com.example.f1widget.work.ensureRefreshScheduled
import java.time.Instant
import java.time.LocalDate

class QualifyingGridWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = Repository(context)
        val initial = repository.snapshot()
        if (!initial.hasCache) ensureRefreshScheduled(context)
        provideContent {
            val snapshot by repository.snapshots.collectAsState(initial)
            val now = Instant.now()
            val state = WidgetState(snapshot, now)
            val race = snapshot.qualifyingRace
            val grid = gridResults(race)
            val favId = snapshot.favouriteDriverId
            val raceStart = race?.let(::raceStartOf)
            val qualiStart = race?.let(::qualifyingStartOf)
            TapTarget(context, AppTab.HOME) {
                val shape = shapeFor(LocalSize.current)
                when {
                    state.loading -> LoadingForShape(shape)
                    state.error -> ErrorForShape(shape, state.errorNoConnection)
                    race == null || grid.isEmpty() -> QualifyingPending(race, nextWeekend(snapshot.calendar, LocalDate.now()).takeIf { race == null }, qualiStart, state, shape)
                    else -> QualifyingGrid(race, grid, favId, raceStart, state, shape)
                }
            }
        }
    }
}

@Composable
private fun QualifyingPending(race: Race?, weekend: Race?, qualiStart: Instant?, state: WidgetState, shape: WidgetShape) {
    val metrics = widgetMetrics()
    val time = qualiStart?.let(::formatDayTime)
        ?: weekend?.let { weekendCountdown(it, LocalDate.now()).replaceFirstChar(Char::uppercase) }
        ?: "Time TBA"
    val hint = if (weekend != null) "TIMES TO BE ANNOUNCED" else "APPEARS AFTER QUALIFYING"
    val raceStart = race?.let(::raceStartOf)
    val raceLabel = "Race · ${raceStart?.let(::formatDayTime) ?: "TBA"}"
    if (shape.tall) {
        val pad = metrics.dim(16f).toInt().coerceAtLeast(8)
        val contentWidth = metrics.innerWidth(pad)
        DarkCard(pad) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                F1Text("Starting grid", 18f, Pal.Text, lineHeight = 25f, maxWidth = contentWidth * 0.54f, maxLines = 1)
                Spacer(GlanceModifier.defaultWeight())
                F1Text(
                    raceLabel,
                    13f,
                    Pal.Muted,
                    bold = false,
                    italic = false,
                    lineHeight = 20f,
                    maxWidth = contentWidth * 0.42f,
                    maxLines = 1
                )
            }
            Spacer(GlanceModifier.height(metrics.dim(10f).dp))
            F1Text(time, 34f, Pal.Accent, lineHeight = 42f, maxWidth = contentWidth, maxLines = 1)
            Spacer(GlanceModifier.height(metrics.dim(2f).dp))
            F1Text(
                hint,
                11f,
                Pal.Muted,
                bold = false,
                italic = false,
                lineHeight = 16f,
                maxWidth = contentWidth,
                maxLines = 1
            )
            Spacer(GlanceModifier.height(metrics.dim(8f).dp))
            MediaSlot(
                label = "GRID",
                shape = MediaShape.CAR,
                tone = MediaTone.WHITE,
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                labelSize = 12f,
                maxWidth = contentWidth * 0.4f
            )
            if (state.offline) {
                Spacer(GlanceModifier.height(metrics.dim(6f).dp))
                OfflineIndicator(
                    state.offlineUpdated,
                    Pal.Muted,
                    10,
                    metrics.dim(11f).toInt().coerceAtLeast(8),
                    maxWidth = contentWidth
                )
            }
        }
    } else {
        val pad = metrics.dim(12f).toInt().coerceAtLeast(6)
        val contentWidth = metrics.innerWidth(pad)
        DarkCard(pad) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                F1Text("Front two rows", 18f, Pal.Text, lineHeight = 24f, maxWidth = contentWidth * 0.54f, maxLines = 1)
                Spacer(GlanceModifier.defaultWeight())
                F1Text(
                    raceLabel,
                    13f,
                    Pal.Muted,
                    bold = false,
                    italic = false,
                    lineHeight = 20f,
                    maxWidth = contentWidth * 0.42f,
                    maxLines = 1
                )
            }
            Spacer(GlanceModifier.height(metrics.dim(4f).dp))
            F1Text(time, 34f, Pal.Accent, lineHeight = 42f, maxWidth = contentWidth, maxLines = 1)
            Spacer(GlanceModifier.height(metrics.dim(2f).dp))
            F1Text(
                hint,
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
                    metrics.dim(11f).toInt().coerceAtLeast(8),
                    maxWidth = contentWidth
                )
            }
        }
    }
}

@Composable
private fun QualifyingGrid(
    race: Race,
    grid: List<QualifyingResult>,
    favId: String?,
    raceStart: Instant?,
    state: WidgetState,
    shape: WidgetShape
) {
    val metrics = widgetMetrics()
    val hasFav = favId != null && grid.any { it.driver.driverId == favId }
    val raceLabel = "Race · ${raceStart?.let(::formatDayTime) ?: "TBA"}"
    if (shape.tall) {
        val pad = metrics.dim(16f).toInt().coerceAtLeast(8)
        val contentWidth = metrics.innerWidth(pad)
        val gap = metrics.dim(8f)
        val colWidth = ((contentWidth - gap) / 2f).coerceAtLeast(40f)
        val pillHeight = metrics.dim(40f).toInt().coerceAtLeast(22)
        val pillGap = metrics.dim(6f)
        val pillTextWidth = (colWidth - metrics.dim(10f) * 2f).coerceAtLeast(20f)
        val footerGap = metrics.dim(8f)
        val offlineWidth = if (state.offline) (contentWidth * 0.45f).coerceAtLeast(44f) else 0f
        val favWidth = (contentWidth - offlineWidth - footerGap).coerceAtLeast(20f)
        val icon = metrics.dim(11f).coerceAtLeast(8f)
        val iconGap = metrics.dim(4f).coerceAtLeast(2f)
        DarkCard(pad) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                F1Text("Starting grid", 18f, Pal.Text, lineHeight = 25f, maxWidth = contentWidth * 0.54f, maxLines = 1)
                Spacer(GlanceModifier.defaultWeight())
                F1Text(
                    raceLabel,
                    13f,
                    Pal.Muted,
                    bold = false,
                    italic = false,
                    lineHeight = 20f,
                    maxWidth = contentWidth * 0.42f,
                    maxLines = 1
                )
            }
            Spacer(GlanceModifier.height(gap.dp))
            Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    listOf(0, 2, 4, 6, 8).mapNotNull { grid.getOrNull(it) }.forEachIndexed { index, result ->
                        if (index > 0) Spacer(GlanceModifier.height(pillGap.dp))
                        GridPill(
                            result,
                            favId,
                            height = pillHeight,
                            maxWidth = pillTextWidth,
                            modifier = GlanceModifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(GlanceModifier.width(gap.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Spacer(GlanceModifier.height(metrics.dim(20f).dp))
                    listOf(1, 3, 5, 7, 9).mapNotNull { grid.getOrNull(it) }.forEachIndexed { index, result ->
                        if (index > 0) Spacer(GlanceModifier.height(pillGap.dp))
                        GridPill(
                            result,
                            favId,
                            height = pillHeight,
                            maxWidth = pillTextWidth,
                            modifier = GlanceModifier.fillMaxWidth()
                        )
                    }
                }
            }
            if (hasFav || state.offline) {
                Spacer(GlanceModifier.height(pillGap.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasFav) {
                        F1Text(
                            "Blue outline marks your driver",
                            11f,
                            Pal.Muted,
                            bold = false,
                            italic = false,
                            lineHeight = 16f,
                            maxWidth = favWidth,
                            maxLines = 1
                        )
                    }
                    Spacer(GlanceModifier.defaultWeight())
                    if (state.offline) {
                        OfflineIndicator(
                            state.offlineUpdated,
                            Pal.Muted,
                            10,
                            metrics.dim(11f).toInt().coerceAtLeast(8),
                            maxWidth = (offlineWidth - icon - iconGap).coerceAtLeast(20f)
                        )
                    }
                }
            }
        }
    } else {
        val pad = metrics.dim(12f).toInt().coerceAtLeast(6)
        val contentWidth = metrics.innerWidth(pad)
        val gap = metrics.dim(8f)
        val colWidth = ((contentWidth - gap) / 2f).coerceAtLeast(40f)
        val pillHeight = metrics.dim(36f).toInt().coerceAtLeast(20)
        val pillGap = metrics.dim(6f)
        val pillTextWidth = (colWidth - metrics.dim(10f) * 2f).coerceAtLeast(20f)
        val footerGap = metrics.dim(8f)
        val offlineWidth = if (state.offline) (contentWidth * 0.45f).coerceAtLeast(44f) else 0f
        val favWidth = (contentWidth - offlineWidth - footerGap).coerceAtLeast(20f)
        val icon = metrics.dim(11f).coerceAtLeast(8f)
        val iconGap = metrics.dim(4f).coerceAtLeast(2f)
        DarkCard(pad) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                F1Text("Front two rows", 18f, Pal.Text, lineHeight = 24f, maxWidth = contentWidth * 0.54f, maxLines = 1)
                Spacer(GlanceModifier.defaultWeight())
                F1Text(
                    raceLabel,
                    13f,
                    Pal.Muted,
                    bold = false,
                    italic = false,
                    lineHeight = 20f,
                    maxWidth = contentWidth * 0.42f,
                    maxLines = 1
                )
            }
            Spacer(GlanceModifier.height(gap.dp))
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    grid.getOrNull(0)?.let {
                        GridPill(
                            it,
                            favId,
                            height = pillHeight,
                            maxWidth = pillTextWidth,
                            modifier = GlanceModifier.fillMaxWidth()
                        )
                    }
                    Spacer(GlanceModifier.height(pillGap.dp))
                    grid.getOrNull(2)?.let {
                        GridPill(
                            it,
                            favId,
                            height = pillHeight,
                            maxWidth = pillTextWidth,
                            modifier = GlanceModifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(GlanceModifier.width(gap.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    grid.getOrNull(1)?.let {
                        GridPill(
                            it,
                            favId,
                            height = pillHeight,
                            maxWidth = pillTextWidth,
                            modifier = GlanceModifier.fillMaxWidth()
                        )
                    }
                    Spacer(GlanceModifier.height(pillGap.dp))
                    grid.getOrNull(3)?.let {
                        GridPill(
                            it,
                            favId,
                            height = pillHeight,
                            maxWidth = pillTextWidth,
                            modifier = GlanceModifier.fillMaxWidth()
                        )
                    }
                }
            }
            if (hasFav || state.offline) {
                Spacer(GlanceModifier.height(pillGap.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasFav) {
                        F1Text(
                            "Blue outline marks your driver",
                            11f,
                            Pal.Muted,
                            bold = false,
                            italic = false,
                            lineHeight = 16f,
                            maxWidth = favWidth,
                            maxLines = 1
                        )
                    }
                    Spacer(GlanceModifier.defaultWeight())
                    if (state.offline) {
                        OfflineIndicator(
                            state.offlineUpdated,
                            Pal.Muted,
                            10,
                            metrics.dim(11f).toInt().coerceAtLeast(8),
                            maxWidth = (offlineWidth - icon - iconGap).coerceAtLeast(20f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GridPill(
    result: QualifyingResult,
    favId: String?,
    height: Int,
    maxWidth: Float,
    modifier: GlanceModifier = GlanceModifier
) {
    val metrics = widgetMetrics()
    val isFav = favId != null && result.driver.driverId == favId
    val isWinner = result.position == "1"
    val radius = metrics.dim(12f).toInt().coerceAtLeast(6)
    val helmet = (height * 0.88f).coerceAtLeast(16f)
    val innerGap = metrics.dim(4f).coerceAtLeast(2f)
    val edgePad = metrics.dim(8f).toInt().coerceAtLeast(4)
    val textWidth = (maxWidth - helmet - innerGap * 2f - edgePad * 2f).coerceAtLeast(18f)
    val boxModifier = when {
        isFav -> modifier
            .height(height.dp)
            .background(ImageProvider(R.drawable.pill_fav_outline), contentScale = ContentScale.FillBounds)
        isWinner -> modifier
            .height(height.dp)
            .background(ColorProvider(Color(Pal.Accent)))
            .cornerRadius(radius.dp)
        else -> modifier
            .height(height.dp)
            .background(ColorProvider(Color(Pal.Surface)))
            .cornerRadius(radius.dp)
    }
    Box(modifier = boxModifier, contentAlignment = Alignment.CenterStart) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(horizontal = edgePad.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DriverHelmetImage(
                driverId = result.driver.driverId,
                size = helmet.dp,
                fallbackLabel = "DRV"
            )
            Spacer(GlanceModifier.width(innerGap.dp))
            F1Text(
                text = "${result.position.takeIf { it.isNotBlank() } ?: "—"} · ${result.driver.familyName}",
                size = 12f,
                color = if (isWinner || isFav) Pal.Text else Pal.Secondary,
                bold = isWinner || isFav,
                italic = false,
                lineHeight = 17f,
                maxWidth = textWidth,
                maxLines = 1
            )
        }
    }
}
