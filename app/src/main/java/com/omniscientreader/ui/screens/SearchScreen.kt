package com.omniscientreader.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniscientreader.EasyReadApp
import com.omniscientreader.data.CharacterLines
import com.omniscientreader.data.Characters
import com.omniscientreader.data.Moment
import com.omniscientreader.data.dictionary.LookupResult
import com.omniscientreader.data.settings.AppSettings
import com.omniscientreader.ui.components.*
import com.omniscientreader.ui.popup.PaperPopup
import com.omniscientreader.ui.popup.PopupState
import com.omniscientreader.ui.theme.Ink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Search a word: type, see suggestions as you go, then read the meaning and example on the same paper as the Look up popup.
 * Hear it, hear your guide explain it, save it (same XP, coins and streak as Look up), or mark it known.
 * Everything comes from the dictionary on the phone, so it works offline.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(app: EasyReadApp, settings: AppSettings, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var typing by remember { mutableStateOf(false) }              // true while the box has text the reader has not searched yet
    var shown by remember { mutableStateOf<PopupState.Result?>(null) }
    var suggestions by remember { mutableStateOf(emptyList<String>()) }
    var alternatives by remember { mutableStateOf(emptyList<String>()) }   // "did you mean", for a word that was not found
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val guide = Characters.firstOrNull { it.id == settings.characterId } ?: Characters.first()
    val speak = rememberSpeaker(settings.characterId)

    // Open with the keyboard up, so tapping the widget or the search bar goes straight to typing.
    LaunchedEffect(Unit) { focus.requestFocus() }

    LaunchedEffect(query, typing) {
        suggestions = if (typing) withContext(Dispatchers.IO) { app.dictionary.suggestions(query) } else emptyList()
    }

    fun search(raw: String) {
        val q = raw.trim()
        if (q.isEmpty()) return
        query = q; typing = false; suggestions = emptyList()
        focusManager.clearFocus()
        scope.launch {
            val (result, existing, others, maybe) = withContext(Dispatchers.IO) {
                val r = app.dictionary.lookup(q)
                val f = r as? LookupResult.Found
                Quad(
                    r,
                    f?.let { app.db.words().byLemma(it.entry.lemma) },
                    f?.let { app.dictionary.otherSenses(it.entry) }.orEmpty(),
                    (r as? LookupResult.NotFound)?.let { app.dictionary.didYouMean(it.word) }.orEmpty(),
                )
            }
            shown = PopupState.Result(result, saved = existing != null, known = existing?.known == true, others = others)
            alternatives = maybe
            (result as? LookupResult.Found)?.let { app.settings.addRecentSearch(it.entry.lemma) }
        }
    }

    fun save(known: Boolean) {
        val cur = shown ?: return
        val found = cur.result as? LookupResult.Found ?: return
        shown = cur.copy(saved = true, known = cur.known || known)
        // The app's scope, so the save still finishes if the reader leaves the screen at once.
        app.scope.launch(Dispatchers.IO) {
            val reward = app.words.save(found.entry, found.typed, "search", known)
            if (reward != null) shown = shown?.copy(reward = reward)
        }
    }

    HalftoneBackground {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackButton(onBack)
            }
            Text("Search a word", fontSize = 32.sp, fontWeight = FontWeight.Black, modifier = Modifier.semantics { heading() })

            SearchBox(
                query, hint = "Type a word", focus = focus,
                onChange = { query = it; typing = true; shown = null; alternatives = emptyList() },
                onSearch = { search(query) },
                onClear = { query = ""; typing = false; shown = null; suggestions = emptyList(); alternatives = emptyList(); focus.requestFocus() },
            )

            val result = shown
            when {
                typing && suggestions.isNotEmpty() -> PanelCard(Modifier.fillMaxWidth()) {
                    Column {
                        suggestions.forEach { w ->
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button) { search(w) }.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(w, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                AppIcon(IconKind.ChevronRight, size = 20.dp)
                            }
                        }
                    }
                }
                result != null -> {
                    val found = (result.result as? LookupResult.Found)?.entry
                    val line = found?.let {
                        CharacterLines.pick(guide.id, if (result.saved) Moment.WORD_SAVED else Moment.WORD_INTRO, it.lemma.hashCode(), it.lemma)
                    }
                    PaperPopup(
                        state = result,
                        style = settings.paperStyle,
                        onSave = { save(false) },
                        onKnown = { save(true) },
                        onSpeak = { speak(it) },
                        onClose = { query = ""; typing = false; shown = null; alternatives = emptyList(); focus.requestFocus() },
                        guideName = guide.name.takeIf { found != null },
                        guideLine = line,
                        onSpeakGuide = {
                            if (found != null) app.speech.speakLine("${line.orEmpty()} ${found.meaning}".trim(), guide.voicePitch, guide.voiceRate, guide.pauseMs)
                        },
                    )
                    if (result.result is LookupResult.NotFound) {
                        SpeechBubble(CharacterLines.pick(guide.id, Moment.SEARCH_MISS, (result.result as LookupResult.NotFound).word.hashCode()))
                        if (alternatives.isNotEmpty()) {
                            Text("Did you mean", fontSize = 18.sp, fontWeight = FontWeight.Black)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                alternatives.forEach { w -> WordChip(w) { search(w) } }
                            }
                        }
                    }
                }
                else -> {
                    SpeechBubble(CharacterLines.pick(guide.id, Moment.SEARCH_PROMPT, java.time.LocalDate.now().toEpochDay().toInt()))
                    if (settings.recentSearches.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Recent searches", fontSize = 20.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f).semantics { heading() })
                            Text(
                                "Clear", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink.AccentText,
                                modifier = Modifier.heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically)
                                    .clickable(role = Role.Button) { scope.launch { app.settings.clearRecentSearches() } }.padding(horizontal = 8.dp),
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            settings.recentSearches.forEach { w -> WordChip(w) { search(w) } }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
private fun WordChip(word: String, onClick: () -> Unit) {
    PanelCard(Modifier.defaultMinSize(minHeight = 48.dp).pressable(Role.Button, onClick), shadowOffset = 3.dp, border = 1.5.dp) {
        Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(word, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** The search field, drawn like the rest of the app (outlined paper, hard shadow) with a magnifier and a clear button. */
@Composable
private fun SearchBox(
    value: String, hint: String, focus: FocusRequester,
    onChange: (String) -> Unit, onSearch: () -> Unit, onClear: () -> Unit,
) {
    PanelCard(Modifier.fillMaxWidth(), shadow = Ink.Accent) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(IconKind.Search, size = 26.dp)
            Box(Modifier.weight(1f).padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(hint, fontSize = 20.sp, color = Ink.Black.copy(alpha = 0.6f))
                BasicTextField(
                    value, onChange,
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = "Word to search for" },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink.Black),
                    cursorBrush = SolidColor(Ink.Black),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Search, autoCorrectEnabled = false),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                )
            }
            if (value.isNotEmpty()) {
                Box(
                    Modifier.size(52.dp).semantics { contentDescription = "Clear" }.clickable(role = Role.Button, onClick = onClear),
                    contentAlignment = Alignment.Center,
                ) { AppIcon(IconKind.Close, size = 22.dp) }
            }
        }
    }
}

/** The search bar shown on Home and Words: looks like the field and the widget, and opens the Search screen when tapped. */
@Composable
fun SearchEntry(onClick: () -> Unit, modifier: Modifier = Modifier) {
    PanelCard(modifier.fillMaxWidth().pressable(Role.Button, onClick), shadow = Ink.Accent, shadowOffset = 4.dp, border = 1.5.dp) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 14.dp).semantics(mergeDescendants = true) { contentDescription = "Search a word" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(IconKind.Search, size = 24.dp)
            Spacer(Modifier.width(10.dp))
            Text("Search a word", fontSize = 18.sp, color = Ink.Black.copy(alpha = 0.7f))
        }
    }
}
