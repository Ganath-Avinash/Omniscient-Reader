package com.omniscientreader.data.dictionary

/**
 * Turns an inflected word into possible dictionary forms ("running" -> run, "studies" -> study,
 * "hoping" -> hope, "biggest" -> big). Irregular words (went, mice, better) are NOT handled here;
 * they come from the dictionary's `irregular` table. Twin of tools/morphy_prototype.py: keep in step.
 */
object Morphy {
    private const val VOWELS = "aeiou"

    /** Candidates in the order they should be tried. The word itself is always first. */
    fun candidates(w: String): List<String> {
        val out = LinkedHashSet<String>()
        fun add(x: String) { if (x.length >= 2) out.add(x) }

        // Rebuild the stem of a word whose ending was cut off: hopp -> hop, hop -> hope, walk -> walk.
        fun stems(b: String) {
            val n = b.length
            if (n >= 3 && b[n - 1] == b[n - 2] && b[n - 1] !in VOWELS) {          // hopping: undouble first
                add(b.dropLast(1)); add(b); add(b + "e")
            } else if (n >= 3 && b[n - 1] !in VOWELS + "wxy" && b[n - 2] in VOWELS && b[n - 3] !in VOWELS) {
                add(b + "e"); add(b)                                                 // hoping: silent e first
            } else {
                add(b); add(b + "e")
            }
        }

        add(w)
        if (w.endsWith("ing") && w.length > 4) stems(w.dropLast(3))
        if (w.endsWith("ied") && w.length > 4) add(w.dropLast(3) + "y")
        else if (w.endsWith("ed") && w.length > 3) stems(w.dropLast(2))
        if (w.endsWith("ies") && w.length > 4) add(w.dropLast(3) + "y")
        if (w.endsWith("ves") && w.length > 4) { add(w.dropLast(3) + "f"); add(w.dropLast(3) + "fe") }
        if (w.endsWith("men") && w.length > 4) add(w.dropLast(3) + "man")
        if (w.endsWith("es") && w.length > 3) { add(w.dropLast(2)); add(w.dropLast(1)) }
        else if (w.endsWith("s") && !w.endsWith("ss") && w.length > 3) add(w.dropLast(1))
        if (w.endsWith("ier") && w.length > 4) add(w.dropLast(3) + "y")
        if (w.endsWith("iest") && w.length > 5) add(w.dropLast(4) + "y")
        if (w.endsWith("er") && w.length > 3) stems(w.dropLast(2))
        if (w.endsWith("est") && w.length > 4) stems(w.dropLast(3))
        if (w.endsWith("ily") && w.length > 4) add(w.dropLast(3) + "y")
        if (w.endsWith("ly") && w.length > 3) add(w.dropLast(2))
        return out.toList()
    }
}
