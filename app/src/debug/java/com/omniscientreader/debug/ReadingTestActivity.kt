package com.omniscientreader.debug

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniscientreader.EasyReadApp
import com.omniscientreader.data.dictionary.LookupResult
import com.omniscientreader.data.settings.AppSettings
import com.omniscientreader.reader.*
import com.omniscientreader.ui.components.*
import com.omniscientreader.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.Locale

/**
 * Test builds only: runs the real Panel Reader engine over cut-outs of the sample screenshots and scores it.
 * This is the only way to measure it, because ML Kit does not run on a PC.
 */
class ReadingTestActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as EasyReadApp
        setContent {
            val s by app.settings.settings.collectAsState(initial = AppSettings())
            AppTheme(s.theme, s.accent, s.textScale, s.reducedMotion) {
                var progress by remember { mutableStateOf("Starting") }
                var report by remember { mutableStateOf<String?>(null) }
                LaunchedEffect(Unit) { report = runCatching { run(app) { progress = it } }.getOrElse {
                    if (it is java.io.FileNotFoundException) "The sample panels are not in this copy of the project, so there is nothing to test." else "The test stopped: $it"
                } }
                HalftoneBackground {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).systemBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        BackButton { finish() }
                        Text("Reading test", fontSize = 30.sp, fontWeight = FontWeight.Black)
                        val done = report
                        if (done == null) Text(progress, fontSize = 18.sp) else {
                            ChoiceChip("Copy results", selected = false, description = "Copy results", Modifier.fillMaxWidth()) {
                                getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Reading test", done))
                            }
                            PanelCard(Modifier.fillMaxWidth()) { SelectionContainer { Text(done, Modifier.padding(16.dp), fontSize = 15.sp, lineHeight = 21.sp) } }
                        }
                    }
                }
            }
        }
    }

    private class Tally { var words = 0; var right = 0; var firstTry = 0; var extra = 0; var hard = 0; var hardFound = 0 }

    private suspend fun run(app: EasyReadApp, onProgress: (String) -> Unit): String {
        val reader = PanelTextReader { app.dictionary.lookup(it) is LookupResult.Found }
        try {
            val warmAt = SystemClock.elapsedRealtime()
            reader.warmUp()
            val warm = SystemClock.elapsedRealtime() - warmAt
            val cases = withContext(Dispatchers.IO) { JSONArray(assets.open("panels/cases.json").bufferedReader().use { it.readText() }) }
            val tallies = linkedMapOf("clean" to Tally(), "art" to Tally(), "sfx" to Tally())
            val times = ArrayList<Long>(); val misses = ArrayList<String>(); var twice = 0
            for (i in 0 until cases.length()) {
                onProgress("Reading ${i + 1} of ${cases.length()}")
                val case = cases.getJSONObject(i)
                val picture = withContext(Dispatchers.IO) { assets.open("panels/" + case.getString("file")).use { BitmapFactory.decodeStream(it) } } ?: error("missing picture")
                val expected = ReadingScore.words(case.getString("text"))
                val at = SystemClock.elapsedRealtime()
                val read = reader.read(picture, PxBox(0, 0, picture.width, picture.height))
                val answer = withContext(Dispatchers.IO) { WordPicker.pick(read.words) { app.dictionary.lookup(it) } }
                times += SystemClock.elapsedRealtime() - at
                picture.recycle()
                if (read.passes == 2) twice++
                val got = read.words.flatMap { ReadingScore.words(it.text) }
                val right = ReadingScore.correct(expected, got)
                val key = withContext(Dispatchers.IO) { WordPicker.pick(expected.map { CleanWord(it, it.lowercase(), PxBox(0, 0, 0, 0), true) }) { app.dictionary.lookup(it) } }
                tallies.getValue(case.getString("kind")).apply {
                    words += expected.size; this.right += right; extra += got.size - right
                    firstTry += ReadingScore.correct(expected, read.firstTry.flatMap { ReadingScore.words(it.text) })
                    hard += key.hard.size; hardFound += key.hard.count { h -> answer.hard.any { it.entry.lemma == h.entry.lemma } }
                }
                if (right < expected.size) misses += "$i ${case.getString("kind")}: wanted ${expected.joinToString(" ")} | got ${got.joinToString(" ")}"
            }
            times.sort()
            fun percent(a: Int, b: Int) = if (b == 0) "-" else String.format(Locale.US, "%.1f%%", 100f * a / b)
            fun line(name: String, t: Tally) = "$name: ${percent(t.right, t.words)} of words right (${t.right}/${t.words}), first pass alone ${percent(t.firstTry, t.words)}, ${t.extra} extra words, hard words answered ${t.hardFound}/${t.hard}"
            return buildString {
                appendLine("${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}")
                appendLine(line("Clean text (target 95%)", tallies.getValue("clean")))
                appendLine(line("Small text over art", tallies.getValue("art")))
                appendLine(line("Sound effects", tallies.getValue("sfx")))
                appendLine("Time per box (reading and lookup): typical ${times[times.size / 2]} ms, slow ${times[times.size * 95 / 100]} ms, slowest ${times.last()} ms. Target under 1500 ms.")
                appendLine("Model load: $warm ms. Second pass used on $twice of ${times.size}.")
                appendLine(); appendLine("Misses (${misses.size}):"); misses.forEach { appendLine(it) }
            }
        } finally { reader.close() }
    }
}
