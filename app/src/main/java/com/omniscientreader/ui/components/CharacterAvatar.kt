package com.omniscientreader.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import com.omniscientreader.data.Character
import com.omniscientreader.data.HairStyle
import com.omniscientreader.ui.theme.Ink
import com.omniscientreader.ui.theme.LocalMotionPolicy

/**
 * Placeholder portrait drawn in code. Animated characters bob gently and blink;
 * [reducedMotion] freezes them (MotionPolicy will drive this later).
 */
@Composable
private fun PlaceholderAvatar(c: Character, modifier: Modifier, reducedMotion: Boolean) {
    val t = rememberInfiniteTransition(label = "idle")
    val bob by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = EaseInOut), RepeatMode.Reverse), label = "bob")
    val blink by t.animateFloat(0f, 1f, infiniteRepeatable(keyframes {
        durationMillis = 3200; 0f at 0; 0f at 2900; 1f at 3000; 0f at 3100
    }), label = "blink")
    val live = c.animated && !reducedMotion
    Canvas(modifier.graphicsLayer()) {
        drawRect(c.bg)
        val w = size.width; val h = size.height
        val dy = if (live) bob * h * 0.015f else 0f
        translate(top = dy) {
            val stroke = Stroke(w * 0.012f)
            // shoulders
            val torso = if (c.id == "neon") Color(0xFF2A2F4A) else Color(0xFFB9A58E)
            drawRoundRect(torso, Offset(w * .12f, h * .72f), Size(w * .76f, h * .5f), CornerRadius(w * .3f))
            drawRoundRect(Ink.Outline, Offset(w * .12f, h * .72f), Size(w * .76f, h * .5f), CornerRadius(w * .3f), style = stroke)
            // hair back
            if (c.hairStyle == HairStyle.Bushy || c.hairStyle == HairStyle.Bob || c.hairStyle == HairStyle.Neon)
                drawRoundRect(c.hair, Offset(w * .2f, h * .22f), Size(w * .6f, h * .55f), CornerRadius(w * .28f))
            if (c.hairStyle == HairStyle.Ponytail)
                drawCircle(c.hair, w * .09f, Offset(w * .78f, h * .34f))
            // head
            val head = Offset(w * .5f, h * .46f)
            drawOval(c.skin, Offset(w * .3f, h * .26f), Size(w * .4f, h * .46f))
            drawOval(Ink.Outline, Offset(w * .3f, h * .26f), Size(w * .4f, h * .46f), style = stroke)
            // hair front
            val hp = Path()
            when (c.hairStyle) {
                HairStyle.MessySpiky -> {
                    hp.moveTo(w * .28f, h * .42f); hp.lineTo(w * .30f, h * .24f); hp.lineTo(w * .38f, h * .30f)
                    hp.lineTo(w * .44f, h * .17f); hp.lineTo(w * .52f, h * .28f); hp.lineTo(w * .62f, h * .18f)
                    hp.lineTo(w * .66f, h * .30f); hp.lineTo(w * .72f, h * .24f); hp.lineTo(w * .72f, h * .42f)
                    hp.lineTo(w * .6f, h * .34f); hp.lineTo(w * .4f, h * .34f); hp.close()
                }
                HairStyle.Cap -> {
                    hp.moveTo(w * .28f, h * .36f); hp.quadraticTo(w * .5f, h * .08f, w * .72f, h * .36f); hp.lineTo(w * .82f, h * .38f)
                    hp.lineTo(w * .28f, h * .38f); hp.close()
                }
                else -> {
                    hp.moveTo(w * .28f, h * .44f); hp.quadraticTo(w * .3f, h * .16f, w * .5f, h * .2f)
                    hp.quadraticTo(w * .72f, h * .16f, w * .72f, h * .44f); hp.lineTo(w * .62f, h * .32f)
                    hp.quadraticTo(w * .5f, h * .36f, w * .38f, h * .32f); hp.close()
                }
            }
            drawPath(hp, c.hair); drawPath(hp, Ink.Outline, style = stroke)
            // eyes
            val open = if (live && blink > .5f) 0.15f else 1f
            for (ex in listOf(.42f, .58f)) {
                val eye = Offset(w * ex, h * .46f)
                drawOval(Ink.Outline, Offset(eye.x - w * .022f, eye.y - h * .03f * open), Size(w * .044f, h * .06f * open))
                if (c.glasses) drawCircle(Ink.Outline, w * .06f, eye, style = stroke)
            }
            if (c.glasses) drawLine(Ink.Outline, Offset(w * .48f, h * .46f), Offset(w * .52f, h * .46f), stroke.width)
            // smile
            val smile = Path().apply { moveTo(w * .44f, h * .58f); quadraticTo(w * .5f, h * .63f, w * .56f, h * .58f) }
            drawPath(smile, Ink.Outline, style = Stroke(w * .012f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            // lucy visor glow
            if (c.id == "neon") drawRoundRect(Color(0xFFFF2E93), Offset(w * .34f, h * .43f), Size(w * .32f, h * .05f), CornerRadius(w * .03f), alpha = .55f)
        }
    }
}

/** A reading buddy: real art when [Character.artRes] is set, otherwise the drawn placeholder. */
@Composable
fun CharacterAvatar(c: Character, modifier: Modifier = Modifier, reducedMotion: Boolean = LocalMotionPolicy.current.reduced, locked: Boolean = false) {
    val art = c.artRes
    if (art == null) PlaceholderAvatar(c, modifier, reducedMotion) else ArtAvatar(c, art, modifier, reducedMotion, locked)
}

/** Wide art cropped to whatever shape the screen gives it, with a slow "breathing" zoom. */
@Composable
private fun ArtAvatar(c: Character, art: Int, modifier: Modifier, reducedMotion: Boolean, locked: Boolean) {
    val t = rememberInfiniteTransition(label = "breathe")
    val zoom by t.animateFloat(1f, 1.05f, infiniteRepeatable(tween(4200, easing = EaseInOut), RepeatMode.Reverse), label = "zoom")
    Box(modifier.clipToBounds()) {
        Image(
            painter = painterResource(art),
            contentDescription = null,   // the card around it carries the spoken description
            contentScale = ContentScale.Crop,
            // Locked guides are shown washed out until they are bought.
            colorFilter = if (locked) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.05f) }) else null,
            alpha = if (locked) 0.55f else 1f,
            alignment = BiasAlignment(horizontalBias = c.focusX * 2f - 1f, verticalBias = -0.3f),
            modifier = Modifier.fillMaxSize().graphicsLayer {
                val k = if (reducedMotion) 1f else zoom
                scaleX = k; scaleY = k
            },
        )
    }
}
