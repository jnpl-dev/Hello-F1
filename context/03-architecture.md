# Architecture

## Under app/src/main/java/com/example/f1widget/
- data/     API models, OkHttp calls, Repository (fetch, DataStore cache, snapshot), bundled calendar
- domain/   pure functions: schedule, formatting, weather, circuit keys
- work/     periodic and one-off refresh
- widget/   one Glance widget per file, shared theme, states and images, receivers, updater
- ui/       Compose screens, theme, widget previews, pin help
- MainActivity (app), WidgetConfigActivity (per-widget driver/team choice and pin callback)

## Data flow
RefreshWorker (every 3 h) or the app's Refresh -> Repository -> DataStore (raw JSON) -> widgets and app
collect `Repository.snapshots`. Widgets only read the cache.
Time-based widgets also re-render every 30 minutes (`updatePeriodMillis`), with no network.

## Rules
- The next session is the earliest session whose start is after now; a race stays up 3 hours.
- Races = the API's next race plus the cached season from yesterday on.
- A 404 means "not published yet". Empty standings or results never replace cached ones.
- Store times as UTC, format to local only for display.
