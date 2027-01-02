package com.example.f1widget.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

private const val PERIODIC_WORK = "f1-refresh"
private const val IMMEDIATE_WORK = "f1-refresh-once"

fun ensurePeriodicRefresh(context: Context) {
    val request = PeriodicWorkRequestBuilder<RefreshWorker>(3, TimeUnit.HOURS)
        .setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
        )
        .build()
    WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
        PERIODIC_WORK,
        ExistingPeriodicWorkPolicy.KEEP,
        request
    )
}

/** [replace] restarts a queued run, for a tap that should not wait out an old backoff. */
fun requestImmediateRefresh(context: Context, replace: Boolean = false) {
    val request = OneTimeWorkRequestBuilder<RefreshWorker>()
        .setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
        )
        .build()
    WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
        IMMEDIATE_WORK,
        if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
        request
    )
}

fun ensureRefreshScheduled(context: Context) {
    ensurePeriodicRefresh(context)
    requestImmediateRefresh(context)
}
