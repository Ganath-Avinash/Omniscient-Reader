package com.omniscientreader.ui.screens

import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniscientreader.EasyReadApp
import com.omniscientreader.data.db.Wallet
import com.omniscientreader.data.progress.Levels
import com.omniscientreader.data.progress.Rewards
import com.omniscientreader.ui.components.*
import com.omniscientreader.ui.theme.Ink

/** The ladder from Beginner to Omniscient Reader: reached levels show their title, later ones are locked. */
@Composable
fun LevelsScreen(app: EasyReadApp, onBack: () -> Unit) {
    val wallet by app.db.wallet().observe().collectAsState(null)
    val xp = (wallet ?: Wallet()).xp
    val current = Levels.forXp(xp)
    HalftoneBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            BackButton(onBack)
            Text("Levels and titles", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.semantics { heading() })
            Text("$xp XP so far. Save new words to earn more.", fontSize = 16.sp)
            Levels.all.forEach { l ->
                val reached = l.number <= current.number
                val now = l.number == current.number
                PanelCard(Modifier.fillMaxWidth().semantics {
                    contentDescription = "Level ${l.number}, ${l.title}, " + if (reached) "unlocked" else "locked, needs ${l.xpNeeded} XP"
                }, shadow = if (now) Ink.Accent else Ink.Shadow, shadowOffset = if (now) 5.dp else 3.dp, border = if (now) 3.dp else 1.5.dp) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AppIcon(if (reached) IconKind.Star else IconKind.Lock, size = 30.dp)
                        Column(Modifier.weight(1f)) {
                            Text(l.title, fontSize = 20.sp, fontWeight = FontWeight.Black)
                            Text(if (now) "Level ${l.number}, your current title" else "Level ${l.number}", fontSize = 14.sp)
                        }
                        Text(if (l.xpNeeded == 0) "Start" else "${l.xpNeeded} XP", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text(
                "Every new word: +${Rewards.WORD_XP} XP and +${Rewards.WORD_COINS} coins. Reaching your daily goal: +${Rewards.GOAL_XP} XP and +${Rewards.GOAL_COINS} coins. " +
                    "Every 7th streak day: +${Rewards.SEVEN_DAY_XP} XP and +${Rewards.SEVEN_DAY_COINS} coins. " +
                    "The first ${Rewards.REWARDED_WORDS_PER_DAY} new words of a day pay out.",
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(24.dp).navigationBarsPadding())
        }
    }
}
