package com.omniscientreader.ui.popup

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omniscientreader.data.dictionary.DictEntry
import com.omniscientreader.data.dictionary.LookupResult
import com.omniscientreader.data.progress.Reward
import com.omniscientreader.data.shop.PaperStyle
import androidx.compose.ui.graphics.drawscope.clipPath
import com.omniscientreader.ui.components.AppIcon
import com.omniscientreader.ui.components.IconKind
import com.omniscientreader.ui.theme.Ink
import com.omniscientreader.ui.theme.LocalMotionPolicy
import kotlin.math.sin

/** What the popup shows. [Loading] exists so the paper can appear instantly while the lookup runs. */
sealed interface PopupState {
    data object Loading : PopupState
    data class Result(
        val result: LookupResult, val saved: Boolean = false, val known: Boolean = false, val reward: Reward? = null,
        val others: List<DictEntry> = emptyList(),      // the word's other parts of speech (search screen only)
    ) : PopupState
}

internal fun PaperStyle.paperColor() = when (this) {   // paper is a physical object, so it looks the same in every theme
    PaperStyle.CLASSIC -> Color(0xFFFFF4DC); PaperStyle.KRAFT -> Color(0xFFDDBF93)
    PaperStyle.GRAPH -> Color(0xFFFFFFFF); PaperStyle.NOTE -> Color(0xFFFFEA7A)
}
internal fun PaperStyle.foldColor() = when (this) {
    PaperStyle.CLASSIC -> Color(0xFFE9D3A8); PaperStyle.KRAFT -> Color(0xFFC29E6C)
    PaperStyle.GRAPH -> Color(0xFFDCE6F0); PaperStyle.NOTE -> Color(0xFFE6CE4E)
}
private val PaperInk = Color(0xFF2A211B)
private val TapeColor = Color(0xCCFFD66B)

/** Torn bottom edge and a folded top-right corner, drawn as one shape so the shadow follows it. */
private fun paperPath(w: Float, h: Float, fold: Float, tear: Float): Path = Path().apply {
    moveTo(0f, 0f)
    lineTo(w - fold, 0f)
    lineTo(w, fold)
    lineTo(w, h - tear)
    val steps = 22
    for (i in steps downTo 0) {                              // zig-zag tear from right to left
        val x = w * i / steps
        val y = h - tear * (0.35f + 0.65f * (0.5f + 0.5f * sin(i * 2.3f)))
        lineTo(x, y)
    }
    close()
}

@Composable
fun PaperPopup(
    state: PopupState,
    onSave: () -> Unit,
    onKnown: () -> Unit,
    onSpeak: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    style: PaperStyle = PaperStyle.CLASSIC,
    guideName: String? = null,          // the reader's guide explains the word in their own voice
    guideLine: String? = null,
    onSpeakGuide: () -> Unit = {},
) {
    val reduced = LocalMotionPolicy.current.reduced
    // Unfold: a quick fade plus a vertical unfurl. Reduced motion keeps only the fade.
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(if (reduced) 120 else 220)) }

    val shadow = Ink.Outline
    Box(
        modifier
            .padding(horizontal = 24.dp)
            .graphicsLayer {
                alpha = progress.value
                if (!reduced) { scaleY = 0.86f + 0.14f * progress.value; transformOrigin = TransformOrigin(0.5f, 0f) }
            }
            .rotate(-1.2f),
    ) {
        // The paper itself, with a hard offset shadow (no blur, like the rest of the app).
        Canvas(Modifier.matchParentSize()) {
            val fold = 26.dp.toPx(); val tear = 14.dp.toPx(); val off = 6.dp.toPx()
            val w = size.width - off; val h = size.height - off
            val paper = paperPath(w, h, fold, tear)
            translate(off, off) { drawPath(paper, shadow) }                          // hard shadow, offset down-right
            drawPath(paper, style.paperColor())
            if (style == PaperStyle.GRAPH) clipPath(paper) {      // squared-notebook grid
                val step = 22.dp.toPx(); var x = 0f
                while (x < w) { drawLine(Color(0x334A7BA8), Offset(x, 0f), Offset(x, h), 1f); x += step }
                var y = 0f
                while (y < h) { drawLine(Color(0x334A7BA8), Offset(0f, y), Offset(w, y), 1f); y += step }
            }
            drawPath(paper, shadow, style = Stroke(2.dp.toPx()))
            val fl = Path().apply { moveTo(w - fold, 0f); lineTo(w - fold, fold); lineTo(w, fold); close() }   // folded corner
            drawPath(fl, style.foldColor()); drawPath(fl, shadow, style = Stroke(1.5.dp.toPx()))
            drawRect(TapeColor, Offset(w / 2 - 34.dp.toPx(), -8.dp.toPx()), Size(68.dp.toPx(), 22.dp.toPx()))  // tape
        }
        Column(Modifier.padding(start = 20.dp, end = 26.dp, top = 28.dp, bottom = 30.dp)) {
            when (state) {
                PopupState.Loading -> Text("…", color = PaperInk, fontSize = 22.sp)
                is PopupState.Result -> ResultBody(state, onSave, onKnown, onSpeak, onClose, guideName, guideLine, onSpeakGuide)
            }
        }
    }
}

