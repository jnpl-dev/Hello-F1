package com.example.f1widget.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.Typeface
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.unit.ColorProvider
import androidx.glance.appwidget.cornerRadius
import com.example.f1widget.R
import kotlin.math.ceil
import kotlin.math.max

object Pal {
    val Bg = 0xFF15151E.toInt()
    val Surface = 0xFF23232F.toInt()
    val Text = 0xFFFFFFFF.toInt()
    val Secondary = 0xFFE4E4EA.toInt()
    val Muted = 0xFFA0A0AD.toInt()
    val Accent = 0xFFFF3B30.toInt()
    val RedDeep = 0xFF4A1512.toInt()
    val Blue = 0xFF3B82F6.toInt()
    val LightBlue = 0xFF60A5FA.toInt()
    val Amber = 0xFFF59E0B.toInt()
    val DarkAmber = 0xFFB45309.toInt()
    val Gold = 0xFFFBBF24.toInt()
    val Green = 0xFF10B981.toInt()
    val DeepBlue = 0xFF1E3A6E.toInt()
    val DeepAmber = 0xFF6B4308.toInt()
}

data class WidgetShape(val narrow: Boolean, val short: Boolean, val tall: Boolean)

data class WidgetMetrics(val width: Float, val height: Float) {
    val valid: Boolean = width > 0f && height > 0f
    // Below about three launcher columns; higher hides pictures after a slight resize.
    val narrow: Boolean = width < 220f
    val short: Boolean = height < 90f
    val tall: Boolean = height >= 160f

    val scale: Float = if (!valid) 1f else {
        val baseWidth = if (narrow) 176f else 360f
        val baseHeight = when {
            short -> 72f
            tall -> 376f
            else -> 176f
        }
        minOf(width / baseWidth, height / baseHeight).coerceIn(0.58f, 1f)
    }

    fun shape(): WidgetShape = WidgetShape(narrow, short, tall)

    fun text(base: Float, min: Float = 7f): Float = (base * scale).coerceAtLeast(min)

    fun dim(base: Float): Float = base * scale

    fun dim(base: Int): Int = (base * scale).toInt().coerceAtLeast(1)

    fun innerWidth(padding: Int = 12): Float =
        if (!valid) Float.MAX_VALUE else (width - padding * 2).coerceAtLeast(32f)

    fun innerHeight(padding: Int = 12): Float =
        if (!valid) Float.MAX_VALUE else (height - padding * 2).coerceAtLeast(20f)

    fun widthFraction(fraction: Float, padding: Int = 12): Float = innerWidth(padding) * fraction

    fun heightFraction(fraction: Float, padding: Int = 12): Float = innerHeight(padding) * fraction
}

@Composable
fun widgetMetrics(): WidgetMetrics {
    val size = LocalSize.current
    return WidgetMetrics(size.width.value, size.height.value)
}

fun shapeFor(size: DpSize): WidgetShape =
    WidgetMetrics(size.width.value, size.height.value).shape()

private const val BitmapDpi = 320
private const val BitmapScale = 2f

private val typefaceCache = mutableMapOf<Int, Typeface>()
private val textBitmapCache = LinkedHashMap<String, Bitmap>(32, 0.75f, true)
private val iconBitmapCache = mutableMapOf<String, Bitmap>()
private val gradientBitmapCache = mutableMapOf<String, Bitmap>()

enum class GradientDir { TO_R, TO_B, TO_T, TO_BR }

private fun typeface(context: Context, bold: Boolean, italic: Boolean, wide: Boolean): Pair<Typeface, Float> {
    val key = (if (wide) 8 else 0) + (if (bold) 4 else 0) + (if (italic) 2 else 0)
    val face = typefaceCache.getOrPut(key) {
        when {
            wide -> context.resources.getFont(R.font.f1_display_wide)
            bold -> context.resources.getFont(R.font.f1_display_bold)
            italic -> context.resources.getFont(R.font.f1_display_italic)
            else -> context.resources.getFont(R.font.f1_display_regular)
        }
    }
    val skew = if (italic && (bold || wide)) -0.18f else 0f
    return face to skew
}

