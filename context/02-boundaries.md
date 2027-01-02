# Boundaries

## Always
- Keep it free and non-commercial. No ads, no paid services, no API keys.
- Send `User-Agent: F1Widget/1.0` on every Jolpica request.
- Cache every successful response; on failure show the cache.
- Treat every optional field as nullable.
- Commit after each finished task.

## Ask first
- Adding any dependency not listed in docs/android-glance.md
- Changing minSdk, compileSdk, Gradle or Kotlin versions
- Deleting files or rewriting more than one existing file
- Changing anything in context/ other than ticking tasks and logging progress

## Never
- Use official F1 logos, fonts, team logos or driver photos, or download external images. User-supplied helmet, team-logo and car assets in app/src/main/res/assets/ are allowed and may be converted into app resources.
- Call OpenF1 or any live timing source
- Refresh more often than once an hour (hard API limits: 4/s, 500/hour)
- Hardcode standings, drivers, teams or race dates as real data (test fixtures are fine). One exception: the bundled `resources/calendar_2027.json` weekend seed, used only while the API has no races
- Use `git push --force`, `git reset --hard`, or commit `local.properties`
