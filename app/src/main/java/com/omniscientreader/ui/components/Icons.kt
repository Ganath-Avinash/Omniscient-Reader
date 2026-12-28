package com.omniscientreader.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.omniscientreader.ui.theme.Ink
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class IconKind { Home, Book, Flame, Gear, Snowflake, Speaker, Check, ChevronRight, ChevronLeft, Sparkle, Bag, Coin, Lock, Star, Search, Close }

/**
 * Hand-drawn style icons, all on a 24x24 grid with round, outlined strokes to match the manga panels.
 * [tint] is the outline colour; [fill] colours the inside of icons that have one (flame, sparkle).
 * Icons are decorative: put the meaning in the text or contentDescription of the thing that holds them.
 */
@Composable
fun AppIcon(kind: IconKind, modifier: Modifier = Modifier, size: Dp = 24.dp, tint: Color = Ink.Black, fill: Color = Ink.Accent) {
    Canvas(modifier.size(size).clearAndSetSemantics { }) {
        val s = this.size.minDimension / 24f
        scale(s, pivot = Offset.Zero) { drawIcon(kind, tint, fill) }
    }
}

private val Round = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)

private fun DrawScope.line(color: Color, x1: Float, y1: Float, x2: Float, y2: Float, w: Float = 2f) =
    drawLine(color, Offset(x1, y1), Offset(x2, y2), w, StrokeCap.Round)

