package com.omniscientreader.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniscientreader.data.StarterCharacters
import com.omniscientreader.ui.components.*
import com.omniscientreader.ui.theme.Ink

/** Reference: src/ref/1.png. Carousel of 4 buddies, daily-goal chips, Start Reading. */
@Composable
fun PickerScreen(onStart: (characterId: String, goal: Int) -> Unit, onGallery: () -> Unit) {
    val pager = rememberPagerState(initialPage = 0) { StarterCharacters.size }
    var goal by remember { mutableIntStateOf(3) }
    HalftoneBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(24.dp))
            Text("Easy Read", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic)
            Text("Choose your guide!", fontSize = 20.sp)
            Spacer(Modifier.height(20.dp))
            HorizontalPager(pager, contentPadding = PaddingValues(horizontal = 80.dp), pageSpacing = 12.dp) { page ->
                val c = StarterCharacters[page]
                val selected = pager.currentPage == page
                PanelCard(Modifier.fillMaxWidth().aspectRatio(0.76f), border = if (selected) 4.dp else 2.dp) {
                    Box(Modifier.fillMaxSize().padding(8.dp).clip(RoundedCornerShape(14.dp))
                        .semantics { contentDescription = "${c.tag.lowercase()} buddy, ${c.name}" }) {
                        CharacterAvatar(c, Modifier.fillMaxSize())
                        Text(c.tag, Modifier.align(Alignment.BottomCenter).padding(10.dp)
                            .background(Ink.Panel, RoundedCornerShape(8.dp))
                            .border(BorderStroke(1.5.dp, Ink.Black), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 3.dp), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(StarterCharacters.size) { i ->
                    Box(Modifier.size(10.dp).clip(CircleShape).background(if (i == pager.currentPage) Ink.Accent else Ink.Black.copy(alpha = .3f)))
                }
            }
            Spacer(Modifier.height(16.dp))
            SpeechBubble(StarterCharacters[pager.currentPage].line, Modifier.fillMaxWidth())
            Spacer(Modifier.weight(1f))
            Text("Daily Goal", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(1, 3, 5, 10).forEach { n ->
                    ChoiceChip("$n", selected = n == goal, description = "Goal $n words a day", Modifier.weight(1f), fontSize = 22.sp) { goal = n }
                }
            }
            Text("words per day", Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(18.dp))
            PanelCard(Modifier.fillMaxWidth().clickable(role = Role.Button) { onStart(StarterCharacters[pager.currentPage].id, goal) },
                fill = Ink.Accent, shadowOffset = 4.dp, border = 2.dp) {
                Box(Modifier.fillMaxWidth().heightIn(min = 60.dp), contentAlignment = Alignment.Center) {
                    Text("Start Reading", color = Color(0xFF1A1A1A), fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                }
            }
            Text("Appearance", Modifier.padding(top = 12.dp).heightIn(min = 48.dp)
                .clickable(role = Role.Button) { onGallery() }.padding(8.dp), color = Ink.AccentText, fontWeight = FontWeight.Bold)
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}
