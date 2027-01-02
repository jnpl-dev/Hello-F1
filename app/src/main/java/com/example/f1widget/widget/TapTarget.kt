package com.example.f1widget.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.glance.GlanceModifier
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import com.example.f1widget.AppTab
import com.example.f1widget.MainActivity

fun openApp(context: Context, tab: AppTab): Action = actionStartActivity(
    Intent(context, MainActivity::class.java)
        // The data URI keeps each tab's PendingIntent distinct.
        .setData(Uri.parse("p1://tab/${tab.name}"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
)

@Composable
fun TapTarget(context: Context, tab: AppTab, content: @Composable () -> Unit) {
    Box(modifier = GlanceModifier.fillMaxSize().clickable(openApp(context, tab))) { content() }
}
