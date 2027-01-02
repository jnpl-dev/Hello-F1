package com.example.f1widget.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.example.f1widget.data.Repository
import java.io.IOException

class RefreshActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val repository = Repository(context)
        try {
            repository.refresh()
        } catch (e: IOException) {
            repository.markRefreshFailed(network = true)
        } catch (e: Exception) {
            repository.markRefreshFailed()
        }
        updateAllWidgets(context)
    }
}
