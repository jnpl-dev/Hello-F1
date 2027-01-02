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

## 2026-12-31 - Subframe Night widget suite parity
- Replaced the single legacy F1Widget with 11 Glance widgets registered in AndroidManifest/WidgetReceivers/WidgetUpdater: race countdown, race weekend, drivers standings, teams standings, leader, podium, qualifying grid, weather, favourite driver, favourite team and new My Grid. Provider XML files and strings added.
- Added WidgetTheme (Night tokens, cached F1Text renderer using the four approved official F1 Display TTFs, gradient/icon/card helpers), TeamPalette with all 2027 team palettes and driver accents, WidgetState/WidgetStates loading/error/offline/empty states, Formatting, RefreshActionCallback and RefreshScheduler. Removed the temporary Exo 2/legacy text helpers.
- Implemented every Subframe card and responsive size (2x1/2x2/4x1/4x2/2x4/4x4 as specified, plus the deliberate My Grid 4x4 board adaptation), including off-season champion cards, cached/offline indicators, pending/empty states and exact design copy.
- Repository/refresh error tracking now distinguishes network failures so offline states show the cached-data indicator; success clears the flag.
- Added TeamPaletteTest (4 tests); full suite is 30 tests across 6 classes.
- Verification: `./gradlew.bat assembleDebug testDebugUnitTest --no-daemon` BUILD SUCCESSFUL (30 tests). Device `10AE2P16UF005UG` was listed as `unauthorized`, so install and on-device screenshot verification could not be run this session.
- Open issues: visual parity on device (font rendering, spacing, palette contrast for light-primary teams) still needs screenshot verification once the phone is unlocked/authorized. `heroColor` now guards Leader/champion, podium winner, My Grid split and favourite hero gradients against bright primaries (Mercedes/Cadillac).

## 2027-01-01 - Responsive widgets pass
- Added `WidgetMetrics` (`widgetMetrics()`, `scale`, width/height thresholds, text sizing and spacing helpers) in `WidgetTheme.kt`; `F1Text` now auto-scales and shrinks to fit without clipping. Added reusable `MediaSlot` and media shape/tone enums.
- Converted all 11 widgets to `SizeMode.Exact` responsive layouts and removed legacy fixed `DpSize` size sets and widget `Placeholder` usages. Kept the approved palettes, gradients, semantic podium colors and weather colors unchanged.
- Added reserved media slots where approved: favourite driver/team cards, My Grid cards/board, Race Weekend tall track map, Qualifying tall grid, Leader/Champion and Podium winner portraits. Weather, Race Countdown and Standings intentionally show no media placeholders.
- Updated `WidgetStates.kt` `OfflineIndicator` with optional `maxWidth` and Float-safe icon scaling.
- Fixed Glance Column overflow in Standings: `StandingsRowGroup` chunks rows into nested Columns of max 5 children, with dynamic row budgets. Verified on device that Drivers and Teams show 8 rows without clipping or truncation.
- Refined narrow leader/champion/podium portrait slots into circular `IMG` placeholders (avoiding clipped `PHOTO` text), and made off-season Race Countdown/Race Weekend states use responsive metrics.
- Verification: `./gradlew.bat assembleDebug testDebugUnitTest --no-daemon` BUILD SUCCESSFUL (30 tests). Installed debug APK on vivo V2301A and refreshed via MainActivity; network still unavailable so refresh showed cached data. Home screenshots verified My Grid 4x4 board, favourite driver/team cards, Drivers and Teams standings (8 rows), Podium bars, Qualifying pending state, Weather narrow, and off-season countdown/weekend cards with no clipping or Glance runtime errors.
- Open issues: Leader widget is not currently placed on the launcher, so the narrow Champion circular portrait slot is compile-verified but not screenshot-verified. `RaceWeekend` and `Leader` live states are off-season. Responsive changes are not yet committed/pushed; `opencode.json` and untracked `app/src/main/res/assets/` are left untouched.

