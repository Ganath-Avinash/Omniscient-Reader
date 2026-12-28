package com.omniscientreader

import com.omniscientreader.debug.ReadingScore
import org.junit.Assert.assertEquals
import org.junit.Test

class ReadingScoreTest {
    private fun score(want: String, got: String) = ReadingScore.correct(ReadingScore.words(want), ReadingScore.words(got))
    @Test fun countsWordsInOrder() {
        assertEquals(4, score("THE KING IS HERE.", "the king is here"))
        assertEquals(3, score("THE KING IS HERE.", "THE KlNG IS HERE"))
        assertEquals(1, score("KING HERE", "HERE KING"))
        assertEquals(0, score("KING", ""))
    }
    @Test fun ignoresPunctuationAndNumbersButKeepsApostrophes() = assertEquals(listOf("DON'T", "GO", "PAGES"), ReadingScore.words("\"DON'T GO...\" 12 PAGES"))
}
