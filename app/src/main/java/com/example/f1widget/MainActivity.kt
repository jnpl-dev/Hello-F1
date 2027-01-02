package com.example.f1widget

import android.Manifest
import android.app.PendingIntent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.example.f1widget.data.Repository
import com.example.f1widget.ui.Accent
import com.example.f1widget.ui.Background
import com.example.f1widget.ui.CalendarScreen
import com.example.f1widget.ui.FavouritesScreen
import com.example.f1widget.ui.HomeScreen
import com.example.f1widget.ui.Label
import com.example.f1widget.ui.Muted
import com.example.f1widget.ui.PinHelpDialog
import com.example.f1widget.ui.StandingsScreen
import com.example.f1widget.ui.Surface
import com.example.f1widget.ui.WidgetKind
import com.example.f1widget.ui.WidgetsScreen
import com.example.f1widget.ui.Wide
import com.example.f1widget.widget.teamPalette
import com.example.f1widget.widget.updateAllWidgets
import com.example.f1widget.work.ensurePeriodicRefresh
import com.example.f1widget.work.ensureRefreshScheduled
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Bottom bar entries; team standings shares the Standings entry. */
private val NavItems = listOf(
    Triple(AppTab.HOME, "Home", "M3 11l9-8 9 8M5 10v11h14V10"),
    Triple(AppTab.STANDINGS, "Standings", "M4 20V10M12 20V4M20 20v-7"),
    Triple(AppTab.CALENDAR, "Calendar", "M4 6h16v15H4zM4 11h16M8 3v5M16 3v5"),
    Triple(AppTab.FAVOURITES, "Favourites", "M12 3l2.8 5.8 6.2.9-4.5 4.4 1 6.3-5.5-3-5.5 3 1-6.3L3 9.7l6.2-.9z"),
    Triple(AppTab.WIDGETS, "Widgets", "M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z")
)

