package com.example.f1widget.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.unit.ColorProvider
import androidx.compose.ui.graphics.Color
import com.example.f1widget.R

@Composable
fun OfflineIndicator(
    text: String,
    color: Int = Pal.Muted,
    textSize: Int = 10,
    iconSize: Int = 12,
    modifier: GlanceModifier = GlanceModifier,
    maxWidth: Float? = null
) {
    val metrics = widgetMetrics()
    val icon = metrics.dim(iconSize.toFloat()).coerceAtLeast(8f)
    val gap = metrics.dim(4f).coerceAtLeast(2f)
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        WidgetIcon(WIcon.CLOUD_OFF, icon.dp, color)
        Spacer(GlanceModifier.width(gap.dp))
        F1Text(
            text,
            textSize.toFloat(),
            color,
            bold = false,
            italic = false,
            lineHeight = textSize * 1.5f,
            maxWidth = maxWidth ?: metrics.innerWidth(16),
            maxLines = 1
        )
    }
}

@Composable
fun EmptyDataCard(
    label: String,
    title: String,
    message: String,
    state: WidgetState,
    shape: WidgetShape
) {
    val metrics = widgetMetrics()
    val pad = if (shape.tall) 14 else if (shape.narrow) 10 else 12
    val contentWidth = metrics.innerWidth(pad)
    val titleSize = if (shape.tall) 24f else 20f
    DarkCard(pad) {
        F1Text(label, 11f, Pal.Muted, bold = true, italic = false, maxWidth = contentWidth, maxLines = 1)
        Spacer(GlanceModifier.height(metrics.dim(4f).dp))
        F1Text(title, titleSize.toFloat(), Pal.Text, maxWidth = contentWidth, maxLines = 2, lineHeight = titleSize * 1.3f)
        Spacer(GlanceModifier.height(metrics.dim(4f).dp))
        F1Text(message, 12f, Pal.Muted, maxWidth = contentWidth, maxLines = 3, bold = false, italic = false, lineHeight = 18f)
        Spacer(GlanceModifier.defaultWeight())
        if (state.offline) {
            OfflineIndicator(state.offlineUpdated, Pal.Muted, 10, 12)
        }
    }
}

@Composable
private fun LoadBar(width: Int, height: Int, radius: Int = 100, modifier: GlanceModifier = GlanceModifier) {
    Box(
        modifier = modifier
            .width(width.dp)
            .height(height.dp)
            .background(ColorProvider(Color(Pal.Surface)))
            .cornerRadius(radius.dp)
    ) {}
}

@Composable
fun LoadingForShape(shape: WidgetShape) {
    when {
        shape.short -> LoadingPill()
        !shape.narrow && shape.tall -> LoadingTall()
        !shape.narrow -> LoadingWide()
        else -> LoadingSquare()
    }
}

@Composable
private fun LoadingPill() {
    val metrics = widgetMetrics()
    val pad = 10
    val barHeight = metrics.dim(16f).toInt().coerceAtLeast(6)
    val barWidth = metrics.innerWidth(pad).toInt().coerceAtLeast(24)
    DarkCard(pad) {
        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            F1Text("LOADING", 13f, Pal.Text, lineHeight = 20f, maxWidth = barWidth * 0.6f, maxLines = 1)
            Spacer(GlanceModifier.defaultWeight())
            LoadBar(metrics.dim(56f).toInt().coerceAtLeast(24), barHeight)
        }
    }
}

@Composable
private fun LoadingSquare() {
    val metrics = widgetMetrics()
    val pad = 10
    val contentWidth = metrics.innerWidth(pad)
    DarkCard(pad) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            LoadBar((contentWidth * 0.65f).toInt().coerceAtLeast(24), metrics.dim(12f).toInt().coerceAtLeast(5))
            Spacer(GlanceModifier.defaultWeight())
            LoadBar((contentWidth * 0.85f).toInt().coerceAtLeast(32), metrics.dim(40f).toInt().coerceAtLeast(14), radius = 12)
            Spacer(GlanceModifier.defaultWeight())
            F1Text("GETTING RACE DATA", 11f, Pal.Muted, bold = true, italic = false, lineHeight = 17f, maxWidth = contentWidth, maxLines = 2)
        }
    }
}