private fun DrawScope.drawIcon(kind: IconKind, tint: Color, fill: Color) {
    when (kind) {
        IconKind.Home -> {
            drawPath(Path().apply { moveTo(3f, 11.5f); lineTo(12f, 3.5f); lineTo(21f, 11.5f) }, tint, style = Round)
            drawPath(Path().apply {
                moveTo(5.5f, 10f); lineTo(5.5f, 20.5f); lineTo(10f, 20.5f); lineTo(10f, 15f)
                lineTo(14f, 15f); lineTo(14f, 20.5f); lineTo(18.5f, 20.5f); lineTo(18.5f, 10f)
            }, tint, style = Round)
        }
        IconKind.Book -> {
            val p = Path().apply {
                moveTo(12f, 7f); cubicTo(10f, 5f, 6f, 4.5f, 3f, 5.5f); lineTo(3f, 19f)
                cubicTo(6f, 18f, 10f, 18.5f, 12f, 20.5f); cubicTo(14f, 18.5f, 18f, 18f, 21f, 19f)
                lineTo(21f, 5.5f); cubicTo(18f, 4.5f, 14f, 5f, 12f, 7f); close()
            }
            drawPath(p, tint, style = Round)
            line(tint, 12f, 7f, 12f, 20.5f)
        }
        IconKind.Flame -> {
            val outer = Path().apply {
                moveTo(12f, 2.5f); cubicTo(12f, 2.5f, 18.5f, 8f, 18.5f, 14.5f); cubicTo(18.5f, 18.5f, 15.5f, 21.5f, 12f, 21.5f)
                cubicTo(8.5f, 21.5f, 5.5f, 18.5f, 5.5f, 14.5f); cubicTo(5.5f, 12f, 7f, 10.5f, 8.5f, 9f)
                cubicTo(8.7f, 11f, 9.8f, 12f, 11f, 12f); cubicTo(10f, 9f, 10.5f, 5.5f, 12f, 2.5f); close()
            }
            drawPath(outer, fill)
            drawPath(Path().apply {
                moveTo(12f, 21f); cubicTo(10f, 21f, 8.8f, 19.6f, 8.8f, 18f); cubicTo(8.8f, 16.5f, 10.2f, 15.5f, 12f, 13.5f)
                cubicTo(13.8f, 15.5f, 15.2f, 16.5f, 15.2f, 18f); cubicTo(15.2f, 19.6f, 14f, 21f, 12f, 21f); close()
            }, Color(0xFFFFE08A))
            drawPath(outer, tint, style = Round)
        }
        IconKind.Gear -> {
            for (i in 0 until 8) {
                val a = i * PI.toFloat() / 4f
                line(tint, 12f + 8f * cos(a), 12f + 8f * sin(a), 12f + 10.2f * cos(a), 12f + 10.2f * sin(a), 3.4f)
            }
            drawCircle(tint, 7.8f, Offset(12f, 12f), style = Round)
            drawCircle(tint, 3f, Offset(12f, 12f), style = Round)
        }
        IconKind.Snowflake -> {
            for (k in 0 until 6) {
                val a = k * PI.toFloat() / 3f
                val ex = 12f + 10f * cos(a); val ey = 12f + 10f * sin(a)
                line(tint, 12f, 12f, ex, ey, 1.8f)
                val bx = 12f + 6.5f * cos(a); val by = 12f + 6.5f * sin(a)
                for (d in listOf(-0.9f, 0.9f)) {
                    val b = a + PI.toFloat() + d * 0.6f   // branch angled back toward the centre
                    line(tint, bx, by, bx + 3f * cos(b), by + 3f * sin(b), 1.8f)
                }
            }
        }
        IconKind.Speaker -> {
            val body = Path().apply {
                moveTo(3.5f, 9.5f); lineTo(7.5f, 9.5f); lineTo(12f, 5.5f); lineTo(12f, 18.5f); lineTo(7.5f, 14.5f); lineTo(3.5f, 14.5f); close()
            }
            drawPath(body, fill.copy(alpha = 0.35f))
            drawPath(body, tint, style = Round)
            drawArc(tint, -42f, 84f, false, Offset(7f, 7f), Size(10f, 10f), style = Round)
            drawArc(tint, -42f, 84f, false, Offset(3.5f, 3.5f), Size(17f, 17f), style = Round)
        }
        IconKind.Check -> drawPath(Path().apply { moveTo(4f, 12.5f); lineTo(9.5f, 18f); lineTo(20f, 6.5f) }, tint, style = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        IconKind.ChevronRight -> drawPath(Path().apply { moveTo(9f, 5f); lineTo(16f, 12f); lineTo(9f, 19f) }, tint, style = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        IconKind.ChevronLeft -> drawPath(Path().apply { moveTo(15f, 5f); lineTo(8f, 12f); lineTo(15f, 19f) }, tint, style = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        IconKind.Bag -> {
            val body = Path().apply { moveTo(5f, 8f); lineTo(19f, 8f); lineTo(20.2f, 20.5f); lineTo(3.8f, 20.5f); close() }
            drawPath(body, fill.copy(alpha = 0.35f))
            drawPath(body, tint, style = Round)
            drawPath(Path().apply { moveTo(8.5f, 8f); cubicTo(8.5f, 2.5f, 15.5f, 2.5f, 15.5f, 8f) }, tint, style = Round)
        }
        IconKind.Coin -> {
            drawCircle(Color(0xFFFFD66B), 9.5f, Offset(12f, 12f))
            drawCircle(tint, 9.5f, Offset(12f, 12f), style = Round)
            drawCircle(tint, 5.8f, Offset(12f, 12f), style = Stroke(1.5f))
            line(tint, 12f, 9.2f, 12f, 14.8f, 1.8f)
        }
        IconKind.Lock -> {
            drawPath(Path().apply { moveTo(8.5f, 10.5f); lineTo(8.5f, 7.5f); cubicTo(8.5f, 3f, 15.5f, 3f, 15.5f, 7.5f); lineTo(15.5f, 10.5f) }, tint, style = Round)
            drawRoundRect(fill.copy(alpha = 0.35f), Offset(5.5f, 10.5f), Size(13f, 10.5f), androidx.compose.ui.geometry.CornerRadius(2.5f))
            drawRoundRect(tint, Offset(5.5f, 10.5f), Size(13f, 10.5f), androidx.compose.ui.geometry.CornerRadius(2.5f), style = Round)
            drawCircle(tint, 1.4f, Offset(12f, 15f))
        }
        IconKind.Star -> {
            val star = Path().apply {
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) 10f else 4.4f
                    val a = (-90f + i * 36f) * PI.toFloat() / 180f
                    val x = 12f + r * cos(a); val y = 12.5f + r * sin(a)
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(star, fill)
            drawPath(star, tint, style = Round)
        }
        IconKind.Search -> {
            drawCircle(fill.copy(alpha = 0.35f), 6.5f, Offset(10.5f, 10.5f))
            drawCircle(tint, 6.5f, Offset(10.5f, 10.5f), style = Round)
            line(tint, 15.5f, 15.5f, 21f, 21f, 2.6f)
        }
        IconKind.Close -> {
            line(tint, 6f, 6f, 18f, 18f, 2.6f)
            line(tint, 18f, 6f, 6f, 18f, 2.6f)
        }
        IconKind.Sparkle -> {
            val star = Path().apply {
                moveTo(12f, 2.5f); quadraticTo(12f, 12f, 21.5f, 12f); quadraticTo(12f, 12f, 12f, 21.5f)
                quadraticTo(12f, 12f, 2.5f, 12f); quadraticTo(12f, 12f, 12f, 2.5f); close()
            }
            drawPath(star, fill)
            drawPath(star, tint, style = Round)
        }
    }
}
