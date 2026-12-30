# Architecture

## Android layout (under app/src/main/java/<package>/)
- data/Models.kt        @Serializable API models
- data/JolpicaApi.kt    OkHttp calls
- data/Repository.kt    fetch, cache, fallback
- domain/Schedule.kt    pure functions: next session, time remaining
- work/RefreshWorker.kt periodic refresh
- widget/F1Widget.kt    Glance UI
- widget/F1WidgetReceiver.kt
- MainActivity.kt       "Refresh now" button and favourites

## Data flow
RefreshWorker -> Repository -> DataStore (raw JSON + timestamp) -> F1Widget.updateAll()
The widget only reads the cache. It never calls the network itself.

## iOS
scriptable/f1-widget.js: load (network, else file cache) -> pick session -> build ListWidget.

## Shared rules (both platforms)
- Next session = earliest session in `current/next` whose start is after now.
  If all have started, show the race until 3 hours after its start, then off-season/refreshing.
- Refresh every 3 hours.
- Store times as UTC, format to local only for display.
