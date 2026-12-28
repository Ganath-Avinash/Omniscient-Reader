package com.omniscientreader

import com.omniscientreader.data.dictionary.DictEntry
import com.omniscientreader.data.dictionary.LookupResult
import com.omniscientreader.reader.*
import org.junit.Assert.*
import org.junit.Test

class PanelWordsTest {
    private val dict = setOf("constellation", "constellations", "slaughtered", "arduous", "singularity", "dionysus", "swear", "hunter", "grade",
        "sang", "decadent", "smirk", "underworld", "self-made", "military", "gist", "soul", "souls", "dishes")
    private val cleaner = WordCleaner { it in dict }
    private fun box(i: Int = 0) = PxBox(i * 100, 0, i * 100 + 80, 40)
    private fun read(vararg lines: String) =
        cleaner.clean(lines.map { l -> l.split(" ").mapIndexed { i, t -> RawWord(t, box(i)) } }).map { it.text }

    @Test fun joinsAWordBrokenAcrossLines() = assertEquals(listOf("THE", "CONSTELLATIONS", "LOVE"), read("THE CONSTEL-", "LATIONS LOVE"))
    @Test fun aTrailingDashIsNotABrokenWord() = assertEquals(listOf("BUILT", "MUCH", "I'M", "NOT"), read("BUILT MUCH--", "I'M NOT"))
    @Test fun keepsRealHyphenatedWords() = assertEquals(listOf("SELF-MADE"), read("SELF-MADE"))
    @Test fun splitsHyphenatedParts() = assertEquals(listOf("SSS", "GRADE", "HUNTER"), read("SSS-GRADE HUNTER."))
    @Test fun dropsAStutter() = assertEquals(listOf("WHAT"), read("W-WHAT?!"))
    @Test fun splitsWordsThatRanTogether() {
        assertEquals(listOf("OF", "THE"), read("OFTHE"))
        assertEquals(listOf("THE", "UNDERWORLD"), read("THEUNDERWORLD"))
        assertEquals(listOf("OUT", "OF", "THE"), read("OUTOFTHE"))
    }
    @Test fun leavesNamesWhole() = assertEquals(listOf("SANGAH", "DOKJA", "JUNGHYEOK"), read("SANGAH DOKJA JUNGHYEOK"))
    @Test fun repairsLookalikes() {
        assertEquals(listOf("NOTHING"), read("N0THING"))
        assertEquals(listOf("THIS", "SOUL"), read("TH!S S0UL"))
        assertEquals(listOf("I", "SWEAR"), read("| 5WEAR"))
    }
    @Test fun keepsAndRestoresApostrophes() {
        assertEquals(listOf("DON'T", "I'M", "SHE'S"), read("DON\u2019T IM SHE'S"))
        assertEquals(listOf("DON'T"), read("DONT"))
    }
    @Test fun dropsNoiseAndPlainNumbers() = assertEquals(listOf("GIST"), read("~~ .. 12 X qk GIST ;"))
    @Test fun shortensStretchedWords() = assertEquals(listOf("NO"), read("NOOOOO!!"))
    @Test fun punctuationBetweenWordsSeparatesThem() = assertEquals(listOf("SOUL", "NO"), read("SOUL...NO."))
    @Test fun nothingInNothingOut() { assertTrue(read("").isEmpty()); assertTrue(cleaner.clean(emptyList()).isEmpty()) }

    @Test fun hardWordsComeFirstAndEasyOnesAreSetAside() {
        val freq = mapOf("arduous" to 1, "military" to 4, "king" to 3, "soul" to 4)
        val words = cleaner.clean(listOf("THE KING SOUL MILITARY ARDUOUS DOKJA ARDUOUS".split(" ").map { RawWord(it, box()) }))
        val a = WordPicker.pick(words) { k -> freq[k]?.let { LookupResult.Found(DictEntry(k, "noun", "m", null, it), k) } ?: LookupResult.NotFound(k) }
        assertEquals(listOf("arduous", "military", "soul"), a.hard.map { it.entry.lemma })
        assertEquals(listOf("king"), a.easy.map { it.entry.lemma })
        assertEquals(listOf("DOKJA"), a.unknown)
        assertEquals("THE KING SOUL MILITARY ARDUOUS DOKJA ARDUOUS", a.sentence)
    }
    @Test fun everydayWordsWithoutAnEntryAreNotCalledNames() {
        val a = WordPicker.pick(cleaner.clean(listOf(listOf(RawWord("SOMETHING", box()), RawWord("YEARS", box()))))) { k ->
            if (k == "years") LookupResult.Found(DictEntry(k, "noun", "m", null, 2), k) else LookupResult.NotFound(k) }
        assertTrue(a.unknown.isEmpty() && a.hard.isEmpty()); assertEquals(1, a.easy.size)
    }
    @Test fun grammarWordsAreNeverLookedUp() {
        val words = cleaner.clean(listOf("I AM AT IT DON'T".split(" ").map { RawWord(it, box()) }))
        val a = WordPicker.pick(words) { error("looked up $it") }
        assertTrue(a.hard.isEmpty() && a.easy.isEmpty() && a.unknown.isEmpty())
    }
    @Test fun aReadingWithMoreRealWordsScoresHigher() {
        val good = cleaner.clean(listOf(listOf(RawWord("DECADENT", box()), RawWord("SOUL", box()))))
        val bad = cleaner.clean(listOf(listOf(RawWord("DECXDENT", box()), RawWord("SOUL", box()))))
        assertTrue(ReadScore.of(good) > ReadScore.of(bad))
        assertTrue(ReadScore.isClean(good)); assertFalse(ReadScore.isClean(bad)); assertFalse(ReadScore.isClean(emptyList()))
    }

    @Test fun cardSitsOnTheRoomierSideAndNeverCoversTheBox() {
        val top = CardSpot.beside(200, 500, 2400, 100, 20, 600)
        assertTrue(top.below); assertTrue(500 + 20 + top.maxHeight <= 2300)
        val low = CardSpot.beside(1800, 2200, 2400, 100, 20, 600)
        assertFalse(low.below); assertTrue(1800 - 20 - low.maxHeight >= 100)
    }
    @Test fun cardKeepsAUsableHeightWhenTheBoxFillsTheScreen() {
        assertEquals(600, CardSpot.beside(0, 2400, 2400, 100, 20, 600).maxHeight)
        assertEquals(500, CardSpot.beside(0, 700, 700, 100, 20, 600).maxHeight)      // phone on its side
    }
    @Test fun tapFindsTheWordUnderTheFinger() {
        val words = cleaner.clean(listOf(listOf(RawWord("SOUL", box(0)), RawWord("SMIRK", box(1)))))
        assertEquals("SOUL", TapMath.nearest(words, 40, 20, 30)?.text)
        assertEquals("SMIRK", TapMath.nearest(words, 95, 20, 30)?.text)
        assertNull(TapMath.nearest(words, 900, 20, 30))
    }
    @Test fun tapRegionStaysInsideTheFrame() {
        val r = TapMath.region(5, 2395, 300, 200, 1080, 2400)
        assertEquals(PxBox(0, 2195, 305, 2400), r)
    }
}
