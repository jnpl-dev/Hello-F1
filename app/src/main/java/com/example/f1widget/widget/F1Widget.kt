package com.example.f1widget.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.Text
import com.example.f1widget.data.ConstructorStanding
import com.example.f1widget.data.DriverStanding
import com.example.f1widget.data.Repository
import com.example.f1widget.domain.formatTimeRemaining
import com.example.f1widget.domain.nextSession
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class F1Widget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = Repository(context)
        val races = repository.races()
        val lastUpdated = repository.lastUpdated()
        val now = Instant.now()
        val session = nextSession(races, now)
        val drivers = repository.driverStandings().take(5)
        val constructors = repository.constructorStandings().take(5)
        val hasCache = lastUpdated != null || races.isNotEmpty() ||
            drivers.isNotEmpty() || constructors.isNotEmpty()

        provideContent {
            Column(GlanceModifier.fillMaxSize().padding(12.dp)) {
                if (session != null) {
                    Text(session.grandPrixName)
                    Text(session.type.label)
                    Text(formatLocalTime(session.start))
                    val remaining = formatTimeRemaining(lastUpdated ?: now, session.start)
                    if (remaining != null) {
                        Text(remaining)
                    }
                } else if (hasCache) {
                    Text("Off-season")
                } else {
                    Text("No data yet")
                    Text("Open app and tap Refresh now")
                }

                if (lastUpdated != null) {
                    Text(formatUpdatedTime(lastUpdated))
                }

                if (drivers.isNotEmpty()) {
                    Text("Drivers")
                    drivers.forEach { Text(driverRow(it)) }
                }

                if (constructors.isNotEmpty()) {
                    Text("Teams")
                    constructors.forEach { Text(constructorRow(it)) }
                }
            }
        }
    }
}

private fun formatLocalTime(instant: Instant): String =
    DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale.getDefault())
        .format(instant.atZone(ZoneId.systemDefault()))

private fun formatUpdatedTime(instant: Instant): String =
    DateTimeFormatter.ofPattern("'Updated' d MMM, HH:mm", Locale.getDefault())
        .format(instant.atZone(ZoneId.systemDefault()))

private fun driverRow(standing: DriverStanding): String {
    val position = standing.position ?: standing.positionText
    return "$position. ${standing.driver.givenName} ${standing.driver.familyName} — ${standing.points} pts"
}

private fun constructorRow(standing: ConstructorStanding): String {
    val position = standing.position ?: standing.positionText
    return "$position. ${standing.constructor.name} — ${standing.points} pts"
}
