package com.example.f1widget.widget

import com.example.f1widget.R
import androidx.glance.LocalContext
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
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import com.example.f1widget.data.Repository
import com.example.f1widget.domain.driverName
import com.example.f1widget.work.ensureRefreshScheduled
import java.time.Instant

private data class StandingRowData(
    val position: String,
    val name: String,
    val points: String,
    val driverId: String? = null,
    val constructorId: String? = null
)

class DriversStandingsWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = Repository(context)
        val initial = repository.snapshot()
        if (!initial.hasCache) ensureRefreshScheduled(context)
        provideContent {
            val snapshot by repository.snapshots.collectAsState(initial)
            val now = Instant.now()
            val state = WidgetState(snapshot, now)
            val offSeason = isFinalStandings(nextRaceSession(snapshot.races, now), snapshot.standingsSeason)
            val rows = snapshot.driverStandings.map {
                StandingRowData(
                    positionOf(it.position, it.positionText),
                    driverName(it.driver),
                    it.points,
                    driverId = it.driver.driverId,
                    constructorId = it.currentConstructor?.constructorId
                )
            }
            TapTarget(context, AppTab.STANDINGS) {
                val shape = shapeFor(LocalSize.current)
                when {
                    state.loading -> LoadingForShape(shape)
                    state.error -> ErrorForShape(shape, state.errorNoConnection)
                    rows.isEmpty() -> EmptyDataCard(
                        label = LocalContext.current.getString(R.string.title_driver_standings),
                        title = "Standings unavailable",
                        message = "No drivers' championship standings in the latest data.",
                        state = state,
                        shape = shape
                    )
                    else -> StandingsCard(
                        label = LocalContext.current.getString(R.string.title_driver_standings),
                        rows = rows,
                        isDrivers = true,
                        offSeason = offSeason,
                        labelColor = if (offSeason) Pal.LightBlue else Pal.Accent,
                        state = state,
                        shape = shape
                    )
                }
            }
        }
    }
}

class TeamsStandingsWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = Repository(context)
        val initial = repository.snapshot()
        if (!initial.hasCache) ensureRefreshScheduled(context)
        provideContent {
            val snapshot by repository.snapshots.collectAsState(initial)
            val now = Instant.now()
            val state = WidgetState(snapshot, now)
            val offSeason = isFinalStandings(nextRaceSession(snapshot.races, now), snapshot.standingsSeason)
            val rows = snapshot.constructorStandings.map {
                StandingRowData(
                    positionOf(it.position, it.positionText),
                    it.constructor.name,
                    it.points,
                    constructorId = it.constructor.constructorId
                )
            }
            TapTarget(context, AppTab.TEAM_STANDINGS) {
                val shape = shapeFor(LocalSize.current)
                when {
                    state.loading -> LoadingForShape(shape)
                    state.error -> ErrorForShape(shape, state.errorNoConnection)
                    rows.isEmpty() -> EmptyDataCard(
                        label = LocalContext.current.getString(R.string.title_team_standings),
                        title = "Standings unavailable",
                        message = "No constructors' championship standings in the latest data.",
                        state = state,
                        shape = shape
                    )
                    else -> StandingsCard(
                        label = LocalContext.current.getString(R.string.title_team_standings),
                        rows = rows,
                        isDrivers = false,
                        offSeason = offSeason,
                        labelColor = if (offSeason) Pal.Gold else Pal.Accent,
                        state = state,
                        shape = shape
                    )
                }
            }
        }
    }
}

