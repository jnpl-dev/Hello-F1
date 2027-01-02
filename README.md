<p align="center"><img src="docs/images/logo.svg" alt="P1 logo" width="144"></p>

# P1

An Android app and set of home screen widgets for following a Formula season: the next race, session times, standings and results.

This is a personal, non-commercial project. It is unofficial and not affiliated with or endorsed by Formula 1, the FIA or any team.

<p>
  <img src="docs/images/home.png" alt="Home screen with the next race, track map and countdown" width="260">
  <img src="docs/images/calendar.png" alt="2027 calendar" width="260">
</p>

## What it does

- **Home:** the next race with its track map, countdown and session times, plus your favourite driver and team.
- **Standings:** driver and team championships.
- **Calendar:** the 2027 season. Tap a finished round to see its results.
- **Favourites:** pick a driver and team, use the team colour as the accent, choose 12 or 24 hour times, and turn on reminders an hour before qualifying and the race.
- **Widgets:** 11 of them, including race countdown, race weekend, standings, podium, weather and My Grid. Some let you choose which driver or team they show.

Until session times are published, the app counts down in days to the race weekend. The 2027 dates are bundled with the app and replaced by API data once it is available.

## Built with

Kotlin, Jetpack Compose (app), Jetpack Glance (widgets) and WorkManager. Android 8.0 or newer.

## Building

The font and the driver, car and team artwork are **not included in this repository**, so a fresh clone does not compile until you add your own files. See [context/README.md](context/README.md) for the names it expects.

```
./gradlew assembleRelease
```

The release build is signed with the debug key, for personal installation only.

## Data and credits

Race data comes from the [Jolpica F1 API](https://github.com/jolpica/jolpica-f1) and weather from [Open-Meteo](https://open-meteo.com). Circuit outlines are from [bacinger/f1-circuits](https://github.com/bacinger/f1-circuits) (MIT). See [CREDITS.md](CREDITS.md).