@Composable
private fun ResultBody(
    s: PopupState.Result, onSave: () -> Unit, onKnown: () -> Unit, onSpeak: (String) -> Unit, onClose: () -> Unit,
    guideName: String?, guideLine: String?, onSpeakGuide: () -> Unit,
) {
    when (val r = s.result) {
        is LookupResult.Found -> {
            val e = r.entry
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(e.lemma, color = PaperInk, fontSize = 30.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Serif)
                    UnderlineScribble()
                }
                SpeakButton("Hear ${e.lemma}") { onSpeak(e.lemma) }
            }
            if (r.typed != e.lemma) Text("from “${r.typed}”", color = PaperInk.copy(alpha = 0.7f), fontSize = 14.sp, fontStyle = FontStyle.Italic)
            if (guideName != null && guideLine != null) {
                Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "$guideName: “$guideLine”", color = Color(0xFFB23A1E), fontSize = 15.sp, fontStyle = FontStyle.Italic,
                        lineHeight = 21.sp, modifier = Modifier.weight(1f),
                    )
                    SpeakButton("Hear $guideName explain ${e.lemma}") { onSpeakGuide() }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(e.partOfSpeech.uppercase(), color = Color(0xFFB23A1E), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Text(e.meaning, color = PaperInk, fontSize = 18.sp, lineHeight = 25.sp)
            Spacer(Modifier.height(8.dp))
            if (!e.example.isNullOrBlank()) {
                Text("“${e.example}”", color = PaperInk.copy(alpha = 0.8f), fontSize = 15.sp, fontStyle = FontStyle.Italic, lineHeight = 21.sp)
            } else {
                // Not every dictionary entry has one, and we never make one up.
                Text("No example sentence for this word in the dictionary.", color = PaperInk.copy(alpha = 0.7f), fontSize = 14.sp, lineHeight = 20.sp)
            }
            s.others.forEach { o ->
                Spacer(Modifier.height(8.dp))
                Text(o.partOfSpeech.uppercase(), color = Color(0xFFB23A1E), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text(o.meaning, color = PaperInk.copy(alpha = 0.9f), fontSize = 15.sp, lineHeight = 21.sp)
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ActionButton(if (s.saved) "Saved" else "Save", filled = true, enabled = !s.saved, done = s.saved, onClick = onSave)
                ActionButton(if (s.known) "Known" else "I know this", filled = false, enabled = !s.known, done = s.known, onClick = onKnown)
                Spacer(Modifier.weight(1f))
                ActionButton("Close", filled = false, onClick = onClose)
            }
            s.reward?.takeIf { it.xp > 0 }?.let { rw ->
                Spacer(Modifier.height(10.dp))
                Text(
                    "+${rw.xp} XP   +${rw.coins} coins" + if (rw.leveledUp) "   Level up!" else if (rw.goalMet) "   Goal met!" else "",
                    color = PaperInk, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                )
            }
        }
        is LookupResult.NotFound -> Message("I couldn't find “${r.word}”.", "Check the spelling, or select just the word itself.", onClose)
        LookupResult.TooLong -> Message("That's more than one word.", "Select just the word you want to look up.", onClose)
        LookupResult.Empty -> Message("Nothing to look up.", "Select a word first, then tap Look up.", onClose)
    }
}

@Composable
private fun Message(title: String, hint: String, onClose: () -> Unit) {
    Text(title, color = PaperInk, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
    Spacer(Modifier.height(4.dp))
    Text(hint, color = PaperInk.copy(alpha = 0.8f), fontSize = 16.sp)
    Spacer(Modifier.height(14.dp))
    ActionButton("Close", filled = true, onClick = onClose)
}

/** Hand-drawn wavy underline under the headword. */
@Composable
private fun UnderlineScribble() {
    val accent = Ink.Accent
    Canvas(Modifier.width(120.dp).height(10.dp)) {
        val p = Path().apply {
            moveTo(0f, size.height / 2)
            var x = 0f
            while (x < size.width) { quadraticTo(x + 10.dp.toPx(), 0f, x + 20.dp.toPx(), size.height / 2); x += 20.dp.toPx() }
        }
        drawPath(p, accent, style = Stroke(3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }
}

@Composable
private fun ActionButton(label: String, filled: Boolean, enabled: Boolean = true, done: Boolean = false, onClick: () -> Unit) {
    val bg = if (filled) Ink.Accent else Color.Transparent
    val fg = if (filled) Color(0xFF1A1A1A) else PaperInk
    Box(
        Modifier
            .defaultMinSize(minHeight = 48.dp)                       // 48dp touch target
            .clickable(enabled = enabled, onClick = onClick)
            .then(Modifier.background2(bg))
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = if (enabled) fg else fg.copy(alpha = 0.7f), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            if (done) { Spacer(Modifier.width(6.dp)); AppIcon(IconKind.Check, size = 16.dp, tint = fg) }
        }
    }
}

@Composable
private fun SpeakButton(description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).semantics { contentDescription = description }.clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { AppIcon(IconKind.Speaker, size = 28.dp, tint = PaperInk, fill = Ink.Accent) }
}

private fun Modifier.background2(c: Color): Modifier =
    this.then(Modifier.background(c, RoundedCornerShape(10.dp)).border(1.5.dp, PaperInk, RoundedCornerShape(10.dp)))