@Composable
private fun StandingsCard(
    label: String,
    rows: List<StandingRowData>,
    isDrivers: Boolean,
    offSeason: Boolean,
    labelColor: Int,
    state: WidgetState,
    shape: WidgetShape
) {
    val metrics = widgetMetrics()
    val pad = if (shape.tall) {
        metrics.dim(16f).toInt().coerceAtLeast(8)
    } else {
        metrics.dim(if (shape.narrow) 12f else 14f).toInt().coerceAtLeast(6)
    }
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val showRail = !shape.narrow && rows.isNotEmpty()
    val railWidth = if (showRail) {
        val fraction = when {
            shape.short -> 0.26f
            !isDrivers -> 0.52f
            else -> 0.32f
        }
        (contentWidth * fraction).coerceIn(84f, 200f)
    } else {
        0f
    }
    val railGap = if (showRail) metrics.dim(10f) else 0f
    val rowsWidth = if (showRail) {
        (contentWidth - railWidth - railGap).coerceAtLeast(80f)
    } else {
        contentWidth
    }
    val headerGap = if (shape.short) metrics.dim(2f) else metrics.dim(8f)
    val headerHeight = metrics.text(17f) + headerGap +
        if (shape.tall && offSeason) metrics.text(36f) + metrics.dim(4f) else 0f
    val offlineReserve = if (state.offline && !shape.short) {
        metrics.text(16f)
    } else {
        0f
    }
    val budget = (contentHeight - headerHeight - offlineReserve).coerceAtLeast(1f)
    val cap = when {
        shape.tall -> 10
        shape.short -> 1
        else -> 4
    }
    val shown = mutableListOf<StandingRowData>()
    var used = 0f
    for ((index, row) in rows.take(cap).withIndex()) {
        val line = metrics.text(
            when {
                index == 0 && offSeason -> 27f
                index == 0 -> 24f
                else -> 21f
            }
        )
        val gap = if (index > 0) metrics.dim(6f) else 0f
        if (shown.isNotEmpty() && used + gap + line > budget) break
        used += gap + line
        shown += row
    }
    if (shown.isEmpty()) shown += rows.first()
    val groups = shown.chunked(5)
    DarkCard(pad) {
        Row(modifier = GlanceModifier.fillMaxSize()) {
            Column(
                modifier = GlanceModifier.defaultWeight().fillMaxHeight()
            ) {
                StandingsContent(
                    label = label,
                    labelColor = labelColor,
                    shape = shape,
                    offSeason = offSeason,
                    state = state,
                    shown = shown,
                    groups = groups,
                    headerGap = headerGap,
                    maxWidth = rowsWidth
                )
            }
            if (showRail) {
                Spacer(GlanceModifier.width(railGap.dp))
                StandingsVisualRail(
                    leader = rows.first(),
                    isDrivers = isDrivers,
                    width = railWidth,
                    height = contentHeight,
                    compact = shape.short
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.StandingsContent(
    label: String,
    labelColor: Int,
    shape: WidgetShape,
    offSeason: Boolean,
    state: WidgetState,
    shown: List<StandingRowData>,
    groups: List<List<StandingRowData>>,
    headerGap: Float,
    maxWidth: Float
) {
    val metrics = widgetMetrics()
    if (shape.tall && offSeason) {
        F1Text("Final standings", 24f, Pal.Text, lineHeight = 36f, maxWidth = maxWidth, maxLines = 1)
        Spacer(GlanceModifier.height(metrics.dim(4f).dp))
    }
    if (shape.short) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            F1Text(label, 11f, labelColor, bold = true, italic = false, lineHeight = 17f, maxWidth = maxWidth * 0.8f, maxLines = 1)
            if (state.offline) {
                Spacer(GlanceModifier.defaultWeight())
                Spacer(GlanceModifier.width(metrics.dim(4f).dp))
                WidgetIcon(WIcon.CLOUD_OFF, metrics.dim(11f).coerceAtLeast(8f).dp, Pal.Muted)
            }
        }
    } else {
        F1Text(label, 11f, labelColor, bold = true, italic = false, lineHeight = 17f, maxWidth = maxWidth, maxLines = 1)
    }
    Spacer(GlanceModifier.height(headerGap.dp))
    groups.forEachIndexed { groupIndex, group ->
        if (groupIndex > 0) Spacer(GlanceModifier.height(metrics.dim(6f).dp))
        StandingsRowGroup(
            rows = group,
            startIndex = groupIndex * 5,
            lastIndex = shown.lastIndex,
            offSeason = offSeason,
            maxWidth = maxWidth
        )
    }
    if (state.offline && !shape.short) {
        Spacer(GlanceModifier.defaultWeight())
        OfflineIndicator(
            state.offlineUpdated,
            Pal.Muted,
            10,
            metrics.dim(12f).toInt().coerceAtLeast(8),
            maxWidth = maxWidth
        )
    }
}

@Composable
private fun StandingsVisualRail(
    leader: StandingRowData,
    isDrivers: Boolean,
    width: Float,
    height: Float,
    compact: Boolean
) {
    Box(
        modifier = GlanceModifier.width(width.dp).fillMaxHeight(),
        contentAlignment = Alignment.Center
    ) {
        if (isDrivers) {
            WatermarkBackdrop(
                constructorId = leader.constructorId,
                width = (width * 1.04f).dp,
                height = (height * 1.12f).dp,
                alignment = Alignment.Center
            )
            if (!compact) {
                Box(
                    modifier = GlanceModifier.fillMaxSize(),
                    contentAlignment = Alignment.TopEnd
                ) {
                    F1Text(
                        text = leader.position,
                        size = 86f,
                        color = 0x33FFFFFF,
                        lineHeight = 88f,
                        maxWidth = width * 1.18f,
                        maxLines = 1
                    )
                }
            }
            val helmet = if (compact) {
                minOf(width * 0.70f, height * 0.96f).coerceAtLeast(20f)
            } else {
                minOf(width * 0.94f, height * 0.66f).coerceAtLeast(28f)
            }
            Box(
                modifier = GlanceModifier.fillMaxSize(),
                contentAlignment = if (compact) Alignment.Center else Alignment.BottomEnd
            ) {
                DriverHelmetImage(
                    driverId = leader.driverId,
                    size = helmet.dp,
                    fallbackLabel = "DRV"
                )
            }
        } else {
            val logo = minOf(width * 0.72f, height * if (compact) 0.8f else 0.5f).coerceAtLeast(20f)
            CarOverLogo(leader.constructorId, carWidth = width, logo = logo)
        }
    }
}

@Composable
private fun StandingsRowGroup(
    rows: List<StandingRowData>,
    startIndex: Int,
    lastIndex: Int,
    offSeason: Boolean,
    maxWidth: Float
) {
    val metrics = widgetMetrics()
    Column {
        rows.forEachIndexed { localIndex, row ->
            val index = startIndex + localIndex
            if (localIndex > 0) Spacer(GlanceModifier.height(metrics.dim(6f).dp))
            StandingsRow(
                row = row,
                first = index == 0,
                muted = index == lastIndex,
                offSeason = offSeason,
                maxWidth = maxWidth
            )
        }
    }
}

@Composable
private fun StandingsRow(
    row: StandingRowData,
    first: Boolean,
    muted: Boolean,
    offSeason: Boolean,
    maxWidth: Float
) {
    F1Text(
        text = "${row.position} · ${row.name} · ${row.points}",
        size = when {
            first && offSeason -> 18f
            first -> 16f
            else -> 14f
        },
        color = if (muted && !first) Pal.Muted else Pal.Text,
        bold = first,
        italic = false,
        lineHeight = when {
            first && offSeason -> 27f
            first -> 24f
            else -> 21f
        },
        maxWidth = maxWidth,
        maxLines = 1
    )
}
