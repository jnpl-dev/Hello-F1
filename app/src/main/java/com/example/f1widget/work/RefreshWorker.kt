package com.example.f1widget.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.f1widget.data.Repository
import com.example.f1widget.widget.updateAllWidgets
import java.io.IOException

class RefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        ensurePeriodicRefresh(applicationContext)
        val repository = Repository(applicationContext)
        return try {
            repository.refresh()
            updateAllWidgets(applicationContext)
            Result.success()
        } catch (e: IOException) {
            repository.markRefreshFailed(network = true)
            updateAllWidgets(applicationContext)
            Result.retry()
        } catch (e: Exception) {
            repository.markRefreshFailed()
            updateAllWidgets(applicationContext)
            Result.retry()
        }
    }
}