@Composable
fun F1Text(
    text: String,
    size: Float,
    color: Int,
    modifier: GlanceModifier = GlanceModifier,
    bold: Boolean = true,
    italic: Boolean = true,
    lineHeight: Float = size * 1.5f,
    maxWidth: Float? = null,
    maxLines: Int = 1,
    wide: Boolean = false
) {
    val context = LocalContext.current
    val metrics = widgetMetrics()
    val scaledSize = metrics.text(size, min = 6f)
    val scaledLineHeight = lineHeight * (scaledSize / size)
    val availableWidth = if (metrics.valid) metrics.innerWidth(16) else null
    val effectiveMaxWidth = when {
        availableWidth == null -> maxWidth
        maxWidth == null -> availableWidth
        else -> minOf(maxWidth, availableWidth)
    }
    val bitmap = cachedTextBitmap(
        context = context,
        text = text,
        size = scaledSize,
        color = color,
        bold = bold,
        italic = italic,
        lineHeight = scaledLineHeight,
        maxWidth = effectiveMaxWidth,
        maxLines = maxLines,
        wide = wide
    )
    Image(
        provider = ImageProvider(bitmap),
        contentDescription = text,
        modifier = modifier
            .width((bitmap.width / BitmapScale).dp)
            .height((bitmap.height / BitmapScale).dp),
        contentScale = ContentScale.Fit
    )
}

private fun cachedTextBitmap(
    context: Context,
    text: String,
    size: Float,
    color: Int,
    bold: Boolean,
    italic: Boolean,
    lineHeight: Float,
    maxWidth: Float?,
    maxLines: Int,
    wide: Boolean
): Bitmap {
    val key = "$text|$size|$color|$bold|$italic|$lineHeight|$maxWidth|$maxLines|$wide"
    synchronized(textBitmapCache) {
        textBitmapCache[key]?.let { return it }
    }
    val bitmap = exportTextBitmap(context, text, size, color, bold, italic, lineHeight, maxWidth, maxLines, wide)
    synchronized(textBitmapCache) {
        if (textBitmapCache.size >= 64) {
            val eldest = textBitmapCache.keys.firstOrNull()
            if (eldest != null) textBitmapCache.remove(eldest)
        }
        textBitmapCache[key] = bitmap
    }
    return bitmap
}

private const val MinFitSize = 6.5f

private data class FitLayout(val lines: List<String>, val complete: Boolean)

private fun exportTextBitmap(
    context: Context,
    text: String,
    size: Float,
    color: Int,
    bold: Boolean,
    italic: Boolean,
    lineHeight: Float,
    maxWidth: Float?,
    maxLines: Int,
    wide: Boolean
): Bitmap {
    val (face, skew) = typeface(context, bold, italic, wide)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = face
        this.color = color
        textSkewX = skew
    }
    val maxWidthPx = maxWidth?.times(BitmapScale)
    val limit = maxLines.coerceAtLeast(1)
    var effectiveSize = size
    var lines: List<String> = emptyList()
    var candidate = size
    val floor = minOf(MinFitSize, size)
    var fitted = false
    while (candidate >= floor) {
        paint.textSize = candidate * BitmapScale
        val layout = layoutFully(text, paint, maxWidthPx, limit)
        if (layout.complete) {
            effectiveSize = candidate
            lines = layout.lines
            fitted = true
            break
        }
        candidate -= 0.5f
    }
    if (!fitted) {
        effectiveSize = floor
        paint.textSize = effectiveSize * BitmapScale
        lines = layoutLines(text, paint, maxWidthPx, limit)
    }
    val ratio = if (size > 0f) effectiveSize / size else 1f
    val effectiveLineHeight = lineHeight * ratio
    val metrics = paint.fontMetrics
    val textHeight = metrics.descent - metrics.ascent
    val lineHeightPx = max(effectiveLineHeight * BitmapScale, textHeight)
    val widths = lines.map { paint.measureText(it) }
    val extra = if (skew != 0f) 8f else 4f
    val width = ceil((widths.maxOrNull() ?: 1f) + extra).toInt().coerceAtLeast(1)
    val height = ceil(lineHeightPx * lines.size + 2f).toInt().coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    bitmap.density = BitmapDpi
    val canvas = Canvas(bitmap)
    val offset = (lineHeightPx - textHeight) / 2f
    lines.forEachIndexed { index, line ->
        val baseline = index * lineHeightPx + offset - metrics.ascent + 1f
        canvas.drawText(line, 2f, baseline, paint)
    }
    return bitmap
}

