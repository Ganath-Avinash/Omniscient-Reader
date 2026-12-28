package com.omniscientreader.debug

/** Compares what was read with the answer key. Order matters, so a word only counts in its right place. */
object ReadingScore {
    fun words(s: String): List<String> = Regex("[A-Za-z']+").findAll(s.uppercase()).map { it.value.trim('\'') }.filter { it.isNotEmpty() }.toList()

    /** How many of [expected] appear in [read], in order (longest common subsequence). */
    fun correct(expected: List<String>, read: List<String>): Int {
        val best = Array(expected.size + 1) { IntArray(read.size + 1) }
        for (i in expected.indices) for (j in read.indices)
            best[i + 1][j + 1] = if (expected[i] == read[j]) best[i][j] + 1 else maxOf(best[i][j + 1], best[i + 1][j])
        return best[expected.size][read.size]
    }
}
