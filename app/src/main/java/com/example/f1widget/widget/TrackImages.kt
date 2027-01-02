package com.example.f1widget.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.unit.ColorProvider
import com.example.f1widget.R
import com.example.f1widget.data.Race
import com.example.f1widget.domain.circuitKey

/** Null when the circuit has no bundled outline. */
fun trackRes(race: Race): Int? = when (circuitKey(race)) {
    "albert_park" -> R.drawable.track_albert_park
    "americas" -> R.drawable.track_americas
    "bahrain" -> R.drawable.track_bahrain
    "baku" -> R.drawable.track_baku
    "catalunya" -> R.drawable.track_catalunya
    "hungaroring" -> R.drawable.track_hungaroring
    "imola" -> R.drawable.track_imola
    "interlagos" -> R.drawable.track_interlagos
    "istanbul" -> R.drawable.track_istanbul
    "jeddah" -> R.drawable.track_jeddah
    "losail" -> R.drawable.track_losail
    "madring" -> R.drawable.track_madring
    "marina_bay" -> R.drawable.track_marina_bay
    "miami" -> R.drawable.track_miami
    "monaco" -> R.drawable.track_monaco
    "monza" -> R.drawable.track_monza
    "portimao" -> R.drawable.track_portimao
    "red_bull_ring" -> R.drawable.track_red_bull_ring
    "rodriguez" -> R.drawable.track_rodriguez
    "shanghai" -> R.drawable.track_shanghai
    "silverstone" -> R.drawable.track_silverstone
    "spa" -> R.drawable.track_spa
    "suzuka" -> R.drawable.track_suzuka
    "vegas" -> R.drawable.track_vegas
    "villeneuve" -> R.drawable.track_villeneuve
    "yas_marina" -> R.drawable.track_yas_marina
    "zandvoort" -> R.drawable.track_zandvoort
    else -> null
}

@Composable
fun TrackImage(res: Int, size: Float, alpha: Long = 0xCCFFFFFF) {
    Image(
        provider = ImageProvider(res),
        contentDescription = "Circuit outline",
        modifier = GlanceModifier.size(size.dp),
        colorFilter = ColorFilter.tint(ColorProvider(Color(alpha)))
    )
}

/** Draws the circuit on the right of a card, behind its text. */
@Composable
fun WithTrack(race: Race, card: @Composable () -> Unit) {
    val res = trackRes(race)
    val metrics = widgetMetrics()
    Box(modifier = GlanceModifier.fillMaxSize()) {
        card()
        if (res != null && metrics.width >= 200f) {
            Box(
                modifier = GlanceModifier.fillMaxSize().padding(end = 16.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                TrackImage(res, minOf(metrics.innerHeight(12) * 0.85f, metrics.innerWidth(12) * 0.4f).coerceIn(56f, 130f))
            }
        }
    }
}
