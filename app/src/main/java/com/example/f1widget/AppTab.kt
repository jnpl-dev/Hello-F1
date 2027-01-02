package com.example.f1widget

enum class AppTab { HOME, STANDINGS, TEAM_STANDINGS, CALENDAR, FAVOURITES, WIDGETS }

/** Unknown or missing names open Home. */
fun appTab(name: String?): AppTab = AppTab.entries.firstOrNull { it.name == name } ?: AppTab.HOME