class MainActivity : ComponentActivity() {
    private lateinit var repository: Repository
    private var tab by mutableStateOf(AppTab.HOME)
    private var status by mutableStateOf<String?>(null)
    private var pinHelp by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = SystemBarStyle.dark(Background.toArgb())
        enableEdgeToEdge(dark, dark)
        repository = Repository(applicationContext)
        tab = savedInstanceState?.getString(STATE_TAB)?.let(::appTab) ?: appTab(intent.data?.lastPathSegment)
        ensurePeriodicRefresh(applicationContext)
        lifecycleScope.launch {
            if (!repository.snapshots.first().hasCache) ensureRefreshScheduled(applicationContext)
        }
        // Only a cold start from the launcher; widget taps go straight to their screen.
        val splash = savedInstanceState == null && intent.data == null
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Background, surface = Surface)) {
                var showSplash by remember { mutableStateOf(splash) }
                Box {
                    App()
                    AnimatedVisibility(showSplash, enter = EnterTransition.None, exit = fadeOut(tween(450))) {
                        Splash { showSplash = false }
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(STATE_TAB, tab.name)
        super.onSaveInstanceState(outState)
    }

    @Composable
    private fun App() {
        val snapshot by repository.snapshots.collectAsState(null)
        val now by produceState(Instant.now()) {
            while (true) {
                delay(30_000)
                value = Instant.now()
            }
        }
        BackHandler(tab != AppTab.HOME) { tab = AppTab.HOME }
        if (pinHelp) PinHelpDialog { pinHelp = false }
        Column(Modifier.fillMaxSize().background(Background).safeDrawingPadding()) {
            val data = snapshot
            val accent = data?.favouriteConstructorId?.takeIf { data.teamAccent }
                ?.let { Color(teamPalette(it).primary) } ?: Accent
            Box(Modifier.weight(1f)) {
                if (data != null) {
                    AnimatedContent(
                        targetState = tab,
                        transitionSpec = {
                            val forward = targetState.ordinal > initialState.ordinal
                            (fadeIn(tween(260)) + slideInHorizontally(tween(260)) { if (forward) it / 8 else -it / 8 }) togetherWith
                                fadeOut(tween(160))
                        },
                        label = "tab"
                    ) { shown -> when (shown) {
                        AppTab.HOME -> HomeScreen(data, accent, now, status, ::refresh) { tab = AppTab.FAVOURITES }
                        AppTab.STANDINGS, AppTab.TEAM_STANDINGS ->
                            StandingsScreen(data, accent, now, shown == AppTab.TEAM_STANDINGS) {
                                tab = if (it) AppTab.TEAM_STANDINGS else AppTab.STANDINGS
                            }
                        AppTab.CALENDAR -> CalendarScreen(data, accent) { repository.roundResults(it.season, it.round) }
                        AppTab.FAVOURITES -> FavouritesScreen(
                            data, accent,
                            onDriver = { save { repository.setFavouriteDriver(it) } },
                            onTeam = { save { repository.setFavouriteConstructor(it) } },
                            onTeamAccent = { save { repository.setTeamAccent(it) } },
                            on24Hour = { save { repository.setUse24Hour(it) } },
                            onReminders = ::setReminders
                        )
                        AppTab.WIDGETS -> WidgetsScreen(data, accent, ::addWidget)
                    } }
                }
            }
            NavBar(accent)
        }
    }

    @Composable
    private fun NavBar(accent: Color) {
        Row(Modifier.padding(8.dp).clip(RoundedCornerShape(24.dp)).background(Surface).padding(6.dp)) {
            NavItems.forEach { (item, title, path) ->
                val active = tab == item || (item == AppTab.STANDINGS && tab == AppTab.TEAM_STANDINGS)
                val color by animateColorAsState(if (active) accent else Muted, label = "nav")
                val highlight by animateColorAsState(
                    if (active) accent.copy(alpha = 0.18f) else Color.Transparent, label = "highlight"
                )
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                        .background(highlight)
                        .clickable { tab = item }.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val shape = PathParser().parsePathString(path).toPath()
                    Canvas(Modifier.size(22.dp)) {
                        // Icon paths are drawn on a 24 unit grid.
                        scale(size.width / 24f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                            drawPath(shape, color, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                    Label(title, 9, color, maxLines = 1)
                }
            }
        }
    }

    @Composable
    private fun Splash(onDone: () -> Unit) {
        val logo = remember { Animatable(0f) }
        val subtitle = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            logo.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow))
            subtitle.animateTo(1f, tween(350))
            delay(500)
            onDone()
        }
        Column(
            Modifier.fillMaxSize().background(Background).clickable(onClick = onDone),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Label(
                "P1", 72, Accent, heading = true, family = Wide,
                modifier = Modifier.graphicsLayer {
                    alpha = logo.value.coerceIn(0f, 1f)
                    scaleX = 0.6f + 0.4f * logo.value
                    scaleY = 0.6f + 0.4f * logo.value
                }
            )
            Label(
                "Your Formula race companion", 14, Muted,
                modifier = Modifier.graphicsLayer {
                    alpha = subtitle.value
                    translationY = (1f - subtitle.value) * 40f
                }
            )
        }
    }

    private fun save(action: suspend () -> Unit) {
        lifecycleScope.launch {
            action()
            updateAllWidgets(applicationContext)
        }
    }

    private val askNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                save { repository.setReminders(true) }
            } else {
                Toast.makeText(this, "Notifications are blocked. Allow them in App settings.", Toast.LENGTH_LONG).show()
            }
        }

    private fun setReminders(on: Boolean) {
        if (on && Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            save { repository.setReminders(on) }
        }
    }

    private fun refresh() {
        if (status == REFRESHING) return
        status = REFRESHING
        lifecycleScope.launch {
            status = try {
                repository.refresh()
                "Updated"
            } catch (e: IOException) {
                repository.markRefreshFailed(network = true)
                "Retry"
            } catch (e: Exception) {
                repository.markRefreshFailed()
                "Retry"
            }
            updateAllWidgets(applicationContext)
        }
    }

    private fun addWidget(kind: WidgetKind) {
        if (kind.configurable) {
            startActivity(
                Intent(this, WidgetConfigActivity::class.java)
                    .putExtra(WidgetConfigActivity.EXTRA_KIND, kind.name)
            )
        } else {
            val requested = pinWidget(this, kind, null)
            lifecycleScope.launch {
                // A confirmation sheet would have taken focus by now.
                delay(PIN_WAIT_MS)
                if (!requested || hasWindowFocus()) pinHelp = true
            }
        }
    }

    private companion object {
        const val STATE_TAB = "tab"
        const val REFRESHING = "Refreshing…"
    }
}

const val PIN_WAIT_MS = 1500L

/** Asks the launcher to pin [kind]; false when it cannot. [choice] is applied once it is placed. */
fun pinWidget(context: android.content.Context, kind: WidgetKind, choice: String?): Boolean {
    val manager = AppWidgetManager.getInstance(context)
    if (!manager.isRequestPinAppWidgetSupported) return false
    val callback = choice?.let {
        PendingIntent.getBroadcast(
            context,
            kind.ordinal,
            Intent(context, PinnedWidgetReceiver::class.java)
                .putExtra(WidgetConfigActivity.EXTRA_KIND, kind.name)
                .putExtra(PinnedWidgetReceiver.EXTRA_CHOICE, it),
            // Mutable so the launcher can fill in the new widget id.
            PendingIntent.FLAG_UPDATE_CURRENT or
                (if (android.os.Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
        )
    }
    return manager.requestPinAppWidget(ComponentName(context, kind.receiver), null, callback)
}
