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
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.unit.ColorProvider
import com.example.f1widget.R
import com.example.f1widget.data.Race
import com.example.f1widget.data.Repository
import com.example.f1widget.data.WeatherResponse
import com.example.f1widget.domain.DayWeather
import com.example.f1widget.domain.WeatherIcon
import com.example.f1widget.domain.formatDayTime
import com.example.f1widget.domain.formatPercent
import com.example.f1widget.domain.formatTemperature
import com.example.f1widget.domain.raceStartOf
import com.example.f1widget.domain.shortRaceName
import com.example.f1widget.domain.weatherIcon
import com.example.f1widget.work.ensureRefreshScheduled
import java.time.Instant
import java.time.LocalDate

class WeatherWidget : GlanceAppWidget() {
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
            val weekend = if (next == null) nextWeekend(snapshot.calendar, today) else null
            val race = next?.race
            val raceDay = race?.let(::raceDayDate)
            val dayWeather = if (raceDay != null) dayWeatherFor(snapshot.weather, raceDay) else null
            val dates = race?.let(::raceWeekendDates).orEmpty()
            val raceStart = race?.let(::raceStartOf)
            TapTarget(context, AppTab.HOME) {
                val shape = shapeFor(LocalSize.current)
                when {
                    state.loading -> LoadingForShape(shape)
                    state.error -> ErrorForShape(shape, state.errorNoConnection)
                    else -> {
                        val currentRace = race
                        val currentDay = dayWeather
                        if (weekend != null) {
                            EmptyDataCard(
                                label = "WEATHER",
                                title = shortRaceName(weekend.raceName),
                                message = "Weekend ${weekendCountdown(weekend, today)}. Times to be announced.",
                                state = state,
                                shape = shape
                            )
                        } else if (currentRace == null || raceDay == null || currentDay == null) {
                            EmptyDataCard(
                                label = "WEATHER",
                                title = "Forecast unavailable",
                                message = if (currentRace == null) {
                                    "No upcoming race weekend to forecast."
                                } else {
                                    "Weather data arrives closer to the race weekend."
                                },
                                state = state,
                                shape = shape
                            )
                        } else if (shape.narrow) {
                            WeatherSquare(currentDay, raceStart, state)
                        } else {
                            WeatherWide(currentRace, raceDay, dates, snapshot.weather, state)
                        }
                    }
                }
            }
        }
    }
}

private fun iconFor(code: Int?): WIcon = when (weatherIcon(code)) {
    WeatherIcon.SUN -> WIcon.SUN
    WeatherIcon.CLOUD -> WIcon.CLOUD
    WeatherIcon.RAIN -> WIcon.RAIN
}

private fun iconColor(code: Int?): Int = when (weatherIcon(code)) {
    WeatherIcon.SUN -> Pal.Gold
    WeatherIcon.CLOUD -> Pal.Secondary
    WeatherIcon.RAIN -> Pal.LightBlue
}

