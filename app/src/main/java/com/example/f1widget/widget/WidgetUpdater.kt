package com.example.f1widget.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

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
}
