# Requirements

Android app and home screen widgets ("P1") for the Formula 1 season.

## What it does
- 11 widgets: race countdown, race weekend, driver standings, team standings, championship leader,
  latest podium, favourite driver, favourite team, My Grid, starting grid, race weather
- App screens: Home, Standings, Calendar, Favourites, Widgets, Set up widget
- Times shown in the phone's time zone, 12 or 24 hour
- Optional reminder 1 hour before qualifying and race
- Results of finished rounds from the Calendar, cached
- Works offline from cache and says when data was last updated
- Before the API has races, a bundled calendar gives the weekends and "times to be announced"
- Off season: last season's standings stay until the new one has its own

## Acceptance
- No crash in airplane mode, on first run, or with an empty API response
- A session time matches the official schedule after time zone conversion

## Not included
Live timing, live positions, accounts, a server, app store release, iOS.
