package com.omniscientreader.reader

import android.annotation.SuppressLint
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.core.view.ViewCompat
import com.omniscientreader.EasyReadApp
import com.omniscientreader.data.CharacterLines
import com.omniscientreader.data.Characters
import com.omniscientreader.data.Moment
import com.omniscientreader.data.db.Word
import com.omniscientreader.data.dictionary.LookupResult
import com.omniscientreader.data.progress.Reward
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The answer beside the box: a list of the words in the panel, hardest first, and a full entry for the one you tap.
 * Plain views, because it lives in a window over other apps where Compose has no activity to attach to.
 */
@SuppressLint("ViewConstructor")
class AnswerCard(
    private val ui: ReaderUi,
    private val app: EasyReadApp,
    private val scope: CoroutineScope,
    private val answer: Answer,
    private val maxHeight: Int,
    private val note: String?,              // timing line, test builds only
    private val onAgain: () -> Unit,
    private val onClose: () -> Unit,
) : FrameLayout(ui.context) {
    private class Status(var saved: Boolean = false, var known: Boolean = false, var reward: Reward? = null)

    private val guide = Characters.firstOrNull { it.id == ui.settings.characterId } ?: Characters.first()
    private val status = HashMap<String, Status>()
    private var showEasy = answer.hard.isEmpty()
    private var opened: LookupResult.Found? = null

    init {
        ViewCompat.setAccessibilityPaneTitle(this, "Word meanings")
        showList()
    }

    /** Back steps out of an opened word first. Returns false when there is nothing to step out of. */
    fun back(): Boolean = if (opened != null && hasList) { showList(); true } else false

    private val hasList get() = answer.hard.size + answer.easy.size > 1 || answer.unknown.isNotEmpty()

    // ---- list ----

    private fun showList() {
        opened = null
        val only = (answer.hard + answer.easy).singleOrNull()
        if (only != null && answer.unknown.isEmpty()) { open(only); return }
        val list = column()
        if (answer.sentence.isEmpty()) {
            list.addView(ui.text("No text found", 20f, bold = true))
            list.addView(ui.text("Try a bigger box, or tap right on one word.", 16f), gap(4))
        } else {
            list.addView(ui.text(answer.sentence, 14f).apply { setTypeface(typeface, Typeface.ITALIC); contentDescription = "I read: ${answer.sentence.lowercase()}" })
            if (answer.hard.isEmpty() && answer.easy.isEmpty()) list.addView(ui.text(
                if (answer.unknown.isEmpty()) "Only small grammar words here, nothing to look up." else "None of these are in the dictionary. They may be names.", 16f), gap(8))
            answer.hard.forEach { list.addView(row(it), gap(8)) }
            if (answer.easy.isNotEmpty()) {
                if (showEasy) answer.easy.forEach { list.addView(row(it), gap(8)) }
                else {
                    lateinit var more: View
                    more = ui.button("Show ${answer.easy.size} easy ${if (answer.easy.size == 1) "word" else "words"}") {
                        showEasy = true
                        val at = list.indexOfChild(more)         // unfold in place, so the list does not jump
                        list.removeView(more)
                        answer.easy.forEachIndexed { i, f -> list.addView(row(f), at + i, gap(8)) }
                    }
                    list.addView(more, gap(8))
                }
            }
            if (answer.unknown.isNotEmpty() && answer.hard.size + answer.easy.size > 0)
                list.addView(ui.text("Not in the dictionary (maybe names): ${answer.unknown.joinToString(", ")}", 14f), gap(8))
        }
        note?.let { list.addView(ui.text(it, 12f), gap(8)) }
        show(list, listOf(ui.button("Try again", onClick = onAgain), ui.button("Close", filled = true, onClick = onClose)))
    }

    private fun row(f: LookupResult.Found): View = column().apply {
        background = ui.card(ui.panel); setPadding(ui.dp(12), ui.dp(8), ui.dp(12), ui.dp(8)); minimumHeight = ui.dp(56)
        addView(ui.text(f.entry.lemma, 18f, bold = true))
        addView(ui.text(f.entry.meaning, 15f).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END })
        contentDescription = "${f.entry.lemma}. ${f.entry.meaning}. Tap for more"
        ui.asButton(this) { open(f) }
    }

    // ---- one word ----

    private fun open(f: LookupResult.Found) {
        opened = f
        val e = f.entry
        if (e.lemma !in status) {
            status[e.lemma] = Status()
            scope.launch {
                val old: Word? = withContext(Dispatchers.IO) { runCatching { app.db.words().byLemma(e.lemma) }.getOrNull() }
                if (old != null) { status[e.lemma]?.apply { saved = true; known = known || old.known }; if (opened === f) open(f) }
            }
        }
        val s = status.getValue(e.lemma)
        val line = CharacterLines.pick(guide.id, Moment.WORD_INTRO, e.lemma.hashCode(), e.lemma)

        val body = column()
        body.addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(ui.text(e.lemma, 26f, bold = true), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(ui.button("Hear") { app.speech.speak(e.lemma, guide.voicePitch, guide.voiceRate) }.apply { contentDescription = "Hear ${e.lemma}" })
        })
        body.addView(ui.text(if (f.typed == e.lemma) e.partOfSpeech else "${e.partOfSpeech}, from \u201C${f.typed}\u201D", 14f, bold = true, color = ui.accentText))
        body.addView(ui.text(e.meaning, 18f), gap(4))
        if (!e.example.isNullOrBlank()) body.addView(ui.text("\u201C${e.example}\u201D", 15f).apply { setTypeface(typeface, Typeface.ITALIC) }, gap(6))
        body.addView(ui.text("${guide.name}: $line", 15f).apply {
            background = ui.card(ui.panel); setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(10)); minHeight = ui.dp(48); gravity = Gravity.CENTER_VERTICAL
            contentDescription = "${guide.name} says: $line Tap to hear ${guide.name} explain it"
            ui.asButton(this) { app.speech.speakLine("$line ${e.meaning}", guide.voicePitch, guide.voiceRate, guide.pauseMs) }
        }, gap(10))
        s.reward?.takeIf { it.xp > 0 }?.let { r ->
            body.addView(ui.text("+${r.xp} XP   +${r.coins} coins" + if (r.leveledUp) "   Level up!" else if (r.goalMet) "   Goal met!" else "", 16f, bold = true).apply {
                accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            }, gap(10))
        }
        note?.let { body.addView(ui.text(it, 12f), gap(8)) }

        val save = ui.button(if (s.saved) "Saved" else "Save", filled = !s.saved) { if (!s.saved) save(f, known = false) }
        val known = ui.button(if (s.known) "Known" else "I know it") { if (!s.known) save(f, known = true) }
        val out = if (hasList) ui.button("Back") { showList() } else ui.button("Again", onClick = onAgain)
        show(body, listOf(save, known), listOf(out, ui.button("Close", onClick = onClose)))
    }

    private fun save(f: LookupResult.Found, known: Boolean) {
        val s = status.getValue(f.entry.lemma)
        val before = s.saved to s.known
        s.saved = true; s.known = s.known || known
        if (opened === f) open(f)
        // The app's own scope: closing the card straight after tapping Save must not lose the word.
        app.scope.launch {
            val result = runCatching { withContext(Dispatchers.IO) { app.words.save(f.entry, answer.sentence, "Panel Reader", known) } }
            result.onSuccess { if (it != null) s.reward = it }
                .onFailure { s.saved = before.first; s.known = before.second; android.widget.Toast.makeText(app, "That didn't save. Please try again.", android.widget.Toast.LENGTH_LONG).show() }
            if (opened === f && isAttachedToWindow) open(f)
        }
    }

    // ---- layout ----

    private fun show(body: LinearLayout, vararg rows: List<View>) {
        removeAllViews()
        val footer = column()
        rows.forEachIndexed { r, buttons ->
            val line = LinearLayout(context)
            buttons.forEachIndexed { i, b -> line.addView(b, LinearLayout.LayoutParams(0, MATCH_PARENT, 1f).apply { if (i > 0) marginStart = ui.dp(8) }) }
            footer.addView(line, gap(if (r > 0) 8 else 0))
        }
        val scroll = ScrollView(context).apply { addView(body); isVerticalFadingEdgeEnabled = true }
        addView(CardFrame(context, scroll, footer, maxHeight, ui.dp(14)).apply { background = ui.card(ui.panel) }, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }

    private fun column() = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private fun gap(top: Int) = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = ui.dp(top) }
}