private fun layoutFully(
    text: String,
    paint: Paint,
    maxWidthPx: Float?,
    maxLines: Int
): FitLayout {
    val single = text.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
    if (single.isEmpty()) return FitLayout(listOf(""), true)
    if (maxWidthPx == null || paint.measureText(single) <= maxWidthPx) return FitLayout(listOf(single), true)
    val words = single.split(' ').filter { it.isNotEmpty() }
    val lines = mutableListOf<String>()
    var index = 0
    var line = ""
    while (index < words.size) {
        val candidate = if (line.isEmpty()) words[index] else "$line ${words[index]}"
        if (paint.measureText(candidate) <= maxWidthPx) {
            line = candidate
            index++
        } else if (line.isNotEmpty()) {
            lines += line
            line = ""
            if (lines.size > maxLines) return FitLayout(lines.take(maxLines), false)
        } else {
            return FitLayout(lines + words[index], false)
        }
    }
    if (line.isNotEmpty()) lines += line
    return FitLayout(lines, lines.size <= maxLines)
}

private fun layoutLines(
    text: String,
    paint: Paint,
    maxWidthPx: Float?,
    maxLines: Int
): List<String> {
    val single = text.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
    if (single.isEmpty()) return listOf("")
    val limit = maxLines.coerceAtLeast(1)
    if (maxWidthPx == null || paint.measureText(single) <= maxWidthPx) return listOf(single)
    val words = single.split(' ').filter { it.isNotEmpty() }
    val lines = mutableListOf<String>()
    var index = 0
    while (index < words.size && lines.size < limit) {
        var line = ""
        while (index < words.size) {
            val candidate = if (line.isEmpty()) words[index] else "$line ${words[index]}"
            if (paint.measureText(candidate) <= maxWidthPx) {
                line = candidate
                index++
            } else {
                break
            }
        }
        if (line.isEmpty()) {
            line = trimToWidth(words[index], paint, maxWidthPx, "")
            index++
        }
        lines += line
    }
    if (index < words.size && lines.isNotEmpty()) {
        val last = lines.lastIndex
        lines[last] = trimToWidth(lines[last] + "…", paint, maxWidthPx, "…")
    }
    return lines
}

private fun trimToWidth(text: String, paint: Paint, maxWidthPx: Float, suffix: String): String {
    if (suffix.isNotEmpty() && paint.measureText(text) <= maxWidthPx) return text
    val end = if (suffix.isEmpty()) "" else "…"
    var cut = text.length
    while (cut >= 0) {
        val candidate = text.substring(0, cut).trimEnd() + end
        if (paint.measureText(candidate) <= maxWidthPx) return candidate
        cut--
    }
    return end
}

fun gradientProvider(colors: List<Int>, dir: GradientDir): ImageProvider {
    val key = "${colors.joinToString("-")}|${dir.name}"
    val bitmap = synchronized(gradientBitmapCache) {
        gradientBitmapCache.getOrPut(key) {
            val size = 96
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            bitmap.density = BitmapDpi
            val canvas = Canvas(bitmap)
            val (x0, y0, x1, y1) = when (dir) {
                GradientDir.TO_R -> floatArrayOf(0f, 0f, size.toFloat(), 0f)
                GradientDir.TO_B -> floatArrayOf(0f, 0f, 0f, size.toFloat())
                GradientDir.TO_T -> floatArrayOf(0f, size.toFloat(), 0f, 0f)
                GradientDir.TO_BR -> floatArrayOf(0f, 0f, size.toFloat(), size.toFloat())
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    x0, y0, x1, y1,
                    colors.toIntArray(),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
            bitmap
        }
    }
    return ImageProvider(bitmap)
}

@Composable
fun GradientCard(
    colors: List<Int>,
    dir: GradientDir,
    padding: Int = 12,
    paddingHorizontal: Int = padding,
    paddingVertical: Int = padding,
    radius: Int = 24,
    modifier: GlanceModifier = GlanceModifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(gradientProvider(colors, dir), contentScale = ContentScale.FillBounds)
            .cornerRadius(radius.dp)
            .then(modifier)
            .padding(horizontal = paddingHorizontal.dp, vertical = paddingVertical.dp)
    ) {
        content()
    }
}