@Composable
private fun WeatherSquare(day: DayWeather, raceStart: Instant?, state: WidgetState) {
    val metrics = widgetMetrics()
    val pad = metrics.dim(12f).toInt().coerceAtLeast(6)
    val contentWidth = metrics.innerWidth(pad)
    val iconSize = metrics.dim(40f).coerceAtLeast(20f)
    val gap = metrics.dim(8f)
    val tempWidth = (contentWidth - iconSize - gap).coerceAtLeast(30f)
    val offlineIcon = metrics.dim(11f).coerceAtLeast(8f)
    val offlineGap = metrics.dim(4f).coerceAtLeast(2f)
    ImageCard(R.drawable.bg_weather_diag, pad) {
        F1Text("RACE DAY", 11f, Pal.Secondary, bold = true, italic = false, lineHeight = 17f, maxWidth = contentWidth, maxLines = 1)
        Spacer(GlanceModifier.height(metrics.dim(4f).dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            WidgetIcon(iconFor(day.weatherCode), iconSize.dp, iconColor(day.weatherCode))
            Spacer(GlanceModifier.width(gap.dp))
            F1Text(
                text = day.temperatureC?.let(::formatTemperature) ?: "—",
                size = 34f,
                color = Pal.Text,
                lineHeight = 42f,
                maxWidth = tempWidth,
                maxLines = 1
            )
        }
        Spacer(GlanceModifier.defaultWeight())
        val rain = day.precipitationProbability?.let(::formatPercent) ?: "—"
        val time = raceStart?.let(::formatDayTime) ?: "TBA"
        F1Text(
            "$rain rain · $time",
            13f,
            Pal.Text,
            bold = false,
            italic = false,
            lineHeight = 20f,
            maxWidth = contentWidth,
            maxLines = 1
        )
        if (state.offline) {
            Spacer(GlanceModifier.height(metrics.dim(3f).dp))
            OfflineIndicator(
                state.offlineUpdated,
                Pal.Secondary,
                10,
                metrics.dim(11f).toInt().coerceAtLeast(8),
                maxWidth = (contentWidth - offlineIcon - offlineGap).coerceAtLeast(20f)
            )
        }
    }
}

@Composable
private fun WeatherWide(
    race: Race,
    raceDay: LocalDate,
    dates: List<LocalDate>,
    weather: WeatherResponse?,
    state: WidgetState
) {
    val metrics = widgetMetrics()
    val pad = metrics.dim(12f).toInt().coerceAtLeast(6)
    val contentWidth = metrics.innerWidth(pad)
    val contentHeight = metrics.innerHeight(pad)
    val gap = metrics.dim(8f)
    val icon = metrics.dim(11f).coerceAtLeast(7f)
    val iconReserve = if (state.offline) metrics.dim(6f) + icon else 0f
    val titleWidth = (contentWidth - iconReserve).coerceAtLeast(30f)
    val tileCount = dates.size.coerceAtLeast(1)
    val tileGap = gap * (tileCount - 1)
    val tileWidth = ((contentWidth - tileGap) / tileCount).coerceAtLeast(30f)
    val rowHeight = (contentHeight - metrics.text(22f) - gap).coerceAtLeast(24f)
    DarkCard(pad) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            F1Text(
                text = "${shortRaceName(race.raceName)} weather",
                size = 15f,
                color = Pal.Text,
                bold = true,
                italic = false,
                lineHeight = 22f,
                maxWidth = titleWidth,
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            if (state.offline) {
                Spacer(GlanceModifier.width(metrics.dim(6f).dp))
                WidgetIcon(WIcon.CLOUD_OFF, icon.dp, Pal.Muted)
            }
        }
        Spacer(GlanceModifier.height(gap.dp))
        Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
            dates.forEachIndexed { index, date ->
                if (index > 0) Spacer(GlanceModifier.width(gap.dp))
                DayTile(
                    date = date,
                    isRaceDay = date == raceDay,
                    day = dayWeatherFor(weather, date),
                    tileWidth = tileWidth,
                    tileHeight = rowHeight,
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun DayTile(
    date: LocalDate,
    isRaceDay: Boolean,
    day: DayWeather?,
    tileWidth: Float,
    tileHeight: Float,
    modifier: GlanceModifier = GlanceModifier
) {
    val metrics = widgetMetrics()
    val padH = metrics.dim(4f).toInt().coerceAtLeast(2)
    val padV = metrics.dim(8f).toInt().coerceAtLeast(3)
    val innerWidth = (tileWidth - padH * 2f).coerceAtLeast(16f)
    val innerHeight = (tileHeight - padV * 2f).coerceAtLeast(20f)
    val weatherIcon = minOf(metrics.dim(24f), innerWidth * 0.55f, innerHeight * 0.26f).coerceAtLeast(12f)
    Column(
        modifier = modifier
            .background(ColorProvider(Color(Pal.Surface)))
            .cornerRadius(metrics.dim(16f).toInt().coerceAtLeast(8).dp)
            .padding(vertical = padV.dp, horizontal = padH.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(GlanceModifier.defaultWeight())
        F1Text(
            text = weekdayLabel(date),
            size = 11f,
            color = if (isRaceDay) Pal.Accent else Pal.Muted,
            bold = true,
            italic = false,
            lineHeight = 16f,
            maxWidth = innerWidth,
            maxLines = 1
        )
        Spacer(GlanceModifier.height(metrics.dim(4f).dp))
        WidgetIcon(iconFor(day?.weatherCode), weatherIcon.dp, iconColor(day?.weatherCode))
        Spacer(GlanceModifier.height(metrics.dim(4f).dp))
        F1Text(
            text = day?.temperatureC?.let(::formatTemperature) ?: "—",
            size = 18f,
            color = Pal.Text,
            bold = true,
            italic = false,
            lineHeight = 24f,
            maxWidth = innerWidth,
            maxLines = 1
        )
        Spacer(GlanceModifier.height(metrics.dim(2f).dp))
        val rain = day?.precipitationProbability?.let(::formatPercent) ?: "—"
        F1Text(
            "$rain rain",
            11f,
            Pal.Muted,
            bold = false,
            italic = false,
            lineHeight = 16f,
            maxWidth = innerWidth,
            maxLines = 1
        )
        Spacer(GlanceModifier.defaultWeight())
    }
}
