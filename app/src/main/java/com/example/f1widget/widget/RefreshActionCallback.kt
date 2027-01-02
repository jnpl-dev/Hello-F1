package com.example.f1widget.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.example.f1widget.work.requestImmediateRefresh

class RefreshActionCallback : ActionCallback {
    // The refresh runs as work: a broadcast can be killed before several requests finish.
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) = requestImmediateRefresh(context, replace = true)
}