## 2027-01-02 - Widget imagery integration
- Converted all 43 supplied assets in `app/src/main/res/assets/` to PNGs in `app/src/main/res/drawable-nodpi/`: 21 trimmed transparent helmets, 11 car cutouts, and 11 team logos baked on light rounded plates. Source assets were left untouched.
- Added `widget/WidgetImages.kt` with driver/team aliases, drawable lookups, and `DriverHelmetImage`, `TeamLogoImage`, `TeamCarImage` composables that fall back to `MediaSlot` when an asset is missing; added `WidgetImagesTest.kt` (2 tests).
- Updated Podium: added "LATEST PODIUM" header with Grand Prix name, helmets above each bar, team logos in bar labels, and helmet + team logo in winner cards.
- Updated Standings: added driver/team IDs and a wide-layout right-side visual rail (driver leader helmet + team logo; team leader logo + car), with compact hero for short-wide layouts and unchanged narrow rows.
- Updated Favourite driver/team variants and My Grid strip/split/board to use helmets, team logos, and car images in place of placeholders.
- Updated Leader/Champion, Qualifying grid pills, and off-season Race Countdown/Race Weekend champion cards to use supplied imagery.
- Updated `context/02-boundaries.md` to permit the user-supplied helmet, team-logo and car assets while still disallowing official or downloaded images.
- Verification: `./gradlew.bat testDebugUnitTest assembleDebug --no-daemon` BUILD SUCCESSFUL (32 tests, 0 failures). Installed on vivo V2301A and refreshed via MainActivity (still offline, cached data); home screenshots confirmed helmets/logos/cars on Favourite Team, Race Countdown Champion, Drivers and Teams Standings leader rails, Podium, Favourite Driver, and My Grid. Found and fixed Podium bar-label clipping in the 4x2 layout by sizing bar heights to their rank + label content; screenshots after reinstall confirmed all three labels visible.
- Open issues: `LeaderReceiver` and `RaceWeekendReceiver` are not placed on the launcher, so Leader, RaceWeekend, and other unplaced size variants are compile-verified but not screenshot-verified. Changes are not committed/pushed.

## 2027-01-02 - Hero imagery redesign
- Added transparent team watermarks via `teamWatermarkRes`, `TeamWatermarkImage` and `WatermarkBackdrop` in `WidgetImages.kt`; added reusable `HeroCard` in `WidgetTheme.kt`.
- Reworked all 11 widgets around large transparent helmets, cars and watermark backdrops, removing white-plate logos except on the favourite picker: favourites, Leader/Champion, My Grid strip/split/board, off-season Race Countdown and Race Weekend small cards, standings visual rails, Podium winner/bars and Qualifying grid pills.
- My Grid board and split rewritten with driver/team watermarks and larger hero imagery; Race Countdown off-season and Race Weekend small switched to `HeroCard`; Race Weekend wide/tall enlarged helmet/car and removed logos, with a compact single-line row mode for short wide cards.
- Standings visual rail uses giant faint position/watermark, larger helmet/car; team rail widened to `0.44` of content width with car restored to `0.98` of rail to avoid Glance Box clipping.
- Podium 4x2 clipping fixed with `0.30` helmet ratio, extra P2/P3 space and all-side padding; fixed Int icon sizing compile errors and a missing `padding` import. Removed unused `driverCode` import, `driverTeamId` in RaceWeekend wide, and unused metrics in `StandingsVisualRail`.
- Verification: `./gradlew.bat testDebugUnitTest assembleDebug --no-daemon` BUILD SUCCESSFUL (32 tests). Installed debug APK on vivo V2301A; screenshots confirmed Favourite Team, Drivers/Teams/Final standings (full car in 44% rail), Podium labels unclipped, Favourite Driver, and My Grid board with large helmet, car and watermarks. Network unavailable, so cached data only.
- Open issues: `LeaderReceiver` and `RaceWeekendReceiver` remain unplaced, so those widgets and other unplaced variants are compile-verified only. `OffSeasonWide`/`OffSeasonTall` still use `DarkCard`/`GradientCard` without watermarks; optional watermark-opacity and Weather consistency passes not applied. Changes are not committed/pushed; `opencode.json` and `app/src/main/res/assets/` remain untouched.

- 2027-01-02: Refresh: sources fetched independently; off-season 404 is not a failure; empty standings/results never replace cache. Build and unit tests pass.

- 2027-01-02: One job per widget: Race Countdown shows only the next race (champion card removed); Race Weekend shows only the session timetable (dashes when unknown). Build and unit tests pass.

- 2027-01-02: Display fixes: watermarks moved behind imagery only, driver number no longer hidden, bigger podium helmets, '1 win', driver team = last constructor; verified on vivo (also: app refresh reports Updated off-season).

- 2027-01-02: 2027 calendar: bundled weekend seed (resources/calendar_2027.json) used while the API has no races; widgets count down in days and say times are to be announced. Boundary updated. Verified on vivo.

