<p align="center"><img src="docs/images/logo.svg" alt="P1 logo" width="144"></p>

# P1

An Android app and set of home screen widgets for following a Formula season: the next race, session times, standings and results.

**[Website](https://jnpl-dev.github.io/P1/)** · **[Download the latest release](https://github.com/jnpl-dev/P1/releases/latest)**

This is a personal, non-commercial project, built with AI assistance. It is unofficial and not affiliated with or endorsed by Formula 1, the FIA or any team.

## What it does

- **Home:** the next race with its track map, countdown and session times, plus your favourite driver and team.
- **Standings:** driver and team championships.
- **Calendar:** the 2027 season. Tap a finished round to see its results.
- **Favourites:** pick a driver and team, use the team colour as the accent, choose 12 or 24 hour times, and turn on reminders an hour before qualifying and the race.
- **Widgets:** 11 of them, including race countdown, race weekend, standings, podium, weather and My Grid. Some let you choose which driver or team they show.

Until session times are published, the app counts down in days to the race weekend. The 2027 dates are bundled with the app and replaced by API data once it is available.

## Install

1. Download the APK from the [latest release](https://github.com/jnpl-dev/P1/releases/latest) on your Android phone and open it.
2. If asked, allow your browser to install apps.
3. Open P1, then add widgets from the app or your home screen's widget list.

P1 is not registered under Google's [developer verification](https://developer.android.com/developer-verification). Where that is enforced, Android only installs it through its advanced option for unverified apps.

## Privacy

No account, ads or tracking. Your choices stay on your phone. The app contacts Jolpica for race data and Open-Meteo for weather.

## Built with

Kotlin, Jetpack Compose (app), Jetpack Glance (widgets) and WorkManager. Android 8.0 or newer.

## Building

There are two editions. The **public** one builds from this repository:

```
./gradlew assemblePublicDebug
```

To sign a release, add a `keystore.properties` file (ignored by git) with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`, then run `./gradlew assemblePublicRelease`.

The **personal** edition uses fonts and artwork that are not included here, so it does not build from a fresh clone.

## Data and credits

Race data comes from the [Jolpica F1 API](https://github.com/jolpica/jolpica-f1) (CC BY-NC-SA 4.0) and weather from [Open-Meteo](https://open-meteo.com). Circuit outlines are from [bacinger/f1-circuits](https://github.com/bacinger/f1-circuits) (MIT). The public edition uses the Saira font ([OFL](licenses/Saira-OFL.txt)) and generated car and helmet images. See [CREDITS.md](CREDITS.md).
