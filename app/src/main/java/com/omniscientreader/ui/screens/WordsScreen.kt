package com.omniscientreader.ui.screens

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniscientreader.EasyReadApp
import com.omniscientreader.data.settings.AppSettings
import com.omniscientreader.ui.components.*

/** Every word the reader has saved, newest first. */
@Composable
fun WordsScreen(app: EasyReadApp, settings: AppSettings, onOpenSearch: () -> Unit = {}) {
    val words by app.db.words().observeAll().collectAsState(emptyList())
    val speak = rememberSpeaker(settings.characterId)
    HalftoneBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text("Words", fontSize = 32.sp, fontWeight = FontWeight.Black, modifier = Modifier.semantics { heading() })
            Text("${words.size} saved", fontSize = 16.sp)
            Spacer(Modifier.height(12.dp))
            SearchEntry(onOpenSearch)
            Spacer(Modifier.height(16.dp))
            if (words.isEmpty()) {
                SpeechBubble("Your saved words will live here. Select a word in any app and tap Look up.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                    items(words, key = { it.id }) { w -> WordRow(w.lemma, w.meaning, w.known, onSpeak = { speak(w.lemma) }) }
                }
            }
        }
    }
}