- 2027-01-02: Rename: widgets and app show 'Formula', launcher icon 'P1', teams 'RB'/'Haas'. Package, applicationId, User-Agent and URLs unchanged.

- 2027-01-02: Caption under placed widgets: not hideable from the app. vivo caches it at placement (blanking the application label and bumping versionCode did not change it); the picker uses the launcher label 'P1'.

- 2027-01-02: Picker: descriptions plus previewLayout and plain-shape previewImage for all 11 widgets. vivo shows previewImage and descriptions, ignores previewLayout.

- 2027-01-02: Widget changes: 'Formula 1 Driver/Team Standings' titles ('Final standings' only when season over, unchanged logic), podium defaults to 4x3 with bigger helmets, logos beside helmets/cars, My Grid driver start/end layout, full driver names. Verified on vivo for placed widgets.

- 2027-01-02: Second widget round (podium header size/inset, logo top padding, car over logo in team standings and My Grid, circuit outlines from bacinger/f1-circuits), widgets now collect the cache live and open an app tab on tap. Note: app/src/main/res/inspos breaks a clean resource merge; build with it moved aside. Verified on vivo.

- 2027-01-02: Tasks 9 and 10 (one commit, the screens and widget setup depend on each other): Compose UI with Home, Standings, Calendar, Favourites, Widgets, Set up widget; new deps compose-bom 2025.12.00, material3, activity-compose (approved). Screens and widget tap checked on vivo; confirming a pin or reconfigure not tested.

- 2027-01-02: User feedback round: My Grid text larger and inset; picture sizes clamped and narrow threshold 260->220dp; Home shows favourite driver/team; tab, press and nav animations; animated P1 splash on cold launcher start. Caption under placed widgets is cached by vivo and cannot be changed from the app. Checked on vivo; widget resizing not exercised.

- 2027-01-02: vivo returns true from requestPinAppWidget but shows nothing; the app now shows a help dialog with a shortcut to App settings ('Home screen shortcuts'), and declares INSTALL_SHORTCUT. Build and tests pass; NOT verified on the phone (install was rejected on the device).

- 2027-01-02: Protect: app/src/main/res/inspos moved to design/inspos (gitignored), clean build passes. Local-only fonts/artwork backed up to Desktop/P1-assets-backup (104 files). No commit in origin/master..HEAD contains them. The GitHub repo (jnpl-dev/P1) is public. Nothing pushed.
- 2027-01-02: Part B fixes: a stale cached "next race" now rolls on to the following season race (widgets no longer flip to champion/final mid-season); reconfiguring a widget keeps its current choice; a forecast from another circuit is not shown; "Updated" follows the 12/24h setting. Build and tests pass.
- 2027-01-02: Reviewer findings: countdown, weekend, leader and standings widgets re-render every 30 min (updatePeriodMillis, cache only); tapping retry enqueues the refresh as work instead of running it in the broadcast. Build and tests pass.
- 2027-01-02: Tidy: context docs match the app (fonts/artwork decision recorded; fresh clone needs the gitignored files, see context/README.md); removed unused functions, 12 unused drawables, the app_name string and the Exo 2 / Scriptable docs. Lint reports no unused resources. Build and tests pass.
- 2027-01-02: Race week readiness: a running race now stays "LIVE" instead of jumping to the next weekend; Calendar no longer keeps showing last season's rounds after new year; RaceWeekTest walks a sprint weekend. No debug preview added (unit tests only, so no fake data can ship). Build and tests pass.
- 2027-01-02: Reminders: optional notification 1 h before qualifying and race (off by default, switch in Favourites), one inexact alarm rescheduled after every refresh, reboot and update; asks for the notification permission on Android 13+. Unit tested; no notification can fire on a phone until real session times exist.
- 2027-01-02: Past results: tapping a finished round in Calendar shows its results (one request with the app User-Agent, cached in files once published; "not published" and offline states). Unit tested.
- 2027-01-02: Release build: R8 and resource shrinking on, signed with the debug config so it installs over the current app (19.6 MB debug -> 5.6 MB release). Build with `gradlew.bat assembleRelease`.
- 2027-01-02: Phone checks (release build, installed over the debug one with -r): splash, tabs, Calendar, accent and 12h switches (restored), online refresh, placed widgets still render, widget setup screens, no crashes. Not done: airplane mode (phone was sharing its hotspot), champion widget sizes and pinning (vivo blocks "Add to home screen" until its shortcuts permission is allowed), reminder notification, past results (no finished round yet).
