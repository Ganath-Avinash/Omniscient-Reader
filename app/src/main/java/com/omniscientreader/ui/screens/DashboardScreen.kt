package com.omniscientreader.ui.screens

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniscientreader.EasyReadApp
import com.omniscientreader.data.Characters
import com.omniscientreader.data.db.StreakState
import com.omniscientreader.data.progress.StreakEngine
import com.omniscientreader.data.settings.AppSettings
import com.omniscientreader.ui.components.*
import com.omniscientreader.ui.theme.Ink
import com.omniscientreader.ui.theme.LocalMotionPolicy
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.omniscientreader.data.CharacterLines
import com.omniscientreader.data.Moment
import com.omniscientreader.data.progress.Milestones
import java.time.DayOfWeek
import java.time.LocalDate

/** Home: today's progress ring with your buddy, this week's bars, and the latest saved words (ref 4). */
@Composable
fun DashboardScreen(app: EasyReadApp, settings: AppSettings, onSettings: (AppSettings) -> Unit = {}, onOpenLevels: () -> Unit = {}, onOpenShop: () -> Unit = {}, onOpenReader: () -> Unit = {}, onOpenSearch: () -> Unit = {}) {
    val wordTotal by app.db.words().observeTotal().collectAsState(0)
    val wallet by app.db.wallet().observe().collectAsState(null)
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }
    val monday = remember(today) { today.with(DayOfWeek.MONDAY) }
    val logs by app.db.dayLogs().observeRange(monday.toString(), monday.plusDays(6).toString()).collectAsState(emptyList())
    val streakRow by app.db.streak().observe().collectAsState(null)
    val recent by app.db.words().observeRecent(5).collectAsState(emptyList())
    val speak = rememberSpeaker(settings.characterId)

    val streak = StreakEngine.display(streakRow ?: StreakState(), today)
    val todayLog = logs.firstOrNull { it.date == today.toString() }
    val count = todayLog?.wordsCount ?: 0
    val goal = todayLog?.goal ?: settings.dailyGoal
    val character = Characters.firstOrNull { it.id == settings.characterId } ?: Characters.first()
    val weekTotal = logs.sumOf { it.wordsCount }

    HalftoneBackground {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Easy Read", fontSize = 32.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, modifier = Modifier.weight(1f).semantics { heading() })
                StatPill(Color(0xFFFFB4A2), "Streak: ${streak.current} days") {
                    AppIcon(IconKind.Flame, size = 22.dp, tint = Color(0xFF1A1A1A), fill = Color(0xFFFF5A36))
                    Spacer(Modifier.width(6.dp))
                    Text("${streak.current}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A1A1A))
                }
                Spacer(Modifier.width(8.dp))
                StatPill(Color(0xFFCDE7FA), "${streak.freezes} streak freezes") {
                    AppIcon(IconKind.Snowflake, size = 22.dp, tint = Color(0xFF1F5F99))
                    Spacer(Modifier.width(6.dp))
                    Text("${streak.freezes}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A1A1A))
                }
            }

            SearchEntry(onOpenSearch)

            PanelCard(Modifier.fillMaxWidth(), shadow = Ink.Accent) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    ProgressRing(count, goal, Modifier.weight(1f).aspectRatio(1f))
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        SpeechBubble(
                            CharacterLines.pick(character.id,
                                when {
                                    count >= goal -> Moment.GOAL_MET
                                    count == 0 && streak.atRisk -> Moment.STREAK_RISK
                                    else -> Moment.KEEP_GOING
                                }, today.toEpochDay().toInt()),
                            Modifier.fillMaxWidth(),
                            icon = if (count >= goal) IconKind.Sparkle else null,
                        )
                        Spacer(Modifier.height(8.dp))
                        PanelCard(Modifier.fillMaxWidth().height(150.dp), shadowOffset = 0.dp, border = 1.5.dp) {
                            CharacterAvatar(character, Modifier.fillMaxSize())
                        }
                    }
                }
            }

            Milestones.next(streak.current, wordTotal, settings.milestonesSeen)?.let { m ->
                MilestoneDialog(m.title, CharacterLines.pick(character.id, Moment.MILESTONE, m.threshold), character.name.substringBefore(' ')) {
                    onSettings(settings.copy(milestonesSeen = settings.milestonesSeen + m.id))
                }
            }
            wallet?.let { w ->
                LevelCard(w, onLevels = onOpenLevels, onShop = onOpenShop)
                val reached = com.omniscientreader.data.progress.Levels.forXp(w.xp)
                if (reached.number > w.seenLevel) LevelUpDialog(reached) { scope.launch { app.progress.markLevelSeen(reached.number) } }
            }

            PanelCard(Modifier.fillMaxWidth().pressable(Role.Button, onOpenReader)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Panel Reader", fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Text("Read manga and webtoon panels in other apps", fontSize = 15.sp)
                    }
                    AppIcon(IconKind.ChevronRight, size = 22.dp)
                }
            }

            PanelCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("This Week", fontSize = 24.sp, fontWeight = FontWeight.Black)
                    Text("$weekTotal words learnt this week", fontSize = 16.sp)
                    Spacer(Modifier.height(12.dp))
                    WeekBars(monday, today, logs.associate { it.date to it.wordsCount }, goal)
                }
            }

            Text("Recent Words", fontSize = 24.sp, fontWeight = FontWeight.Black)
            if (recent.isEmpty()) {
                SpeechBubble("No words yet. In Chrome, select a word and tap Look up, then Save.")
            } else {
                recent.forEach { w -> WordRow(w.lemma, w.meaning, onSpeak = { speak(w.lemma) }) }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ProgressRing(count: Int, goal: Int, modifier: Modifier) {
    val accent = Ink.Accent
    val track = Ink.Faint
    val target = (count.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f)
    // The ring fills smoothly; with Reduced motion it simply jumps to the value.
    val fraction by animateFloatAsState(target, tween(if (LocalMotionPolicy.current.reduced) 0 else 700), label = "ring")
    Box(modifier.semantics { contentDescription = "$count of $goal words today" }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(6.dp)) {
            val stroke = 16.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(accent, -90f, 360f * fraction, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$count of $goal", fontSize = 26.sp, fontWeight = FontWeight.Black)
            Text("words today", fontSize = 14.sp)
        }
    }
}

@Composable
private fun WeekBars(monday: LocalDate, today: LocalDate, counts: Map<String, Int>, goal: Int) {
    val letters = listOf("M", "T", "W", "T", "F", "S", "S")
    val top = maxOf(goal, counts.values.maxOrNull() ?: 0, 1)
    val outline = Ink.Black
    Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
        for (i in 0..6) {
            val date = monday.plusDays(i.toLong())
            val n = counts[date.toString()] ?: 0
            val h = if (date.isAfter(today)) 0.04f else (n.toFloat() / top).coerceIn(0.04f, 1f)
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier.fillMaxWidth().fillMaxHeight(h)
                            .semantics { contentDescription = "${date.dayOfWeek}: $n words" }
                            .background(if (n > 0) Ink.Accent else Ink.Faint, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .border(1.5.dp, outline, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)),
                    )
                }
                Text(letters[i], fontSize = 14.sp, fontWeight = if (date == today) FontWeight.Black else FontWeight.Normal)
            }
        }
    }
}

/** One saved word in a list: word, short meaning and a speaker button. */
@Composable
fun WordRow(lemma: String, meaning: String, known: Boolean = false, onSpeak: () -> Unit) {
    PanelCard(Modifier.fillMaxWidth(), shadowOffset = 4.dp, border = 1.5.dp) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(lemma, fontSize = 22.sp, fontWeight = FontWeight.Black)
                    if (known) { Spacer(Modifier.width(8.dp)); AppIcon(IconKind.Check, size = 18.dp, tint = Ink.AccentText) }
                }
                Text(meaning, fontSize = 16.sp, maxLines = 2)
            }
            Box(
                Modifier.size(48.dp).semantics { contentDescription = "Hear $lemma" }.clickable(onClick = onSpeak),
                contentAlignment = Alignment.Center,
            ) { AppIcon(IconKind.Speaker, size = 26.dp) }
        }
    }
}
