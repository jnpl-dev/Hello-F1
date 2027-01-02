package com.example.f1widget.ui

import com.example.f1widget.R
import com.example.f1widget.widget.DriversStandingsReceiver
import com.example.f1widget.widget.FavouriteDriverReceiver
import com.example.f1widget.widget.FavouriteTeamReceiver
import com.example.f1widget.widget.LeaderReceiver
import com.example.f1widget.widget.MyGridReceiver
import com.example.f1widget.widget.PodiumReceiver
import com.example.f1widget.widget.QualifyingGridReceiver
import com.example.f1widget.widget.RaceCountdownReceiver
import com.example.f1widget.widget.RaceWeekendReceiver
import com.example.f1widget.widget.TeamsStandingsReceiver
import com.example.f1widget.widget.WeatherReceiver

enum class WidgetKind(val receiver: Class<*>, val title: Int, val description: Int, val preview: Int) {
    COUNTDOWN(RaceCountdownReceiver::class.java, R.string.widget_race_countdown, R.string.widget_race_countdown_description, R.drawable.previewimg_race_countdown),
    WEEKEND(RaceWeekendReceiver::class.java, R.string.widget_race_weekend, R.string.widget_race_weekend_description, R.drawable.previewimg_race_weekend),
    FAVOURITE_DRIVER(FavouriteDriverReceiver::class.java, R.string.widget_favourite_driver, R.string.widget_favourite_driver_description, R.drawable.previewimg_favourite_driver),
    FAVOURITE_TEAM(FavouriteTeamReceiver::class.java, R.string.widget_favourite_team, R.string.widget_favourite_team_description, R.drawable.previewimg_favourite_team),
    MY_GRID(MyGridReceiver::class.java, R.string.widget_my_grid, R.string.widget_my_grid_description, R.drawable.previewimg_my_grid),
    DRIVERS(DriversStandingsReceiver::class.java, R.string.widget_drivers, R.string.widget_drivers_description, R.drawable.previewimg_drivers),
    TEAMS(TeamsStandingsReceiver::class.java, R.string.widget_teams, R.string.widget_teams_description, R.drawable.previewimg_teams),
    LEADER(LeaderReceiver::class.java, R.string.widget_leader, R.string.widget_leader_description, R.drawable.previewimg_leader),
    PODIUM(PodiumReceiver::class.java, R.string.widget_podium, R.string.widget_podium_description, R.drawable.previewimg_podium),
    GRID(QualifyingGridReceiver::class.java, R.string.widget_qualifying, R.string.widget_qualifying_description, R.drawable.previewimg_qualifying),
    WEATHER(WeatherReceiver::class.java, R.string.widget_weather, R.string.widget_weather_description, R.drawable.previewimg_weather);

    /** These ask which driver or team to show. */
    val configurable: Boolean get() = this == FAVOURITE_DRIVER || this == FAVOURITE_TEAM || this == MY_GRID
}
