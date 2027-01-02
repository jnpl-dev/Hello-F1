# Glance records widget class names in its own store and creates action callbacks by name,
# so they must not change between builds.
-keepnames class * extends androidx.glance.appwidget.GlanceAppWidget
-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(); }
