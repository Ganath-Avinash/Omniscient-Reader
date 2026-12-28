package com.omniscientreader.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniscientreader.ui.components.*

/** One card of the guide: a short title and a few plain lines. Kept as data so wording is easy to change in one place. */
private data class GuideSection(val title: String, val lines: List<String>)

private val guide = listOf(
    GuideSection(
        "Set up once",
        listOf(
            "1. Open Panel Reader and tap Allow under \"Show over other apps\". Android opens its own settings page: find Easy Read and switch it on, then press back.",
            "2. Notifications are optional. They give you buttons to bring back a hidden bubble or turn the reader off.",
            "3. Tap Start reading. Android asks to record or cast your screen. Choose to share the whole screen. Easy Read only takes a still picture when you tap the bubble.",
        ),
    ),
    GuideSection(
        "Read a panel",
        listOf(
            "Open your reading app (Webtoon, Chrome or any other) and tap the bubble.",
            "The screen freezes. Drag a box over the words you want to read, then let go. Or tap a single word, or tap Read all for the whole screen.",
            "Easy Read reads the text in the box on your phone and shows the meanings, hardest words first. Tap a word to see more, hear it or save it. Everyday words are tucked under \"Show easy words\".",
            "Back or Close takes you straight back to your page.",
        ),
    ),
    GuideSection(
        "Move or hide the bubble",
        listOf(
            "Drag it anywhere. It snaps to the nearest edge.",
            "Hold it to hide it. Use the notification button, or the Easy Read tile in quick settings, to bring it back.",
            "In Panel Reader you can change its size, how faint it is when idle, and which side it sits on.",
        ),
    ),
    GuideSection(
        "If something does not work",
        listOf(
            "A message about blocked screenshots means that app does not allow them (banking apps and private browser tabs often do not). Use the normal \"Look up\" option in the text-selection menu there instead.",
            "If the box shows nothing useful, try Try again and draw the box tighter around clear text.",
            "After you lock the phone, newer Android versions end screen capture. If you see \"Panel Reader paused\", tap it to start again.",
            "To stop completely, tap Turn off in Panel Reader or in the notification.",
        ),
    ),
    GuideSection(
        "Your privacy",
        listOf(
            "The picture of your screen stays in memory only. It is thrown away as soon as you close the selection.",
            "Reading the text happens on your phone. Nothing is saved, uploaded or shared.",
            "You can turn off \"Show over other apps\" at any time in Android settings.",
        ),
    ),
)

/** "How to use Panel Reader": a plain, offline guide reachable from Panel Reader and from Settings. */
@Composable
fun HowToUseScreen(onBack: () -> Unit) {
    HalftoneBackground {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).systemBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            BackButton(onBack)
            Text("How to use Panel Reader", fontSize = 30.sp, fontWeight = FontWeight.Black, modifier = Modifier.semantics { heading() })
            guide.forEach { section ->
                PanelCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(section.title, fontSize = 20.sp, fontWeight = FontWeight.Black, modifier = Modifier.semantics { heading() })
                        section.lines.forEach { Text(it, fontSize = 15.sp, lineHeight = 21.sp) }
                    }
                }
            }
        }
    }
}
