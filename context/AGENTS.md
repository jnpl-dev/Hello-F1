# Agent instructions: personal F1 widgets

## What this is
Home screen widgets showing F1 schedule and standings.
- Android: Kotlin + Jetpack Glance (this Android Studio project).
- iOS: one Scriptable script at `scriptable/f1-widget.js` (no Xcode, no Mac).

## Read before working
| File | When |
|---|---|
| context/01-requirements.md | every session |
| context/02-boundaries.md | every session |
| context/03-architecture.md | before adding files |
| context/04-tasks.md | every session |
| context/05-progress.md | every session (read, then update) |
| context/docs/jolpica-api.md | any data code |
| context/docs/android-glance.md | any Android code |
| context/docs/ios-scriptable.md | any iOS code |
| context/docs/open-meteo-api.md | weather task only |
| context/06-design.md | any UI code |
| context/docs/fonts.md | font work |

## Work loop
1. Take the first unchecked task in 04-tasks.md. Do only that one.
2. State a short plan, then edit.
3. Verify: `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` (Windows: `gradlew.bat`).
4. Tick the box only when verification passes. Log it in 05-progress.md.
5. Stop and report. If the same error fails twice, stop and describe it.

## Never guess
Use only API fields and library calls found in context/docs or already compiling in the project.
If something is missing, say so and ask.
