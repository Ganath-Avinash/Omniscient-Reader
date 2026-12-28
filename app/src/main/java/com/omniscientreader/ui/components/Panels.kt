package com.omniscientreader.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.omniscientreader.ui.theme.AppText
import com.omniscientreader.ui.theme.Ink
import kotlin.math.roundToInt

/** Dot pattern. Painted once into a small tile, then repeated by the GPU. Skipped if transparent. */
fun Modifier.halftone(color: Color, dot: Dp = 3.dp, gap: Dp = 12.dp): Modifier =
    if (color.alpha == 0f) this else graphicsLayer().drawWithCache {
        val g = gap.toPx(); val r = dot.toPx() / 2
        val w = g.roundToInt().coerceAtLeast(2); val h = (g * 2).roundToInt().coerceAtLeast(4)
        val tile = ImageBitmap(w, h)
        CanvasDrawScope().draw(this, layoutDirection, androidx.compose.ui.graphics.Canvas(tile), Size(w.toFloat(), h.toFloat())) {
            listOf(Offset(0f, 0f), Offset(w.toFloat(), 0f), Offset(0f, h.toFloat()), Offset(w.toFloat(), h.toFloat()),
                Offset(w / 2f, h / 2f)).forEach { drawCircle(color, r, it) }
        }
        val brush = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
        onDrawBehind { drawRect(brush) }
    }

@Composable
fun HalftoneBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxSize().background(Ink.Paper).halftone(Ink.Halftone)) {
        CompositionLocalProvider(LocalContentColor provides Ink.Black) { content() }
    }
}

/**
 * Panel with an outline and a hard offset shadow (no blur), the manga card.
 * Content is clipped to the rounded shape, just inside the outline, so artwork can never spill out of the corners.
 */
@Composable
fun PanelCard(
    modifier: Modifier = Modifier,
    shadow: Color = Ink.Shadow,
    shadowOffset: Dp = 6.dp,
    fill: Color = Ink.Panel,
    border: Dp = 2.dp,
    content: @Composable () -> Unit,
) {
    val radius = 20.dp
    val shape = RoundedCornerShape(radius)
    val stroke = border + Ink.StrokeBoost            // high contrast draws thicker outlines
    val inner = RoundedCornerShape((radius - stroke).coerceAtLeast(0.dp))
    val outline = Ink.Black
    Box(
        modifier
            .drawBehind {
                val o = shadowOffset.toPx()
                drawRoundRect(shadow, Offset(o, o), size, CornerRadius(radius.toPx()))
            }
            .background(fill, shape)
            .border(BorderStroke(stroke, outline), shape)
    ) {
        // propagateMinConstraints: a card stretched to a width/height makes its content at least that big (lets bubbles centre text)
        Box(Modifier.padding(stroke).clip(inner), propagateMinConstraints = true) {
            CompositionLocalProvider(LocalContentColor provides outline) { content() }
        }
    }
}

@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier, icon: IconKind? = null) {
    PanelCard(modifier, shadowOffset = 0.dp, border = 1.5.dp) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text(text, style = AppText.bubble, textAlign = TextAlign.Center)
            if (icon != null) { Spacer(Modifier.width(8.dp)); AppIcon(icon, size = 24.dp) }
        }
    }
}

/** Little "speed lines" flourish next to titles. */
@Composable
fun Sparkle(modifier: Modifier = Modifier) {
    val c = Ink.Black
    Canvas(modifier) {
        val w = 3.dp.toPx()
        drawLine(c, Offset(0f, size.height * .6f), Offset(size.width * .35f, size.height * .1f), w, StrokeCap.Round)
        drawLine(c, Offset(size.width * .5f, size.height * .7f), Offset(size.width * .95f, size.height * .3f), w, StrokeCap.Round)
        drawLine(c, Offset(size.width * .55f, size.height), Offset(size.width, size.height * .85f), w, StrokeCap.Round)
    }
}
