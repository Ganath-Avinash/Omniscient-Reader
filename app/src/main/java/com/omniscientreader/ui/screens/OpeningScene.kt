package com.omniscientreader.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniscientreader.data.Character
import com.omniscientreader.ui.components.*
import com.omniscientreader.ui.theme.Ink
import com.omniscientreader.ui.theme.LocalMotionPolicy
import kotlinx.coroutines.delay

/**
 * Short greeting when the app opens: your guide, a line in their voice, and your streak.
 * It closes on a tap or after a few seconds. It can be turned off in Settings.
 */
@Composable
fun OpeningScene(character: Character, line: String, streakDays: Int, onSpeak: (String) -> Unit, onDone: () -> Unit) {
    val reduced = LocalMotionPolicy.current.reduced
    val enter = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduced) enter.animateTo(1f, tween(450))
        delay(3200)
        onDone()
    }
    HalftoneBackground(Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDone() }) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Easy Read", fontSize = 32.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
            Spacer(Modifier.height(16.dp))
            PanelCard(
                Modifier.weight(1f).fillMaxWidth().graphicsLayer { translationY = (1f - enter.value) * 60f; alpha = enter.value },
                shadow = Ink.Accent, shadowOffset = 8.dp, border = 3.dp,
            ) { CharacterAvatar(character, Modifier.fillMaxSize()) }
            Spacer(Modifier.height(18.dp))
            Box(Modifier.alpha(enter.value)) {
                SpeechBubble(line, Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (streakDays > 0) {
                    StatPill(androidx.compose.ui.graphics.Color(0xFFFFB4A2), "Streak: $streakDays days") {
                        AppIcon(IconKind.Flame, size = 22.dp, tint = androidx.compose.ui.graphics.Color(0xFF1A1A1A), fill = androidx.compose.ui.graphics.Color(0xFFFF5A36))
                        Spacer(Modifier.width(6.dp))
                        Text("$streakDays", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color(0xFF1A1A1A))
                    }
                }
                Box(Modifier.size(48.dp).clickable { onSpeak(line) }.semantics { contentDescription = "Hear ${character.name}" }, contentAlignment = Alignment.Center) {
                    AppIcon(IconKind.Speaker, size = 28.dp)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Tap to start", fontSize = 14.sp)
        }
    }
}
