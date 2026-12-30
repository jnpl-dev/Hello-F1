package com.example.f1widget.work

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.f1widget.data.Repository
import com.example.f1widget.widget.F1Widget
import java.io.IOException

class RefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = try {
        Repository(applicationContext).refresh()
        F1Widget().updateAll(applicationContext)
        Result.success()
    } catch (e: IOException) {
        Result.retry()
    }
}
