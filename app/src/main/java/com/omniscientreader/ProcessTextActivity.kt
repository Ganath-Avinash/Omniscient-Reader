package com.omniscientreader

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.lifecycle.lifecycleScope
import com.omniscientreader.data.CharacterLines
import com.omniscientreader.data.Characters
import com.omniscientreader.data.Moment
import com.omniscientreader.data.dictionary.LookupResult
import com.omniscientreader.data.settings.AppSettings
import com.omniscientreader.ui.popup.PaperPopup
import com.omniscientreader.ui.popup.PopupState
import com.omniscientreader.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The "Look up" entry in the text-selection menu of other apps (Chrome, readers, ...).
 * It shows a translucent paper popup over the app the reader was in; Close or a tap outside returns them there.
 * The reader's own text is read-only: we never send anything back (no EXTRA_PROCESS_TEXT result).
 */
class ProcessTextActivity : ComponentActivity() {
    private var state by mutableStateOf<PopupState>(PopupState.Loading)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val started = SystemClock.elapsedRealtime()
        val app = application as EasyReadApp
        val selected = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
        val sourceApp = callingActivity?.packageName

        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { app.dictionary.lookup(selected) }
            val existing = (result as? LookupResult.Found)?.let { withContext(Dispatchers.IO) { app.db.words().byLemma(it.entry.lemma) } }
            state = PopupState.Result(result, saved = existing != null, known = existing?.known == true)
            // Target from the plan: meaning visible within 300 ms of tapping Look up. Read it in Logcat, filter "EasyReadLookup".
            Log.d("EasyReadLookup", "lookup ready in ${SystemClock.elapsedRealtime() - started} ms (word: ${selected.length} chars)")
        }

        setContent {
            val settings by app.settings.settings.collectAsState(initial = AppSettings())
            AppTheme(settings.theme, settings.accent, settings.textScale, settings.reducedMotion, manageWindow = false) {
                val guide = Characters.firstOrNull { it.id == settings.characterId }
                val found = ((state as? PopupState.Result)?.result as? LookupResult.Found)?.entry
                // Same word, same line, so the guide doesn't change their mind on a second tap.
                val guideLine = if (guide != null && found != null)
                    CharacterLines.pick(guide.id, Moment.WORD_INTRO, found.lemma.hashCode(), found.lemma) else null
                Box(
                    Modifier.fillMaxSize()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { finish() }
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // The popup swallows taps on itself so only the dim area outside closes it.
                    Box(Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}) {
                        PaperPopup(
                            state = state,
                            style = settings.paperStyle,
                            onSave = { save(selected, sourceApp, known = false) },
                            onKnown = { save(selected, sourceApp, known = true) },
                            onSpeak = { speak(it, settings.characterId) },
                            guideName = guide?.name,
                            guideLine = guideLine,
                            onSpeakGuide = { speakGuide(guide, guideLine, (state as? PopupState.Result)?.result) },
                            onClose = { finish() },
                        )
                    }
                }
            }
        }
    }

    /** The guide's intro line and then the meaning, in their pitch, speed and sentence pauses. */
    private fun speakGuide(guide: com.omniscientreader.data.Character?, line: String?, result: LookupResult?) {
        val meaning = (result as? LookupResult.Found)?.entry?.meaning ?: return
        (application as EasyReadApp).speech.speakLine(
            "${line.orEmpty()} $meaning".trim(), guide?.voicePitch ?: 1f, guide?.voiceRate ?: 1f, guide?.pauseMs ?: 300)
    }

    private fun speak(word: String, characterId: String) {
        val c = Characters.firstOrNull { it.id == characterId }
        (application as EasyReadApp).speech.speak(word, c?.voicePitch ?: 1f, c?.voiceRate ?: 1f)
    }

    private fun save(selected: String, sourceApp: String?, known: Boolean) {
        val current = state as? PopupState.Result ?: return
        val found = current.result as? LookupResult.Found ?: return
        val app = application as EasyReadApp
        state = current.copy(saved = true, known = current.known || known)
        lifecycleScope.launch(Dispatchers.IO) {
            val reward = app.words.save(found.entry, selected, sourceApp, known)
            if (reward != null) (state as? PopupState.Result)?.let { state = it.copy(reward = reward) }
        }
    }

}
