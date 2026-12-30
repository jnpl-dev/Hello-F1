# Progress log
Append one entry per task: date, task, files changed, verification result, open issues.

## 2026-12-30 - setup session
- Created Android project (Kotlin DSL, minSdk 26, compileSdk/targetSdk 36, AGP 8.13.0, Gradle 8.14.3, Kotlin 2.2.20), moved context files into context/, added .gitignore and opencode.json.
- Downloaded 2026 Jolpica fixtures to app/src/test/resources/: races.json, driverstandings.json, constructorstandings.json, results.json, qualifying.json.
- Added Glance 1.2.0, WorkManager 2.12.0, DataStore 1.3.0, OkHttp 5.4.0, kotlinx-serialization-json 1.9.0 and INTERNET permission.
- Verification: `./gradlew.bat assembleDebug` BUILD SUCCESSFUL; `./gradlew.bat testDebugUnitTest` BUILD SUCCESSFUL (NO-SOURCE, no tests yet).
- Open issues: docs/jolpica-api.md mismatches reported, awaiting approval to edit; app not yet run on a phone; OkHttp pinned to 5.4.0 (5.5.1 requires compileSdk 37); kotlinx-serialization-json pinned to 1.9.0 (newer stable requires Kotlin 2.3+).

## 2026-12-30 - phone run, docs update, Models.kt
- Ran debug APK on vivo V2301A via adb; MainActivity resumed successfully. Tick "runs on your phone".
- Skipped OpenCode/Kilo connection and Scriptable (Android only).
- Updated docs/jolpica-api.md with approved fixture findings (2026 endpoints, nullable/blank Q values, extra fields, confirmed Results/Qualifying shapes).
- Added data/Models.kt and data/ModelsTest.kt (6 tests parsing all 5 fixtures plus missing/empty cases).
- Verification: `./gradlew.bat assembleDebug testDebugUnitTest` BUILD SUCCESSFUL, 6 tests passed.
- Open issues: none for this task.

## 2026-12-30 - Schedule.kt
- Added domain/Schedule.kt: scheduleFor, nextSession (earliest future session; race stays visible up to 3h after start), timeRemaining/formatTimeRemaining; skips missing/blank/invalid session times.
- Added domain/ScheduleTest.kt: 5 tests covering normal weekend, sprint weekend, missing time, empty list, time remaining formatting.
- Verification: `./gradlew.bat assembleDebug testDebugUnitTest` BUILD SUCCESSFUL, 11 tests passed total.
- Open issues: none.

## 2026-12-30 - JolpicaApi.kt and Repository.kt
- Added data/JolpicaApi.kt: OkHttp GET for current next races, standings, last results, next qualifying with `User-Agent: F1Widget/1.0`, HTTP error as IOException, 300ms spacing between requests.
- Added data/Repository.kt: fetches all endpoints, stores raw JSON + updatedAt in Preferences DataStore, parses cached JSON into models, cache-only read methods return empty lists when absent; failed refresh leaves previous cache intact.
- Restored documented current standings/results paths in context/docs/jolpica-api.md.
- Verification: `./gradlew.bat assembleDebug testDebugUnitTest` BUILD SUCCESSFUL, 11 tests passed.
- Open issues: none.

## 2026-12-30 - Static Hello F1 Glance widget
- Added widget/F1Widget.kt, widget/F1WidgetReceiver.kt, res/xml/f1_widget_info.xml, manifest receiver.
- Verification: `./gradlew.bat assembleDebug testDebugUnitTest` BUILD SUCCESSFUL, 11 tests passed; installed on vivo V2301A; dumpsys appwidget shows F1WidgetReceiver provider registered.
- Open issue: task left unticked pending manual add to home screen and visual confirmation of "Hello F1".

