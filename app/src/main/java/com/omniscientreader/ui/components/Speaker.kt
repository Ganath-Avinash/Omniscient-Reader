package com.omniscientreader.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.omniscientreader.EasyReadApp
import com.omniscientreader.data.Characters

/** Returns a function that speaks a whole in-character line, with this buddy's pitch, speed and pauses between sentences. */
@Composable
fun rememberLineSpeaker(characterId: String): (String) -> Unit {
    val app = LocalContext.current.applicationContext as EasyReadApp
    val c = Characters.firstOrNull { it.id == characterId }
    return { line -> app.speech.speakLine(line, c?.voicePitch ?: 1f, c?.voiceRate ?: 1f, c?.pauseMs ?: 300) }
}

/** Returns a function that speaks a word with the chosen buddy's voice pitch and speed, using the app's shared engine. */
@Composable
fun rememberSpeaker(characterId: String): (String) -> Unit {
    val app = LocalContext.current.applicationContext as EasyReadApp
    val character = Characters.firstOrNull { it.id == characterId }
    return { word -> app.speech.speak(word, character?.voicePitch ?: 1f, character?.voiceRate ?: 1f) }
}
