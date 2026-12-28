package com.omniscientreader.ui.screens

import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.heading
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniscientreader.data.Characters
import com.omniscientreader.data.settings.AppSettings
import com.omniscientreader.ui.components.*
import com.omniscientreader.ui.theme.Accent
import com.omniscientreader.ui.theme.Ink
import com.omniscientreader.ui.theme.LocalMotionPolicy
import com.omniscientreader.ui.theme.TextSizes
import com.omniscientreader.ui.theme.ThemeMode

/** Appearance settings (theme, accent, text size, motion), then the design-system showcase from Day 1. */
@Composable
fun GalleryScreen(settings: AppSettings, onChange: (AppSettings) -> Unit, onBack: () -> Unit) {
    HalftoneBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)) {
            BackButton(onBack)
            Text("Appearance", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.semantics { heading() })

            PanelCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Theme", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { m ->
                            val name = when (m) { ThemeMode.LIGHT -> "Light"; ThemeMode.DARK -> "Dark"; ThemeMode.HIGH_CONTRAST -> "High contrast" }
                            ChoiceChip(name, settings.theme == m, "$name theme", Modifier.weight(1f), fontSize = 14.sp) { onChange(settings.copy(theme = m)) }
                        }
                    }
                    Text("High contrast uses pure black and white with thicker outlines.", fontSize = 14.sp)
                }
            }

            PanelCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Accent colour", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Accent.entries.forEach { a ->
                            val on = settings.accent == a
                            Box(
                                Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(a.fill)
                                    .border(if (on) 3.dp else 1.5.dp, Ink.Black, RoundedCornerShape(12.dp))
                                    .semantics { contentDescription = "${a.label} accent"; role = Role.RadioButton; selected = on }
                                    .clickable { onChange(settings.copy(accent = a)) },
                                contentAlignment = Alignment.Center,
                            ) { if (on) AppIcon(IconKind.Check, size = 24.dp, tint = Color(0xFF1A1A1A)) }
                        }
                    }
                }
            }

            PanelCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Text size", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextSizes.levels.forEachIndexed { i, level ->
                            val label = TextSizes.labels[i]
                            ChoiceChip(label, TextSizes.snap(settings.textScale) == level, "$label text, ${(level * 100).toInt()} percent",
                                Modifier.weight(1f), fontSize = 14.sp) { onChange(settings.copy(textScale = level)) }
                        }
                    }
                    Text("Words look like this.", fontSize = 16.sp)
                }
            }

            PanelCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Reduced motion", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("Turns off sliding, zooming and filling animations.", fontSize = 14.sp)
                        }
                        Switch(
                            settings.reducedMotion, { onChange(settings.copy(reducedMotion = it)) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF1A1A1A), checkedTrackColor = Ink.Accent, checkedBorderColor = Ink.Black,
                                uncheckedThumbColor = Ink.Black, uncheckedTrackColor = Ink.Panel, uncheckedBorderColor = Ink.Black,
                            ),
                        )
                    }
                    MotionPreview()
                }
            }

            Text("Components", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            PanelCard(Modifier.fillMaxWidth(), shadow = Ink.Accent) { Text("Accent shadow panel", Modifier.padding(20.dp)) }
            PanelCard(Modifier.fillMaxWidth()) { Text("Default panel with a hard shadow", Modifier.padding(20.dp)) }
            SpeechBubble("Ready to level up your vocabulary? Let's read!", Modifier.fillMaxWidth())

            Text("Reading buddies", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Characters.forEach { c ->
                    PanelCard(Modifier.weight(1f).aspectRatio(0.76f), shadowOffset = 4.dp, border = 1.5.dp) {
                        CharacterAvatar(c, Modifier.fillMaxSize())
                    }
                }
            }

            Text("Icons", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            PanelCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    IconKind.entries.forEach { AppIcon(it, size = 28.dp) }
                }
            }
            Spacer(Modifier.height(24.dp).navigationBarsPadding())
        }
    }
}

/** A dot that slides back and forth, so the Reduced motion switch has something visible to stop. */
@Composable
private fun MotionPreview() {
    val reduced = LocalMotionPolicy.current.reduced
    val t = rememberInfiniteTransition(label = "preview")
    val x by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1100, easing = EaseInOut), RepeatMode.Reverse), label = "x")
    val accent = Ink.Accent
    val outline = Ink.Black
    val faint = Ink.Faint
    Canvas(Modifier.fillMaxWidth().height(32.dp).semantics { contentDescription = if (reduced) "Motion preview, still" else "Motion preview, moving" }) {
        val r = 11.dp.toPx()
        val cy = size.height / 2
        drawLine(faint, Offset(r, cy), Offset(size.width - r, cy), 4.dp.toPx())
        val cx = r + (size.width - 2 * r) * (if (reduced) 0.5f else x)
        drawCircle(accent, r, Offset(cx, cy))
        drawCircle(outline, r, Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
    }
}
