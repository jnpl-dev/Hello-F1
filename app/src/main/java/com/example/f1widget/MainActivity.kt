package com.example.f1widget

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.f1widget.data.ConstructorStanding
import com.example.f1widget.data.DriverStanding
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
    private lateinit var repository: Repository
    private lateinit var refreshButton: Button
    private lateinit var statusText: TextView
    private lateinit var driverSpinner: Spinner
    private lateinit var teamSpinner: Spinner
    private var driverOptions: List<DriverStanding> = emptyList()
    private var teamOptions: List<ConstructorStanding> = emptyList()
    private var refreshing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = Repository(applicationContext)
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
        val driverLabel = TextView(this).apply { text = "Favourite driver" }
        driverSpinner = Spinner(this)
        val teamLabel = TextView(this).apply { text = "Favourite team" }
        teamSpinner = Spinner(this)
        layout.addView(title)
        layout.addView(refreshButton)
        layout.addView(statusText)
        layout.addView(driverLabel)
        layout.addView(driverSpinner)
        layout.addView(teamLabel)
        layout.addView(teamSpinner)
        layout.addView(TextView(this).apply { text = "Weather data by Open-Meteo.com" })
        setContentView(layout)

        loadFavouritesAndStandings()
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
                repository.refresh()
                F1Widget().updateAll(applicationContext)
                statusText.text = "Updated"
                loadFavouritesAndStandings()
            } catch (e: IOException) {
                statusText.text = "Refresh failed — showing cached data"
            } finally {
                refreshing = false
                refreshButton.isEnabled = true
            }
        }
    }

    private fun loadFavouritesAndStandings() {
        scope.launch {
            val drivers = repository.driverStandings()
            val teams = repository.constructorStandings()
            val favDriverId = repository.favouriteDriverId()
            val favTeamId = repository.favouriteConstructorId()

            driverOptions = drivers
            teamOptions = teams

            val driverNames = listOf("None") +
                drivers.map { "${it.driver.givenName} ${it.driver.familyName}" }
            val teamNames = listOf("None") + teams.map { it.constructor.name }

            driverSpinner.onItemSelectedListener = null
            teamSpinner.onItemSelectedListener = null

            driverSpinner.adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_item,
                driverNames
            ).apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
            val driverIndex = drivers.indexOfFirst { it.driver.driverId == favDriverId }
            driverSpinner.setSelection(if (driverIndex >= 0) driverIndex + 1 else 0, false)

            teamSpinner.adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_item,
                teamNames
            ).apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
            val teamIndex = teams.indexOfFirst { it.constructor.constructorId == favTeamId }
            teamSpinner.setSelection(if (teamIndex >= 0) teamIndex + 1 else 0, false)

            driverSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    val selected = if (position == 0) null else driverOptions.getOrNull(position - 1)?.driver?.driverId
                    saveFavourite { repository.setFavouriteDriver(selected) }
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }

            teamSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    val selected = if (position == 0) null else teamOptions.getOrNull(position - 1)?.constructor?.constructorId
                    saveFavourite { repository.setFavouriteConstructor(selected) }
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
        }
    }

    private fun saveFavourite(action: suspend () -> Unit) {
        scope.launch {
            action()
            F1Widget().updateAll(applicationContext)
        }
    }
}