@Composable
fun HeroCard(
    colors: List<Int>,
    dir: GradientDir,
    radius: Int = 24,
    modifier: GlanceModifier = GlanceModifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = GlanceModifier.fillMaxSize()
            .background(gradientProvider(colors, dir), contentScale = ContentScale.FillBounds)
            .cornerRadius(radius.dp)
            .then(modifier),
        contentAlignment = Alignment.TopStart
    ) {
        content()
    }
}

enum class WIcon { SUN, CLOUD, RAIN, CLOUD_OFF, WARNING }

@Composable
fun WidgetIcon(icon: WIcon, size: Dp, color: Int, modifier: GlanceModifier = GlanceModifier) {
    val bitmap = iconBitmap(icon, size, color)
    Image(
        provider = ImageProvider(bitmap),
        contentDescription = null,
        modifier = modifier.width(size).height(size),
        contentScale = ContentScale.Fit
    )
}

private fun iconBitmap(icon: WIcon, size: Dp, color: Int): Bitmap {
    val key = "${icon.name}|${size.value}|$color"
    synchronized(iconBitmapCache) {
        iconBitmapCache[key]?.let { return it }
    }
    val px = (size.value * BitmapScale).toInt().coerceAtLeast(8)
    val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    bitmap.density = BitmapDpi
    val canvas = Canvas(bitmap)
    val scale = px / 24f
    canvas.scale(scale, scale)
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = 2f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }
    when (icon) {
        WIcon.SUN -> {
            canvas.drawCircle(12f, 12f, 4f, stroke)
            val rays = arrayOf(
                floatArrayOf(12f, 2f, 12f, 4f),
                floatArrayOf(12f, 20f, 12f, 22f),
                floatArrayOf(2f, 12f, 4f, 12f),
                floatArrayOf(20f, 12f, 22f, 12f),
                floatArrayOf(5f, 5f, 6.5f, 6.5f),
                floatArrayOf(17.5f, 17.5f, 19f, 19f),
                floatArrayOf(5f, 19f, 6.5f, 17.5f),
                floatArrayOf(17.5f, 6.5f, 19f, 5f)
            )
            rays.forEach { canvas.drawLine(it[0], it[1], it[2], it[3], stroke) }
        }
        WIcon.CLOUD -> canvas.drawPath(cloudPath(3f), stroke)
        WIcon.RAIN -> {
            canvas.drawPath(cloudPath(0f), stroke)
            canvas.drawLine(8f, 18f, 7f, 21f, stroke)
            canvas.drawLine(13f, 18f, 12f, 21f, stroke)
            canvas.drawLine(18f, 18f, 17f, 21f, stroke)
        }
        WIcon.CLOUD_OFF -> {
            canvas.drawPath(cloudPath(3f), stroke)
            canvas.drawLine(3f, 3f, 21f, 21f, stroke)
        }
        WIcon.WARNING -> {
            val triangle = Path().apply {
                moveTo(12f, 3f)
                lineTo(2f, 21f)
                lineTo(22f, 21f)
                close()
            }
            canvas.drawPath(triangle, stroke)
            canvas.drawLine(12f, 10f, 12f, 15f, stroke)
            canvas.drawCircle(12f, 18f, 1f, fill)
        }
    }
    synchronized(iconBitmapCache) {
        if (iconBitmapCache.size >= 48) iconBitmapCache.clear()
        iconBitmapCache[key] = bitmap
    }
    return bitmap
}

private fun cloudPath(dy: Float): Path = Path().apply {
    moveTo(7f, 15f + dy)
    cubicTo(4.8f, 15f + dy, 3f, 13.2f + dy, 3f, 11f + dy)
    cubicTo(3f, 8.8f + dy, 4.8f, 7f + dy, 7f, 7f + dy)
    cubicTo(7.6f, 4.5f + dy, 9.9f, 3f + dy, 12.5f, 3f + dy)
    cubicTo(15.6f, 3f + dy, 18.1f, 5.4f + dy, 18.3f, 8.4f + dy)
    cubicTo(19.9f, 8.7f + dy, 21f, 10.1f + dy, 21f, 12f + dy)
    cubicTo(21f, 13.7f + dy, 19.7f, 15f + dy, 18f, 15f + dy)
    close()
}

