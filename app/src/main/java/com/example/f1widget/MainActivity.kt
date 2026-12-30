package com.example.f1widget

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.f1widget.data.Repository
import com.example.f1widget.widget.F1Widget
import com.example.f1widget.work.RefreshWorker
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class MainActivity : Activity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var refreshButton: Button
    private lateinit var statusText: TextView
    private var refreshing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        schedulePeriodicRefresh()

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }
        val title = TextView(this).apply { text = "F1 Widget" }
        refreshButton = Button(this).apply {
            text = "Refresh now"
            setOnClickListener { refreshNow() }
        }
        statusText = TextView(this).apply { text = "" }
        layout.addView(title)
        layout.addView(refreshButton)
        layout.addView(statusText)
        setContentView(layout)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun schedulePeriodicRefresh() {
        val request = PeriodicWorkRequestBuilder<RefreshWorker>(3, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        WorkManager.getInstance(applicationContext).enqueueUniquePeriodicWork(
            "f1-refresh",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    private fun refreshNow() {
        if (refreshing) return
        refreshing = true
        refreshButton.isEnabled = false
        statusText.text = "Refreshing…"
        scope.launch {
            try {
                Repository(applicationContext).refresh()
                F1Widget().updateAll(applicationContext)
                statusText.text = "Updated"
            } catch (e: IOException) {
                statusText.text = "Refresh failed — showing cached data"
            } finally {
                refreshing = false
                refreshButton.isEnabled = true
            }
        }
    }
}