@Composable
private fun LoadingWide() {
    val metrics = widgetMetrics()
    val pad = 12
    val contentWidth = metrics.innerWidth(pad)
    val rightWidth = (contentWidth * 0.42f).coerceAtLeast(40f)
    val gap = metrics.dim(16f)
    val leftWidth = (contentWidth - rightWidth - gap).coerceAtLeast(32f)
    DarkCard(pad) {
        Row(modifier = GlanceModifier.fillMaxSize()) {
            Column(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
                LoadBar((leftWidth * 0.8f).toInt().coerceAtLeast(24), metrics.dim(16f).toInt().coerceAtLeast(6))
                Spacer(GlanceModifier.defaultWeight())
                LoadBar((leftWidth * 0.9f).toInt().coerceAtLeast(32), metrics.dim(40f).toInt().coerceAtLeast(14), radius = 12)
                Spacer(GlanceModifier.defaultWeight())
                F1Text("GETTING RACE DATA", 11f, Pal.Muted, bold = true, italic = false, lineHeight = 17f, maxWidth = leftWidth, maxLines = 2)
            }
            Spacer(GlanceModifier.width(gap.dp))
            Column(
                modifier = GlanceModifier.width(rightWidth.dp).fillMaxHeight(),
                horizontalAlignment = Alignment.End
            ) {
                Spacer(GlanceModifier.defaultWeight())
                LoadBar(rightWidth.toInt().coerceAtLeast(24), metrics.dim(12f).toInt().coerceAtLeast(5))
                Spacer(GlanceModifier.height(metrics.dim(12f).dp))
                LoadBar(rightWidth.toInt().coerceAtLeast(24), metrics.dim(12f).toInt().coerceAtLeast(5))
                Spacer(GlanceModifier.height(metrics.dim(12f).dp))
                LoadBar(rightWidth.toInt().coerceAtLeast(24), metrics.dim(12f).toInt().coerceAtLeast(5))
                Spacer(GlanceModifier.height(metrics.dim(12f).dp))
                LoadBar((rightWidth * 0.66f).toInt().coerceAtLeast(20), metrics.dim(12f).toInt().coerceAtLeast(5))
                Spacer(GlanceModifier.defaultWeight())
            }
        }
    }
}

@Composable
private fun LoadingTall() {
    val metrics = widgetMetrics()
    val pad = 14
    val contentWidth = metrics.innerWidth(pad)
    DarkCard(pad) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            LoadBar((contentWidth * 0.48f).toInt().coerceAtLeast(28), metrics.dim(24f).toInt().coerceAtLeast(8))
            Spacer(GlanceModifier.defaultWeight())
            LoadBar(
                contentWidth.toInt().coerceAtLeast(32),
                metrics.heightFraction(0.46f, pad).toInt().coerceAtLeast(28),
                radius = 16,
                modifier = GlanceModifier.fillMaxWidth()
            )
            Spacer(GlanceModifier.defaultWeight())
            LoadBar((contentWidth * 0.48f).toInt().coerceAtLeast(28), metrics.dim(48f).toInt().coerceAtLeast(16), radius = 12)
            Spacer(GlanceModifier.defaultWeight())
            F1Text("GETTING RACE DATA", 11f, Pal.Muted, bold = true, italic = false, lineHeight = 17f, maxWidth = contentWidth, maxLines = 2)
        }
    }
}

@Composable
private fun RetryPill(text: String, height: Int, fontSize: Int = 13) {
    val metrics = widgetMetrics()
    val pillHeight = metrics.dim(height).toInt().coerceAtLeast(20)
    Box(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(pillHeight.dp)
            .background(ColorProvider(Color(Pal.Accent)))
            .cornerRadius(100.dp),
        contentAlignment = Alignment.Center
    ) {
        F1Text(
            text,
            fontSize.toFloat(),
            Pal.Text,
            bold = true,
            italic = false,
            lineHeight = fontSize * 1.5f,
            maxWidth = metrics.innerWidth(16),
            maxLines = 1
        )
    }
}

@Composable
fun ErrorForShape(shape: WidgetShape, noConnection: Boolean = false) {
    when {
        shape.short -> ErrorPill()
        !shape.narrow && shape.tall -> ErrorTall(noConnection)
        !shape.narrow -> ErrorWide(noConnection)
        else -> ErrorSquare(noConnection)
    }
}

@Composable
private fun ErrorPill() {
    val metrics = widgetMetrics()
    val pad = 10
    DarkCard(pad, modifier = GlanceModifier.clickable(actionRunCallback<RefreshActionCallback>())) {
        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            F1Text("NO DATA", 13f, Pal.Text, lineHeight = 20f, maxWidth = metrics.innerWidth(pad) * 0.6f, maxLines = 1)
            Spacer(GlanceModifier.defaultWeight())
            F1Text("Retry", 13f, Pal.Accent, bold = true, italic = false, lineHeight = 20f, maxLines = 1)
        }
    }
}

