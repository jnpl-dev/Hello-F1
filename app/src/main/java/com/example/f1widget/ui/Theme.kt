package com.example.f1widget.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.f1widget.R

val Background = Color(0xFF0B0B12)
val Surface = Color(0xFF15151E)
val Muted = Color(0xFFA0A0AD)
val Accent = Color(0xFFFF3B30)

private val Body = FontFamily(
    Font(R.font.f1_display_regular, FontWeight.Normal),
    Font(R.font.f1_display_bold, FontWeight.Bold)
)
val Wide = FontFamily(Font(R.font.f1_display_wide, FontWeight.Bold))

/** Body text, or an italic bold heading when [heading] is set. */
@Composable
fun Label(
    text: String,
    size: Int = 14,
    color: Color = Color.White,
    heading: Boolean = false,
    modifier: Modifier = Modifier,
    family: FontFamily = Body,
    align: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = align,
        style = TextStyle(
            fontFamily = family,
            fontWeight = if (heading) FontWeight.Bold else FontWeight.Normal,
            fontSize = size.sp,
            lineHeight = (size * 1.5f).sp,
            // The official face has tall ascenders; keep the full line box.
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            // Same slant as the widgets: the bold face has no italic cut.
            textGeometricTransform = if (heading) TextGeometricTransform(skewX = -0.18f) else null
        )
    )
}

/** Rounded surface card; [tint] makes it a team or accent gradient fading to the surface. */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    tint: Color? = null,
    selected: Color? = null,
    corner: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(corner)
    var box = modifier.fillMaxWidth().clip(shape)
    box = if (tint != null) box.background(Brush.linearGradient(listOf(tint, Surface))) else box.background(Surface)
    if (selected != null) box = box.border(2.dp, selected, shape)
    if (onClick != null) {
        val source = remember { MutableInteractionSource() }
        val pressed by source.collectIsPressedAsState()
        val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "press")
        box = Modifier.graphicsLayer { scaleX = scale; scaleY = scale }.then(box)
            .clickable(source, LocalIndication.current, onClick = onClick)
    }
    Column(box.padding(horizontal = padding, vertical = padding * 0.75f), content = content)
}

@Composable
fun Pill(text: String, color: Color = Accent, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, label = "press")
    Box(
        modifier.graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(50)).background(color)
            .clickable(source, LocalIndication.current, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Label(text, 13, heading = true)
    }
}
