package com.example.f1widget.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.example.f1widget.work.scheduleReminders

suspend fun updateAllWidgets(context: Context) {
    val app = context.applicationContext
    RaceCountdownWidget().updateAll(app)
    RaceWeekendWidget().updateAll(app)
    DriversStandingsWidget().updateAll(app)
    TeamsStandingsWidget().updateAll(app)
    LeaderWidget().updateAll(app)
    PodiumWidget().updateAll(app)
    FavouriteDriverWidget().updateAll(app)
    FavouriteTeamWidget().updateAll(app)
    QualifyingGridWidget().updateAll(app)
    WeatherWidget().updateAll(app)
    MyGridWidget().updateAll(app)
    // Called after every refresh and setting change, so reminders follow the same data.
    scheduleReminders(app)
}
