package com.example.f1widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.lifecycle.lifecycleScope
import com.example.f1widget.data.Repository
import com.example.f1widget.domain.driverName
import com.example.f1widget.ui.Accent
import com.example.f1widget.ui.Background
import com.example.f1widget.ui.Card
import com.example.f1widget.ui.Label
import com.example.f1widget.ui.Muted
import com.example.f1widget.ui.Pill
import com.example.f1widget.ui.PinHelpDialog
import com.example.f1widget.ui.Surface
import com.example.f1widget.ui.WidgetKind
import com.example.f1widget.ui.WidgetPreview
import com.example.f1widget.widget.FavouriteChoice
import com.example.f1widget.widget.FavouriteDriverWidget
import com.example.f1widget.widget.FavouriteTeamWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Stores what one placed widget shows; null follows the app favourite. */
suspend fun applyChoice(context: Context, appWidgetId: Int, kind: WidgetKind, choice: String?) {
    val id = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
    updateAppWidgetState(context, id) { prefs ->
        if (choice == null) prefs.remove(FavouriteChoice) else prefs[FavouriteChoice] = choice
    }
    val widget = if (kind == WidgetKind.FAVOURITE_DRIVER) FavouriteDriverWidget() else FavouriteTeamWidget()
    widget.update(context, id)
}

/** Applies the choice made in the app to the widget the launcher just pinned. */
class PinnedWidgetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val kind = WidgetKind.entries.firstOrNull { it.name == intent.getStringExtra(WidgetConfigActivity.EXTRA_KIND) }
        val choice = intent.getStringExtra(EXTRA_CHOICE)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID || kind == null) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                applyChoice(context.applicationContext, appWidgetId, kind, choice)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val EXTRA_CHOICE = "choice"
    }
}

/** "Set up widget": shown by the launcher when adding or reconfiguring, and by the in-app Add button. */
class WidgetConfigActivity : ComponentActivity() {
    private var pinHelp by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val provider = AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId)?.provider?.className
        val kind = WidgetKind.entries.firstOrNull {
            it.receiver.name == provider || it.name == intent.getStringExtra(EXTRA_KIND)
        }?.takeIf { it.configurable }
        // Backing out must not leave a half set up widget behind.
        setResult(RESULT_CANCELED)
        if (kind == null) {
            finish()
            return
        }
        val dark = SystemBarStyle.dark(Background.toArgb())
        enableEdgeToEdge(dark, dark)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Background, surface = Surface)) {
                Setup(kind) { choice -> confirm(appWidgetId, kind, choice) }
                if (pinHelp) PinHelpDialog { pinHelp = false }
            }
        }
    }

    @Composable
    private fun Setup(kind: WidgetKind, onConfirm: (String?) -> Unit) {
        val snapshot by Repository(applicationContext).snapshots.collectAsState(null)
        var choice by rememberSaveable { mutableStateOf<String?>(null) }
        val isDriver = kind == WidgetKind.FAVOURITE_DRIVER
        val options = if (isDriver) {
            snapshot?.driverStandings.orEmpty().map { it.driver.driverId to driverName(it.driver) }
        } else {
            snapshot?.constructorStandings.orEmpty().map { it.constructor.constructorId to it.constructor.name }
        }
        val favourite = if (isDriver) snapshot?.favouriteDriverId else snapshot?.favouriteConstructorId
        val followName = options.firstOrNull { it.first == favourite }?.second ?: "none chosen yet"
        Column(Modifier.fillMaxSize().background(Background).safeDrawingPadding().padding(16.dp)) {
            Label("Set up widget", 28, heading = true)
            Label(
                "${stringResource(kind.title)}: which ${if (isDriver) "driver" else "team"} should it show?",
                13, Muted
            )
            Box(Modifier.padding(vertical = 10.dp)) { WidgetPreview(kind, snapshot, choice) }
            LazyColumn(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                item {
                    Card(corner = 14.dp, selected = Accent.takeIf { choice == null }, onClick = { choice = null }) {
                        Label("Follow my favourite", 15, heading = true)
                        Label(followName, 12, Muted)
                    }
                }
                items(options) { (id, name) ->
                    Card(corner = 14.dp, selected = Accent.takeIf { choice == id }, onClick = { choice = id }) {
                        Label(name, 14)
                    }
                }
            }
            Pill("Add widget", modifier = Modifier.fillMaxWidth()) { onConfirm(choice) }
        }
    }

    private fun confirm(appWidgetId: Int, kind: WidgetKind, choice: String?) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            // Opened from the app: ask the launcher to place it.
            val requested = pinWidget(this, kind, choice)
            lifecycleScope.launch {
                delay(PIN_WAIT_MS)
                if (!requested || hasWindowFocus()) pinHelp = true else finish()
            }
            return
        }
        lifecycleScope.launch {
            applyChoice(applicationContext, appWidgetId, kind, choice)
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
            finish()
        }
    }

    companion object {
        const val EXTRA_KIND = "kind"
    }
}