## 2026-12-30 - Fix Glance widget content
- User reported "Can't show content"; logcat showed `NoSuchMethodError` for `provideContent(GlanceAppWidget, Function0, Continuation)` because the Compose compiler plugin was missing.
- Approved by user: added `org.jetbrains.kotlin.plugin.compose` 2.2.20 to libs.versions.toml, root build.gradle.kts, app/build.gradle.kts; documented it in context/docs/android-glance.md.
- Rebuilt, reinstalled on vivo V2301A; SessionWorker succeeded and user confirmed "Hello F1" appears on home screen. Task ticked.
- Verification: `./gradlew.bat assembleDebug testDebugUnitTest` BUILD SUCCESSFUL, 11 tests passed.
- Open issues: none.

## 2026-12-30 - Next session from cache
- Updated widget/F1Widget.kt to read Repository cache only (no network), select nextSession from cached races, and show Grand Prix name, session label, local time, and countdown (relative to last refresh).
- Shows "No session cached" when cache is empty.
- Verification: `./gradlew.bat assembleDebug testDebugUnitTest` BUILD SUCCESSFUL, 11 tests passed.
- Open issues: on-device data display not yet verified because cache is empty until RefreshWorker/Refresh now (next task) populates it.

## 2026-12-30 - RefreshWorker and Refresh now button
- Added work/RefreshWorker.kt (Repository.refresh + F1Widget.updateAll; retry on IOException).
- Updated MainActivity with periodic unique work "f1-refresh" every 3h with network constraint, and "Refresh now" button using Repository.refresh + updateAll with status text.
- Verification: `./gradlew.bat assembleDebug testDebugUnitTest` BUILD SUCCESSFUL, 11 tests passed; installed on vivo V2301A, tapped Refresh now via adb, status "Updated", DataStore f1_cache populated, WorkManager periodic job scheduled.
- Open issue: live current/next.json returned season 2027 with empty Races (off-season as of 2026-12-30), so widget shows "No session cached" until the off-season state task. On-device next-session display during a season not yet verified; covered by Schedule unit tests with 2026 fixture.

## 2026-12-30 - Driver and team top 5
- Updated widget/F1Widget.kt to read driver and constructor standings from cache and show "Drivers" and "Teams" top 5 rows with position, name, points (position falls back to positionText).
- Verification: `./gradlew.bat assembleDebug testDebugUnitTest` BUILD SUCCESSFUL, 11 tests passed; installed on vivo V2301A, refreshed, screenshot confirmed driver top 5 (Antonelli 442, Verstappen 341, Russell 294, Norris 284, Hamilton 283).
- Open issue: default 4x2 widget height clips rows after "Teams" heading; resize widget to large (4x4) to view team top 5, per design spec.

## 2026-12-30 - Off-season, offline and first-run states
- Updated widget/F1Widget.kt: cached data with no next session shows "Off-season"; empty cache shows "No data yet" + "Open app and tap Refresh now"; shows "Updated d MMM, HH:mm" from cache timestamp.
- Verification: `./gradlew.bat assembleDebug testDebugUnitTest` BUILD SUCCESSFUL, 11 tests passed. On vivo V2301A screenshot confirmed "Off-season" and "Updated 30 Dec, 14:21". Airplane mode + Refresh now showed "Refresh failed — showing cached data" without crash and kept cache/widget.
- Open issues: none (first-run state covered by code path/empty model tests, not visually tested on device).

## 2026-12-30 - Favourites
- Added favourite driver and constructor IDs to Repository DataStore (`favourite_driver`, `favourite_constructor`) with read/set methods.
- Updated mainActivity with "Favourite driver" and "Favourite team" spinners populated from cached standings plus "None"; selection persists and updates the widget.
- Updated widget/F1Widget.kt to show favourite driver/team with position, points, and gap to leader when set.
- Verification: build/tests passed (11 tests); installed on vivo V2301A. Selected favourites persisted as `hamilton` / `ferrari`, survived force-stop/relaunch with spinners showing Lewis Hamilton/Ferrari, and widget displayed "5. Lewis Hamilton — 283 pts (gap 159)" and "2. Ferrari — 545 pts (gap 191)".
- Open issue: none.

