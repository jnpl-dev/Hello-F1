package com.example.f1widget.widget

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.compose.ui.unit.dp
import androidx.glance.layout.width
import com.example.f1widget.R

fun driverAssetKey(driverId: String?): String? {
    val id = driverId?.trim()?.lowercase() ?: return null
    val key = when (id) {
        "max_verstappen" -> "verstappen"
        else -> id
    }
    return key.takeIf { it in DriverAssetKeys }
}

fun teamAssetKey(constructorId: String?): String? {
    val id = constructorId?.trim()?.lowercase() ?: return null
    return when (id) {
        "red_bull" -> "redbullracing"
        "rb" -> "racingbulls"
        "aston_martin" -> "astonmartin"
        else -> id.takeIf { it in TeamAssetKeys }
    }
}

private val DriverAssetKeys = setOf(
    "albon", "alonso", "antonelli", "bearman", "bortoleto", "bottas", "colapinto",
    "gasly", "hadjar", "hamilton", "hulkenberg", "lawson", "leclerc", "norris",
    "ocon", "perez", "piastri", "russell", "sainz", "stroll", "verstappen"
)

private val TeamAssetKeys = setOf(
    "alpine", "astonmartin", "audi", "cadillac", "ferrari", "haas",
    "mclaren", "mercedes", "racingbulls", "redbullracing", "williams"
)

@DrawableRes
fun helmetRes(driverId: String?): Int? = when (driverAssetKey(driverId)) {
    "albon" -> R.drawable.helmet_albon
    "alonso" -> R.drawable.helmet_alonso
    "antonelli" -> R.drawable.helmet_antonelli
    "bearman" -> R.drawable.helmet_bearman
    "bortoleto" -> R.drawable.helmet_bortoleto
    "bottas" -> R.drawable.helmet_bottas
    "colapinto" -> R.drawable.helmet_colapinto
    "gasly" -> R.drawable.helmet_gasly
    "hadjar" -> R.drawable.helmet_hadjar
    "hamilton" -> R.drawable.helmet_hamilton
    "hulkenberg" -> R.drawable.helmet_hulkenberg
    "lawson" -> R.drawable.helmet_lawson
    "leclerc" -> R.drawable.helmet_leclerc
    "norris" -> R.drawable.helmet_norris
    "ocon" -> R.drawable.helmet_ocon
    "perez" -> R.drawable.helmet_perez
    "piastri" -> R.drawable.helmet_piastri
    "russell" -> R.drawable.helmet_russell
    "sainz" -> R.drawable.helmet_sainz
    "stroll" -> R.drawable.helmet_stroll
    "verstappen" -> R.drawable.helmet_verstappen
    else -> null
}

@DrawableRes
fun teamLogoRes(constructorId: String?): Int? = when (teamAssetKey(constructorId)) {
    "alpine" -> R.drawable.team_logo_alpine
    "astonmartin" -> R.drawable.team_logo_astonmartin
    "audi" -> R.drawable.team_logo_audi
    "cadillac" -> R.drawable.team_logo_cadillac
    "ferrari" -> R.drawable.team_logo_ferrari
    "haas" -> R.drawable.team_logo_haas
    "mclaren" -> R.drawable.team_logo_mclaren
    "mercedes" -> R.drawable.team_logo_mercedes
    "racingbulls" -> R.drawable.team_logo_racingbulls
    "redbullracing" -> R.drawable.team_logo_redbullracing
    "williams" -> R.drawable.team_logo_williams
    else -> null
}

@DrawableRes
fun teamWatermarkRes(constructorId: String?): Int? = when (teamAssetKey(constructorId)) {
    "alpine" -> R.drawable.team_watermark_alpine
    "astonmartin" -> R.drawable.team_watermark_astonmartin
    "audi" -> R.drawable.team_watermark_audi
    "cadillac" -> R.drawable.team_watermark_cadillac
    "ferrari" -> R.drawable.team_watermark_ferrari
    "haas" -> R.drawable.team_watermark_haas
    "mclaren" -> R.drawable.team_watermark_mclaren
    "mercedes" -> R.drawable.team_watermark_mercedes
    "racingbulls" -> R.drawable.team_watermark_racingbulls
    "redbullracing" -> R.drawable.team_watermark_redbullracing
    "williams" -> R.drawable.team_watermark_williams
    else -> null
}

