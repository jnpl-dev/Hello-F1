# Progress log
Append one entry per task: date, task, files changed, verification result, open issues.

## 2026-12-30 - setup session
- Created Android project (Kotlin DSL, minSdk 26, compileSdk/targetSdk 36, AGP 8.13.0, Gradle 8.14.3, Kotlin 2.2.20), moved context files into context/, added .gitignore and opencode.json.
- Downloaded 2026 Jolpica fixtures to app/src/test/resources/: races.json, driverstandings.json, constructorstandings.json, results.json, qualifying.json.
- Added Glance 1.2.0, WorkManager 2.12.0, DataStore 1.3.0, OkHttp 5.4.0, kotlinx-serialization-json 1.9.0 and INTERNET permission.
- Verification: `./gradlew.bat assembleDebug` BUILD SUCCESSFUL; `./gradlew.bat testDebugUnitTest` BUILD SUCCESSFUL (NO-SOURCE, no tests yet).
- Open issues: docs/jolpica-api.md mismatches reported, awaiting approval to edit; app not yet run on a phone; OkHttp pinned to 5.4.0 (5.5.1 requires compileSdk 37); kotlinx-serialization-json pinned to 1.9.0 (newer stable requires Kotlin 2.3+).