@Composable
private fun ErrorSquare(noConnection: Boolean) {
    val metrics = widgetMetrics()
    val pad = 10
    val contentWidth = metrics.innerWidth(pad)
    val icon = metrics.dim(32f).coerceAtLeast(16f)
    DarkCard(pad, modifier = GlanceModifier.clickable(actionRunCallback<RefreshActionCallback>())) {
        if (noConnection) {
            Column(modifier = GlanceModifier.fillMaxSize()) {
                F1Text("NO DATA YET", 11f, Pal.Muted, bold = true, italic = false, lineHeight = 17f, maxWidth = contentWidth, maxLines = 1)
                Spacer(GlanceModifier.defaultWeight())
                F1Text(
                    "Connect once to load races",
                    18f,
                    Pal.Text,
                    maxWidth = contentWidth,
                    maxLines = 2,
                    lineHeight = 24f
                )
                Spacer(GlanceModifier.defaultWeight())
                RetryPill("Retry", 34)
            }
        } else {
            Column(modifier = GlanceModifier.fillMaxSize()) {
                WidgetIcon(WIcon.WARNING, icon.dp, Pal.Amber)
                Spacer(GlanceModifier.defaultWeight())
                F1Text(
                    "Race data unavailable",
                    18f,
                    Pal.Text,
                    maxWidth = contentWidth,
                    maxLines = 2,
                    lineHeight = 24f
                )
                Spacer(GlanceModifier.defaultWeight())
                F1Text("Tap to retry", 13f, Pal.Accent, bold = true, italic = false, lineHeight = 20f, maxWidth = contentWidth, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ErrorWide(noConnection: Boolean) {
    val metrics = widgetMetrics()
    val pad = 12
    val contentWidth = metrics.innerWidth(pad)
    DarkCard(pad, modifier = GlanceModifier.clickable(actionRunCallback<RefreshActionCallback>())) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            F1Text(
                if (noConnection) "Connect once to load races" else "Race data unavailable",
                18f,
                Pal.Text,
                maxWidth = contentWidth,
                maxLines = 2,
                lineHeight = 27f
            )
            Spacer(GlanceModifier.defaultWeight())
            F1Text(
                if (noConnection) {
                    "After the first download, the widget also works offline."
                } else {
                    "The data service sent nothing we could read. We will try again automatically."
                },
                13f,
                Pal.Muted,
                maxWidth = contentWidth,
                maxLines = 3,
                bold = false,
                italic = false,
                lineHeight = 20f
            )
            Spacer(GlanceModifier.defaultWeight())
            RetryPill(if (noConnection) "Retry" else "Retry now", 34)
        }
    }
}

@Composable
private fun ErrorTall(noConnection: Boolean) {
    val metrics = widgetMetrics()
    val pad = 14
    val contentWidth = metrics.innerWidth(pad)
    val mediaHeight = metrics.heightFraction(0.36f, pad).coerceAtLeast(32f)
    val icon = metrics.dim(48f).coerceAtLeast(18f)
    DarkCard(pad, modifier = GlanceModifier.clickable(actionRunCallback<RefreshActionCallback>())) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            F1Text(
                if (noConnection) "Connect once to load races" else "Race data unavailable",
                24f,
                Pal.Text,
                maxWidth = contentWidth,
                maxLines = 2,
                lineHeight = 36f
            )
            Spacer(GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(mediaHeight.dp)
                    .background(
                        ImageProvider(R.drawable.dash_amber),
                        contentScale = ContentScale.FillBounds
                    ),
                contentAlignment = Alignment.Center
            ) {
                WidgetIcon(WIcon.WARNING, icon.dp, Pal.Amber)
            }
            Spacer(GlanceModifier.defaultWeight())
            F1Text(
                if (noConnection) {
                    "After the first download, the widget also works offline."
                } else {
                    "The data service sent nothing we could read. We will try again automatically."
                },
                13f,
                Pal.Muted,
                maxWidth = contentWidth,
                maxLines = 3,
                bold = false,
                italic = false,
                lineHeight = 20f
            )
            Spacer(GlanceModifier.height(metrics.dim(12f).dp))
            RetryPill("Retry now", 44, 16)
        }
    }
}
