# Android reference
Glance releases: https://developer.android.com/jetpack/androidx/releases/glance
Stable Glance: 1.2.0 (do not use alpha, or the separate "glance.adaptive" library).
compileSdk 35 or higher, minSdk 26 (java.time).

## Dependencies
- androidx.glance:glance-appwidget:1.2.0
- androidx.glance:glance-material3:1.2.0
- androidx.work:work-runtime-ktx
- androidx.datastore:datastore-preferences
- com.squareup.okhttp3:okhttp
- org.jetbrains.kotlinx:kotlinx-serialization-json (+ plugin org.jetbrains.kotlin.plugin.serialization, same version as Kotlin)
- Plugin org.jetbrains.kotlin.plugin.compose (same version as Kotlin; required for Glance @Composable lambdas such as provideContent)
For unlisted versions use the latest stable the IDE offers; add them to gradle/libs.versions.toml.

## Widget
```kotlin
class F1Widget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // read cache here
        provideContent {
            Column(GlanceModifier.fillMaxSize().padding(12.dp)) { Text("Hello F1") }
        }
    }
}
class F1WidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = F1Widget()
}
```
Import UI from androidx.glance.*, NOT androidx.compose.foundation or material.
(`dp` and `sp` come from androidx.compose.ui.unit.)

## Manifest
```xml
<uses-permission android:name="android.permission.INTERNET" />
<!-- inside <application> -->
<receiver android:name=".widget.F1WidgetReceiver" android:exported="true">
  <intent-filter><action android:name="android.appwidget.action.APPWIDGET_UPDATE" /></intent-filter>
  <meta-data android:name="android.appwidget.provider" android:resource="@xml/f1_widget_info" />
</receiver>
```
## res/xml/f1_widget_info.xml
```xml
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
    android:minWidth="250dp" android:minHeight="110dp"
    android:targetCellWidth="4" android:targetCellHeight="2"
    android:resizeMode="horizontal|vertical"
    android:updatePeriodMillis="0"
    android:initialLayout="@layout/glance_default_loading_layout"
    android:widgetCategory="home_screen" />
```
## Refresh
```kotlin
class RefreshWorker(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    override suspend fun doWork(): Result = try {
        Repository(applicationContext).refresh()
        F1Widget().updateAll(applicationContext) // import androidx.glance.appwidget.updateAll
        Result.success()
    } catch (e: IOException) { Result.retry() }
}

WorkManager.getInstance(context).enqueueUniquePeriodicWork(
    "f1-refresh", ExistingPeriodicWorkPolicy.KEEP,
    PeriodicWorkRequestBuilder<RefreshWorker>(3, TimeUnit.HOURS)
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .build())
```
## Parsing and time
`Json { ignoreUnknownKeys = true }`, `@SerialName("MRData")` for capitalised keys, optional fields `= null`.
`Instant.parse("${date}T${time}").atZone(ZoneId.systemDefault())`
