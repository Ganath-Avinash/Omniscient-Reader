package com.omniscientreader.reader

/**
 * The recogniser sometimes returns one printed row as two lines, for example when part of it is in italics, and the
 * second half then turns up at the end of the sentence. This puts such halves back together, left to right.
 * Lines further apart than a word space stay separate, so speech bubbles side by side are never mixed.
 */
object TextRows {
    fun join(lines: List<List<RawWord>>): List<List<RawWord>> {
        val rows = lines.filter { it.isNotEmpty() }.toMutableList()
        var i = 0
        while (i < rows.size) {
            val j = (i + 1 until rows.size).firstOrNull { sameRow(rows[i], rows[it]) }
            if (j == null) i++
            else rows[i] = (rows[i] + rows.removeAt(j)).sortedBy { it.box.left }     // look again: a row can be in three pieces
        }
        return rows
    }

    private fun sameRow(a: List<RawWord>, b: List<RawWord>): Boolean {
        val p = around(a); val q = around(b)
        val height = minOf(p.height, q.height)
        val shared = minOf(p.bottom, q.bottom) - maxOf(p.top, q.top)
        val gap = maxOf(p.left, q.left) - minOf(p.right, q.right)
        return height > 0 && shared >= 0.6f * height && gap >= -0.3f * height && gap <= height
    }

    private fun around(words: List<RawWord>) =
        PxBox(words.minOf { it.box.left }, words.minOf { it.box.top }, words.maxOf { it.box.right }, words.maxOf { it.box.bottom })
}
