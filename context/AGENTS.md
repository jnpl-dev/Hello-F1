# Agent instructions: P1 (F1 widgets for Android)

Kotlin app with Jetpack Glance widgets and a Compose UI.

## Read before working
| File | When |
|---|---|
| context/01-requirements.md, 02-boundaries.md, 04-tasks.md, 05-progress.md | every session |
| context/03-architecture.md | before adding files |
| context/docs/jolpica-api.md | any data code |
| context/docs/android-glance.md | any widget code |
| context/docs/open-meteo-api.md | weather only |
| context/06-design.md | any UI code |

## Work loop
1. State a short plan, then edit.
2. Verify: `gradlew.bat testDebugUnitTest assembleDebug`.
3. Log it in 05-progress.md.
4. If the same error fails twice, stop and describe it.

## Never guess
Use only API fields and library calls found in context/docs or already compiling in the project.
If something is missing, say so and ask.