@Composable
fun DarkCard(
    padding: Int = 12,
    paddingHorizontal: Int = padding,
    paddingVertical: Int = padding,
    radius: Int = 24,
    modifier: GlanceModifier = GlanceModifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(ColorProvider(Color(Pal.Bg)))
            .cornerRadius(radius.dp)
            .then(modifier)
            .padding(horizontal = paddingHorizontal.dp, vertical = paddingVertical.dp)
    ) {
        content()
    }
}

@Composable
fun ImageCard(
    @DrawableRes background: Int,
    padding: Int = 12,
    paddingHorizontal: Int = padding,
    paddingVertical: Int = padding,
    modifier: GlanceModifier = GlanceModifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(ImageProvider(background), contentScale = ContentScale.FillBounds)
            .then(modifier)
            .padding(horizontal = paddingHorizontal.dp, vertical = paddingVertical.dp)
    ) {
        content()
    }
}

@Composable
fun SolidBox(
    color: Int,
    modifier: GlanceModifier = GlanceModifier,
    corner: Int = 12,
    content: @Composable () -> Unit = {}
) {
    Box(
        modifier = modifier
            .background(ColorProvider(Color(color)))
            .cornerRadius(corner.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun Placeholder(
    @DrawableRes background: Int,
    label: String,
    modifier: GlanceModifier = GlanceModifier,
    labelColor: Int = Pal.Text,
    labelSize: Float = 11f,
    labelBold: Boolean = true,
    labelItalic: Boolean = false,
    maxWidth: Float? = null
) {
    Box(
        modifier = modifier.background(ImageProvider(background), contentScale = ContentScale.FillBounds),
        contentAlignment = Alignment.Center
    ) {
        F1Text(
            text = label,
            size = labelSize,
            color = labelColor,
            bold = labelBold,
            italic = labelItalic,
            maxWidth = maxWidth,
            maxLines = 2
        )
    }
}

enum class MediaShape { PORTRAIT, CIRCLE, LOGO, CAR, TRACK, GRID }
enum class MediaTone { WHITE, AMBER, BLUE, RED }

@Composable
fun MediaSlot(
    label: String,
    modifier: GlanceModifier = GlanceModifier,
    shape: MediaShape = MediaShape.PORTRAIT,
    tone: MediaTone = MediaTone.WHITE,
    labelSize: Float = 9f,
    maxWidth: Float? = null,
    image: ImageProvider? = null
) {
    val background: Int = when (shape) {
        MediaShape.CIRCLE -> when (tone) {
            MediaTone.AMBER -> R.drawable.dash_amber_oval
            MediaTone.BLUE -> R.drawable.dash_blue_oval
            else -> R.drawable.dash_white_oval
        }
        MediaShape.TRACK -> R.drawable.dash_red
        MediaShape.PORTRAIT, MediaShape.LOGO, MediaShape.CAR, MediaShape.GRID -> when (tone) {
            MediaTone.AMBER -> R.drawable.dash_amber
            MediaTone.BLUE -> R.drawable.dash_blue
            MediaTone.RED -> R.drawable.dash_red
            else -> R.drawable.dash_white
        }
    }
    Box(
        modifier = modifier.background(image ?: ImageProvider(background), contentScale = ContentScale.FillBounds),
        contentAlignment = Alignment.Center
    ) {
        if (label.isNotEmpty()) {
            F1Text(
                text = label,
                size = labelSize,
                color = Pal.Text,
                bold = true,
                italic = false,
                maxWidth = maxWidth,
                maxLines = 2
            )
        }
    }
}

@Composable
fun RowScopeThinSpacer() {
    Spacer(GlanceModifier.width(4.dp))
}

@Composable
fun VerticalSpacer(height: Int) {
    Spacer(GlanceModifier.height(height.dp))
}

@Composable
fun HorizontalSpacer(width: Int) {
    Spacer(GlanceModifier.width(width.dp))
}
