package com.omniscientreader.ui.screens

import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniscientreader.EasyReadApp
import com.omniscientreader.data.db.StreakState
import com.omniscientreader.data.progress.StreakEngine
import com.omniscientreader.ui.components.*
import com.omniscientreader.ui.theme.Ink
import java.time.DayOfWeek
import java.time.LocalDate

/** Streak number, freezes, best run, and the last five weeks as a calendar. */
@Composable
fun StreakScreen(app: EasyReadApp) {
    val today = remember { LocalDate.now() }
    val start = remember(today) { today.with(DayOfWeek.MONDAY).minusWeeks(4) }
    val logs by app.db.dayLogs().observeRange(start.toString(), today.toString()).collectAsState(emptyList())
    val row by app.db.streak().observe().collectAsState(null)
    val state = row ?: StreakState()
    val shown = StreakEngine.display(state, today)
    val byDate = logs.associateBy { it.date }

    HalftoneBackground {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text("Streak", fontSize = 32.sp, fontWeight = FontWeight.Black, modifier = Modifier.semantics { heading() })
            PanelCard(Modifier.fillMaxWidth(), shadow = Ink.Accent) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(IconKind.Flame, size = 40.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("${shown.current}", fontSize = 44.sp, fontWeight = FontWeight.Black)
                        }
                        Text(if (shown.current == 1) "day in a row" else "days in a row", fontSize = 16.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(IconKind.Snowflake, size = 22.dp, tint = Color(0xFF3B8EDC))
                            Spacer(Modifier.width(6.dp))
                            Text("${shown.freezes} of ${StreakEngine.MAX_FREEZES} freezes", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("Best: ${state.best}", fontSize = 16.sp)
                    }
                }
            }

            PanelCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach { Text(it, Modifier.weight(1f), fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
                    }
                    for (w in 0..4) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (d in 0..6) {
                                val date = start.plusWeeks(w.toLong()).plusDays(d.toLong())
                                DayCell(date, today, byDate[date.toString()]?.let { it.wordsCount to it.goal }, Modifier.weight(1f))
                            }
                        }
                    }
                    Text("Filled = goal met, light = some words, empty = none.", fontSize = 13.sp)
                }
            }

            PanelCard(Modifier.fillMaxWidth(), shadowOffset = 4.dp, border = 1.5.dp) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("How it works", fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text("Meet your daily goal and the day counts.", fontSize = 16.sp)
                    Text("Every 7 days in a row earns a freeze (up to 3).", fontSize = 16.sp)
                    Text("Miss a day and a freeze is used automatically to protect your streak.", fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, today: LocalDate, log: Pair<Int, Int>?, modifier: Modifier) {
    val future = date.isAfter(today)
    val met = log != null && log.first >= log.second
    val some = log != null && log.first > 0 && !met
    val fill = when { met -> Ink.Accent; some -> Ink.Accent.copy(alpha = 0.3f); else -> Color.Transparent }
    val border = if (future) Ink.Black.copy(alpha = 0.2f) else Ink.Black
    val label = "${date.dayOfMonth}: " + when { met -> "goal met"; some -> "${log?.first} words"; future -> "upcoming"; else -> "no words" }
    Box(
        modifier.aspectRatio(1f).semantics { contentDescription = label }
            .background(fill, RoundedCornerShape(8.dp))
            .border(if (date == today) 2.5.dp else 1.dp, border, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) { Text("${date.dayOfMonth}", fontSize = 12.sp, color = if (met) Color(0xFF1A1A1A) else Ink.Black.copy(alpha = if (future) 0.4f else 1f)) }
}