## 2026-12-30 - Last race podium
- Added Repository.lastRace() and updated widget/F1Widget.kt to show "Podium — {raceName}" with the top 3 results (position, driver, constructor), sorted by position; hidden when no results are cached.
- Verification: build/tests passed (11 tests); installed on vivo V2301A, refreshed, screenshot confirmed "Podium — Abu Dhabi Grand Prix": 1. Max Verstappen — Red Bull, 2. Oscar Piastri — McLaren, 3. Andrea Kimi Antonelli — Mercedes.
- Open issue: default 4x2 widget height clips content further down; resize for full details.

## 2026-12-30 - Qualifying grid
- Added Repository.nextQualifyingRace() and updated widget/F1Widget.kt to show "Qualifying — {raceName}" with top 10 by position (position, driver, constructor) above the podium; hidden when no qualifying results are cached.
- Also marked the Podium task as done in 04-tasks.md (tick was missed in the previous commit).
- Verification: build/tests passed (11 tests, including 2026 qualifying fixture parsing); installed on vivo V2301A and refreshed successfully. Live `current/next/qualifying.json` returns season 2027 with no Races during the off-season, so the grid section is correctly hidden on device; per-race grid display not visually verified until next season's qualifying is published.
- Open issue: none.

## 2026-12-30 - Race weekend weather
- Added WeatherResponse/HourlyWeather models, JolpicaApi.fetchWeather (Open-Meteo forecast URL with hourly temperature, precipitation probability, weather code, GMT, 16 days), weather cache key, and Repository weather fetch for the next session's circuit when the session is within 16 days (weather failures keep old cache and do not fail refresh).
- Added domain/Weather.kt: UTC hour matching (with minute truncation), nullable array values, WMO weather code descriptions; added WeatherTest (3 tests).
- Updated widget/F1Widget.kt to show "Weather — description, temp°C, N% rain" plus "Weather data by Open-Meteo.com" credit when forecast matches next session; credit also added to MainActivity.
- Verification: build/tests passed (14 tests: Models 6, Schedule 5, Weather 3). Verified live Open-Meteo URL/response contains hourly time/temperature_2m/precipitation_probability/weather_code; installed on vivo V2301A, refreshed, MainActivity shows weather credit. Live off-season has no next session, so weather is correctly hidden on device; per-session weather display not visually verified until next race.
- Open issue: none.

## 2026-12-30 - Exo 2 font files
- Added Exo 2 static TTFs to app/src/main/res/font as exo2_regular.ttf (Exo2-Regular.ttf) and exo2_bold.ttf (Exo2-Bold.ttf); Android resource names must be lowercase with no hyphens.
- Verification: `./gradlew.bat assembleDebug --rerun-tasks` BUILD SUCCESSFUL; APK contains res/font/exo2_bold.ttf and res/font/exo2_regular.ttf.
- Open issue: none.

## 2026-12-30 - Theme A colors and sizes
- Applied Theme A Night palette to the Glance widget in widget/F1Widget.kt: background #15151E with 22dp corner radius, text #FFFFFF, muted labels #A0A0AD, accent #FF3B30, padding 12dp, 3dp accent bar beside the 18sp bold title, countdown 28sp bold accent, 13sp rows with bold right-aligned points, 11sp muted labels, 11sp bold accent section headers, 4dp row gaps and 10dp section gaps.
- Verification: `./gradlew.bat assembleDebug testDebugUnitTest` BUILD SUCCESSFUL (14 tests); installed on vivo V2301A; home-screen screenshot confirmed the dark rounded widget, accent title bar, "Off-season", muted Updated line, accent "PODIUM — ABU DHABI GRAND PRIX", and 13sp podium rows.
- Open issues: 4x2 placement still clips content below the first two podium rows (pre-existing; resize the widget for full content); MainActivity/app UI not restyled in this task; countdown and active-session styling not visually verified during the off-season.
