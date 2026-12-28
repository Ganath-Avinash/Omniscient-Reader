package com.omniscientreader

import com.omniscientreader.data.dictionary.DictEntry
import com.omniscientreader.data.dictionary.DictionarySource
import com.omniscientreader.data.dictionary.LookupEngine
import com.omniscientreader.data.settings.RecentSearches
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A tiny dictionary that behaves like the real one: sorted words, commonest first when suggesting. */
private class SearchFake : DictionarySource {
    private val rows = listOf(
        DictEntry("run", "verb", "move fast", "She runs daily", 36), DictEntry("run", "noun", "an act of running", null, 36),
        DictEntry("rune", "noun", "an old letter", null, 1), DictEntry("runway", "noun", "a strip for planes", null, 0),
        DictEntry("rung", "noun", "a ladder step", null, 0), DictEntry("lantern", "noun", "a lamp", "The lantern glowed", 2),
    )
    override fun irregular(form: String): String? = null
    override fun entry(lemma: String) = rows.firstOrNull { it.lemma == lemma }
    override fun entries(lemma: String) = rows.filter { it.lemma == lemma }
    override fun suggest(prefix: String, limit: Int) =
        rows.filter { it.lemma.startsWith(prefix) }.groupBy { it.lemma }.entries
            .sortedWith(compareByDescending<Map.Entry<String, List<DictEntry>>> { e -> e.value.maxOf { it.freq } }.thenBy { it.key })
            .map { it.key }.take(limit)
}

class SearchTest {
    private val engine = LookupEngine(SearchFake())

    @Test fun suggestionsListCommonWordsFirst() = assertEquals(listOf("run", "rune", "rung", "runway"), engine.suggestions("run"))
    @Test fun suggestionsRespectTheLimit() = assertEquals(2, engine.suggestions("run", limit = 2).size)
    @Test fun suggestionsIgnoreCaseSpacesAndJunk() = assertEquals(engine.suggestions("run"), engine.suggestions("  RUN! "))
    @Test fun nothingTypedMeansNoSuggestions() { assertTrue(engine.suggestions("").isEmpty()); assertTrue(engine.suggestions("  1 ").isEmpty()) }

    @Test fun otherSensesAreTheOtherPartsOfSpeech() {
        val run = engine.otherSenses(DictEntry("run", "verb", "", null))
        assertEquals(listOf("noun"), run.map { it.partOfSpeech })
        assertTrue(engine.otherSenses(DictEntry("lantern", "noun", "", null)).isEmpty())
    }

    @Test fun didYouMeanShortensTheWordUntilSomethingMatches() {
        assertEquals(listOf("lantern"), engine.didYouMean("lanterm"))   // "lanter" -> lantern
        assertTrue(engine.didYouMean("zzzz").isEmpty())
    }

    @Test fun recentSearchesPutTheNewestFirstWithoutRepeats() {
        var r = emptyList<String>()
        for (w in listOf("gloom", "lantern", "Gloom ")) r = RecentSearches.add(r, w)
        assertEquals(listOf("gloom", "lantern"), r)
    }

    @Test fun recentSearchesKeepOnlyTheLatestEight() {
        var r = emptyList<String>()
        for (i in 1..12) r = RecentSearches.add(r, "word${'a' + i}")
        assertEquals(RecentSearches.MAX, r.size)
        assertEquals("word${'a' + 12}", r.first())
    }

    @Test fun blankSearchesAreNotRemembered() = assertTrue(RecentSearches.add(emptyList(), "   ").isEmpty())

    @Test fun recentSearchesSurviveSavingAndLoading() {
        val r = listOf("mother-in-law", "o'clock", "gloom")
        assertEquals(r, RecentSearches.parse(RecentSearches.serialize(r)))
        assertTrue(RecentSearches.parse(null).isEmpty())
        assertTrue(RecentSearches.parse("").isEmpty())
    }
}