@DrawableRes
fun teamCarRes(constructorId: String?): Int? = when (teamAssetKey(constructorId)) {
    "alpine" -> R.drawable.team_car_alpine
    "astonmartin" -> R.drawable.team_car_astonmartin
    "audi" -> R.drawable.team_car_audi
    "cadillac" -> R.drawable.team_car_cadillac
    "ferrari" -> R.drawable.team_car_ferrari
    "haas" -> R.drawable.team_car_haas
    "mclaren" -> R.drawable.team_car_mclaren
    "mercedes" -> R.drawable.team_car_mercedes
    "racingbulls" -> R.drawable.team_car_racingbulls
    "redbullracing" -> R.drawable.team_car_redbullracing
    "williams" -> R.drawable.team_car_williams
    else -> null
}

@Composable
fun DriverHelmetImage(
    driverId: String?,
    size: Dp,
    modifier: GlanceModifier = GlanceModifier,
    fallbackLabel: String = "HELMET"
) {
    val res = helmetRes(driverId)
    if (res != null) {
        Image(
            provider = ImageProvider(res),
            contentDescription = null,
            modifier = modifier.width(size).height(size),
            contentScale = ContentScale.Fit
        )
    } else {
        MediaSlot(
            label = fallbackLabel,
            shape = MediaShape.CIRCLE,
            tone = MediaTone.WHITE,
            modifier = modifier.width(size).height(size),
            labelSize = 8f,
            maxWidth = size.value * 0.72f
        )
    }
}

@Composable
fun TeamLogoImage(
    constructorId: String?,
    size: Dp,
    modifier: GlanceModifier = GlanceModifier,
    fallbackLabel: String = teamCode(constructorId)
) {
    val res = teamLogoRes(constructorId)
    if (res != null) {
        Image(
            provider = ImageProvider(res),
            contentDescription = null,
            modifier = modifier.width(size).height(size),
            contentScale = ContentScale.Fit
        )
    } else {
        MediaSlot(
            label = fallbackLabel,
            shape = MediaShape.LOGO,
            tone = MediaTone.WHITE,
            modifier = modifier.width(size).height(size),
            labelSize = 8f,
            maxWidth = size.value * 0.72f
        )
    }
}

@Composable
fun TeamCarImage(
    constructorId: String?,
    modifier: GlanceModifier = GlanceModifier,
    fallbackLabel: String = "CAR"
) {
    val res = teamCarRes(constructorId)
    if (res != null) {
        Image(
            provider = ImageProvider(res),
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Fit
        )
    } else {
        MediaSlot(
            label = fallbackLabel,
            shape = MediaShape.CAR,
            tone = MediaTone.WHITE,
            modifier = modifier,
            labelSize = 9f
        )
    }
}

@Composable
fun TeamWatermarkImage(
    constructorId: String?,
    modifier: GlanceModifier = GlanceModifier
) {
    val res = teamWatermarkRes(constructorId) ?: return
    Image(
        provider = ImageProvider(res),
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
}

@Composable
fun WatermarkBackdrop(
    constructorId: String?,
    width: Dp,
    height: Dp,
    alignment: Alignment = Alignment.CenterEnd,
    startInset: Dp = 0.dp,
    endInset: Dp = 0.dp,
    topInset: Dp = 0.dp
) {
    if (teamWatermarkRes(constructorId) == null) return
    Box(
        modifier = GlanceModifier.fillMaxSize().padding(start = startInset, top = topInset, end = endInset),
        contentAlignment = alignment
    ) {
        TeamWatermarkImage(
            constructorId = constructorId,
            modifier = GlanceModifier.width(width).height(height)
        )
    }
}

/** A car overlapping the lower half of its team logo, like a helmet over the driver widget logo. */
@Composable
fun CarOverLogo(constructorId: String?, carWidth: Float, logo: Float, logoAlignment: Alignment = Alignment.TopCenter) {
    val carHeight = carWidth / 4.44f
    val height = logo + carHeight * 0.3f
    Box(modifier = GlanceModifier.width(carWidth.dp).height(height.dp)) {
        Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = logoAlignment) {
            TeamWatermarkImage(constructorId, GlanceModifier.width(logo.dp).height(logo.dp))
        }
        Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            TeamCarImage(constructorId = constructorId, modifier = GlanceModifier.width(carWidth.dp).height(carHeight.dp))
        }
    }
}
