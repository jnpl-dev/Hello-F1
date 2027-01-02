# Boundaries

## Always
- Keep it free and non-commercial. No ads, no paid services, no API keys.
- Send `User-Agent: F1Widget/1.0` on every request.
- Cache every successful response; on failure show the cache.
- Treat every optional field as nullable.
- Commit after each finished task.

## Fonts and artwork (user decision, 2027-01-02)
- The app keeps the current Formula1 Display fonts and the user-supplied helmet, team-logo and car artwork.
- They are **local only and never pushed** (the GitHub repo is public): `res/font/f1_*`, `res/assets/`,
  `res/drawable-nodpi/` and `design/inspos/` are gitignored. Never commit them, and never push `backup/` branches.
- Download no other official images or logos.

## Ask first
- Adding any dependency not listed in docs/android-glance.md
- Changing minSdk, compileSdk, Gradle or Kotlin versions
- Deleting files or rewriting more than one existing file
- Changing anything in context/ other than ticking tasks and logging progress

## Never
- Call OpenF1 or any live timing source
- Fetch more often than once an hour in the background (hard API limits: 4/s, 500/hour)
- Hardcode standings, drivers, teams or race dates as real data (test fixtures are fine). One exception: the bundled `resources/calendar_2027.json` weekend seed, used only while the API has no races
- Use `git push --force`, `git reset --hard`, or commit `local.properties`
