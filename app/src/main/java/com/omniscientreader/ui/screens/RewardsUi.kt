package com.omniscientreader.ui.screens

import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.omniscientreader.data.db.Wallet
import com.omniscientreader.data.progress.Level
import com.omniscientreader.data.progress.Levels
import com.omniscientreader.ui.components.AppIcon
import com.omniscientreader.ui.components.IconKind
import com.omniscientreader.ui.components.PanelCard
import com.omniscientreader.ui.components.pressable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import com.omniscientreader.ui.theme.LocalMotionPolicy
import com.omniscientreader.ui.components.SpeechBubble
import com.omniscientreader.ui.components.StatPill
import com.omniscientreader.ui.theme.Ink

private val DarkText = Color(0xFF1A1A1A)

/** Thin XP bar: filled part uses the accent colour, the rest the faint track. */
@Composable
fun XpBar(fraction: Float, modifier: Modifier = Modifier) {
    val reduced = com.omniscientreader.ui.theme.LocalMotionPolicy.current.reduced
    val shown by androidx.compose.animation.core.animateFloatAsState(fraction, androidx.compose.animation.core.tween(if (reduced) 0 else 600), label = "xp")
    Box(modifier.semantics { contentDescription = "Level progress ${(fraction * 100).toInt()} percent" }.height(14.dp).clip(RoundedCornerShape(7.dp)).background(Ink.Faint).border(1.5.dp, Ink.Black, RoundedCornerShape(7.dp))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(shown.coerceIn(0f, 1f)).background(Ink.Accent))
    }
}

@Composable
fun CoinPill(coins: Int, modifier: Modifier = Modifier) {
    val reduced = LocalMotionPolicy.current.reduced
    val shown by animateIntAsState(coins, tween(if (reduced) 0 else 500), label = "coins")
    StatPill(Color(0xFFFFE6A3), "$coins coins") {
        AppIcon(IconKind.Coin, size = 22.dp, tint = DarkText)
        Spacer(Modifier.width(6.dp))
        Text("$shown", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = DarkText)
    }
}

/** Home card: current level and title, XP bar, coin balance, links to the Levels list and the Shop. */
@Composable
fun LevelCard(wallet: Wallet, onLevels: () -> Unit, onShop: () -> Unit) {
    val p = Levels.progress(wallet.xp)
    PanelCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).clickable(role = Role.Button, onClick = onLevels)
                        .semantics { contentDescription = "Level ${p.level.number}, ${p.level.title}. Open levels" },
                ) {
                    Text("Level ${p.level.number}", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(p.level.title, fontSize = 22.sp, fontWeight = FontWeight.Black)
                }
                Box(Modifier.defaultMinSize(minHeight = 48.dp).clickable(role = Role.Button, onClick = onShop).semantics { contentDescription = "${wallet.coins} coins. Open shop" }) {
                    CoinPill(wallet.coins)
                }
            }
            XpBar(p.fraction, Modifier.fillMaxWidth())
            Text(
                if (p.next == null) "${wallet.xp} XP. You are an Omniscient Reader!"
                else "${p.xpIntoLevel} / ${p.xpForLevel} XP to ${p.next.title}",
                fontSize = 14.sp,
            )
        }
    }
}

/** Shown once when the reader reaches a new level and unlocks its title. */
@Composable
fun LevelUpDialog(level: Level, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        PanelCard(Modifier.fillMaxWidth().popIn(), fill = Ink.Panel, shadow = Ink.Accent, shadowOffset = 6.dp) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppIcon(IconKind.Star, size = 56.dp)
                Text("Level ${level.number}!", fontSize = 28.sp, fontWeight = FontWeight.Black, modifier = Modifier.semantics { heading() })
                Text("New title unlocked", fontSize = 15.sp)
                Text(level.title, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, color = Ink.AccentText)
                Spacer(Modifier.height(6.dp))
                PanelCard(Modifier.fillMaxWidth().pressable(Role.Button, onDismiss), fill = Ink.Accent, shadowOffset = 3.dp) {
                    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                        Text("Nice!", fontSize = 18.sp, fontWeight = FontWeight.Black, color = DarkText)
                    }
                }
            }
        }
    }
}

/** Shown once when a streak or word-count milestone is reached, with a line from your guide. */
@Composable
fun MilestoneDialog(title: String, line: String, guideName: String, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        PanelCard(Modifier.fillMaxWidth().popIn(), fill = Ink.Panel, shadow = Ink.Accent, shadowOffset = 6.dp) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppIcon(IconKind.Sparkle, size = 56.dp)
                Text("Milestone!", fontSize = 28.sp, fontWeight = FontWeight.Black, modifier = Modifier.semantics { heading() })
                Text(title, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, color = Ink.AccentText)
                SpeechBubble(line, Modifier.fillMaxWidth())
                Text("— $guideName", fontSize = 14.sp)
                Spacer(Modifier.height(4.dp))
                PanelCard(Modifier.fillMaxWidth().pressable(Role.Button, onDismiss), fill = Ink.Accent, shadowOffset = 3.dp) {
                    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                        Text("Keep going!", fontSize = 18.sp, fontWeight = FontWeight.Black, color = DarkText)
                    }
                }
            }
        }
    }
}

/** Springy pop-in used by the reward dialogs. Does nothing (full size at once) when reduced motion is on. */
@Composable
fun Modifier.popIn(): Modifier {
    val reduced = LocalMotionPolicy.current.reduced
    val a = remember { Animatable(if (reduced) 1f else 0.82f) }
    LaunchedEffect(Unit) { if (!reduced) a.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow)) }
    return this.graphicsLayer { scaleX = a.value; scaleY = a.value; alpha = ((a.value - 0.82f) / 0.18f).coerceIn(0f, 1f).let { if (reduced) 1f else it } }
}
