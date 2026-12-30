# Tasks (do in order)

## Phase 0: setup (you)
- [x] Android Studio, Git, Node.js, OpenCode installed
- [x] Empty Activity project (Kotlin DSL, minSdk 26) runs on your phone
- [x] `git init` and first commit
- [ ] OpenCode connected to Kilo (`opencode auth login`, then `/models`)
- [ ] Scriptable installed on the iPhone
- [x] Open each URL in docs/jolpica-api.md in a browser; save the JSON to app/src/test/resources/

## Phase 1: Android data
- [x] Add dependencies and INTERNET permission; build passes
- [x] Models.kt, with unit tests that parse the saved JSON
- [ ] Schedule.kt, with tests: normal weekend, sprint weekend, missing time, empty list
- [ ] JolpicaApi.kt and Repository.kt with DataStore cache

## Phase 2: Android widget
- [ ] Static "Hello" Glance widget appears on the home screen
- [ ] Next session from cache
- [ ] RefreshWorker and "Refresh now" button
- [ ] Driver and team top 5
- [ ] Off-season, offline and first-run states

## Phase 3: iOS
- [ ] Script shows next session (medium widget)
- [ ] File cache and offline state
- [ ] Standings (widget parameter: next | drivers | teams)

## Phase 4: extras
- [ ] Favourites
- [ ] Podium
- [ ] Qualifying grid
- [ ] Weather

## Phase 5: design (after Phase 2 works)
- [ ] Download Exo 2 (you) and add it to res/font
- [ ] Apply theme A colors and sizes
- [ ] Custom font for heading and countdown on Android
- [ ] Test the font in a Scriptable widget
- [ ] Try themes B and C, then pick one
