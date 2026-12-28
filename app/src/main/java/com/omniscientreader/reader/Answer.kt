package com.omniscientreader.reader

import com.omniscientreader.data.dictionary.LookupResult

/** What the answer card shows. [hard] comes hardest first; [easy] keeps reading order; [unknown] are names or misreadings. */
data class Answer(val sentence: String, val hard: List<LookupResult.Found>, val easy: List<LookupResult.Found>, val unknown: List<String>) {
    val isEmpty get() = hard.isEmpty() && easy.isEmpty() && unknown.isEmpty() && sentence.isEmpty()
}

object WordPicker {
    fun pick(words: List<CleanWord>, lookup: (String) -> LookupResult): Answer {
        val found = LinkedHashMap<String, LookupResult.Found>()
        val unknown = LinkedHashSet<String>()
        for (w in words) {
            if (CommonWords.isGrammar(w.key)) continue
            val r = lookup(w.key)
            if (r is LookupResult.Found) found.putIfAbsent(r.entry.lemma, r)
            else if (w.key !in CommonWords.easy) unknown += w.text        // "something" has no entry, but it is no name
        }
        val (easy, hard) = found.values.partition { isEasy(it.entry.lemma) || isEasy(it.typed) }
        return Answer(words.joinToString(" ") { it.text }, hard.sortedByDescending { difficulty(it) }, easy, unknown.toList())
    }

    private fun isEasy(w: String) = w in CommonWords.easy || w.endsWith("s") && w.dropLast(1) in CommonWords.easy

    /** Rare words first, and longer ones before shorter ones that are equally rare. */
    private fun difficulty(f: LookupResult.Found) = f.entry.lemma.length * 0.5f - f.entry.freq.coerceAtMost(12)
}

/** Where the answer card goes: whichever side of the box has more room, so it does not cover the text. */
data class CardSpot(val below: Boolean, val maxHeight: Int) {
    companion object {
        fun beside(boxTop: Int, boxBottom: Int, screenH: Int, inset: Int, gap: Int, minHeight: Int): CardSpot {
            val above = boxTop - gap - inset
            val under = screenH - inset - boxBottom - gap
            val below = under >= above
            // With a box that fills the screen there is no free side, so the card has to overlap a little.
            return CardSpot(below, maxOf(above, under, minHeight).coerceAtMost(screenH - 2 * inset))
        }
    }
}

/** Single-word reading: the reader taps a word instead of drawing a box. */
object TapMath {
    fun region(x: Int, y: Int, halfW: Int, halfH: Int, frameW: Int, frameH: Int) = PxBox(
        (x - halfW).coerceIn(0, frameW - 1), (y - halfH).coerceIn(0, frameH - 1),
        (x + halfW).coerceIn(1, frameW), (y + halfH).coerceIn(1, frameH))

    /** The word under the finger, or the closest one within [reach] pixels. */
    fun nearest(words: List<CleanWord>, x: Int, y: Int, reach: Int): CleanWord? = words
        .map { it to maxOf(it.box.left - x, x - it.box.right, it.box.top - y, y - it.box.bottom, 0) }
        .filter { it.second <= reach }.minByOrNull { it.second }?.first
}
