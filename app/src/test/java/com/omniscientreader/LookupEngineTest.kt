package com.omniscientreader

import com.omniscientreader.data.dictionary.DictEntry
import com.omniscientreader.data.dictionary.DictionarySource
import com.omniscientreader.data.dictionary.LookupEngine
import com.omniscientreader.data.dictionary.LookupResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mirrors the seed dictionary's words and irregular forms (tools/build_seed_dictionary.py). */
/** [usage] gives some words a commonness score (0 when not listed); words listed there exist even if not in the base list. */
private class FakeDictionary(private val usage: Map<String, Int> = emptyMap()) : DictionarySource {
    private val lemmas = ("luminous ephemeral resilient candid fog ancient swallow lantern guide mist forest fade follow hope hop stop " +
        "study try cry city box church baby wolf knife mouse child man woman happy big good bad fast run go be have make read " +
        "whisper walk shine dream love quiet mystery brave tree").split(" ").toSet()
    private val irregular = mapOf("ran" to "run", "went" to "go", "was" to "be", "mice" to "mouse", "children" to "child",
        "men" to "man", "women" to "woman", "better" to "good", "worse" to "bad", "knives" to "knife", "wolves" to "wolf", "shone" to "shine")
    override fun irregular(form: String) = irregular[form]
    override fun entry(lemma: String) =
        if (lemma in lemmas || lemma in usage) DictEntry(lemma, "noun", "meaning of $lemma", null, usage[lemma] ?: 0) else null
}

class LookupEngineTest {
    private val engine = LookupEngine(FakeDictionary())

    private fun lemmaOf(raw: String): String? = (engine.lookup(raw) as? LookupResult.Found)?.entry?.lemma

    @Test fun inflectedWordsFindTheirBaseForm() {
        val cases = mapOf(
            "running" to "run", "ran" to "run", "went" to "go", "was" to "be", "guides" to "guide", "guided" to "guide",
            "guiding" to "guide", "faded" to "fade", "fading" to "fade", "followed" to "follow", "hoping" to "hope",
            "hoped" to "hope", "hopped" to "hop", "hopping" to "hop", "stopped" to "stop", "studies" to "study",
            "studied" to "study", "tried" to "try", "cried" to "cry", "cities" to "city", "boxes" to "box",
            "churches" to "church", "babies" to "baby", "wolves" to "wolf", "knives" to "knife", "mice" to "mouse",
            "children" to "child", "men" to "man", "women" to "woman", "happier" to "happy", "happiest" to "happy",
            "faster" to "fast", "bigger" to "big", "better" to "good", "worse" to "bad", "whispered" to "whisper",
            "shone" to "shine", "dreams" to "dream", "quietly" to "quiet", "swallowed" to "swallow", "mysteries" to "mystery",
        )
        for ((typed, lemma) in cases) assertEquals("typed '$typed'", lemma, lemmaOf(typed))
    }

    @Test fun punctuationCaseAndPossessivesAreIgnored() {
        assertEquals("luminous", lemmaOf("Luminous"))
        assertEquals("luminous", lemmaOf("“Luminous,”"))
        assertEquals("fog", lemmaOf("(fog)"))
        assertEquals("fog", lemmaOf("Fog's"))
        assertEquals("fog", lemmaOf("fog\u2019s"))
        assertEquals("tree", lemmaOf("  TREE!  "))
    }

    @Test fun unknownWordsReportNotFoundWithTheCleanedWord() {
        assertEquals(LookupResult.NotFound("zxqvk"), engine.lookup("Zxqvk."))
    }

    @Test fun emptyAndPunctuationOnlySelectionsAreEmpty() {
        assertEquals(LookupResult.Empty, engine.lookup(""))
        assertEquals(LookupResult.Empty, engine.lookup("   "))
        assertEquals(LookupResult.Empty, engine.lookup("...!"))
        assertEquals(LookupResult.Empty, engine.lookup("1234"))
    }

    @Test fun sentencesAndVeryLongSelectionsAskForOneWord() {
        assertEquals(LookupResult.TooLong, engine.lookup("two words here"))
        assertEquals(LookupResult.TooLong, engine.lookup("x".repeat(80)))
    }

    @Test fun foundResultKeepsWhatTheReaderSelected() {
        val r = engine.lookup("Running") as LookupResult.Found
        assertEquals("running", r.typed)
        assertEquals("run", r.entry.lemma)
        assertTrue(r.entry.meaning.isNotBlank())
    }

    // A word that is also its own dictionary entry: take the base form only when it is much more common.
    private fun withUsage(vararg u: Pair<String, Int>) = LookupEngine(FakeDictionary(mapOf(*u)))
    private fun LookupEngine.lemma(raw: String) = (lookup(raw) as? LookupResult.Found)?.entry?.lemma

    @Test fun baseFormWinsWhenTheInflectedWordIsRarelyUsed() {
        val e = withUsage("stopped" to 0, "stop" to 14)
        assertEquals("stop", e.lemma("stopped"))
    }

    @Test fun baseFormWinsWhenItIsAtLeastEightTimesMoreCommon() {
        val e = withUsage("running" to 4, "run" to 36)
        assertEquals("run", e.lemma("running"))
        assertEquals("run", withUsage("running" to 1, "run" to 8).lemma("running"))       // exactly 8x
    }

    @Test fun theWordItselfWinsWhenItIsReasonablyCommon() {
        assertEquals("building", withUsage("building" to 3, "build" to 5).lemma("building"))
        assertEquals("morning", withUsage("morning" to 2, "morn" to 0).lemma("morning"))
        assertEquals("evening", withUsage("evening" to 1, "even" to 7).lemma("evening"))   // just under 8x
    }

    @Test fun irregularFormsFollowTheSameRule() {
        // "ran" is irregular for "run"; here "ran" is also an entry of its own with some usage.
        assertEquals("run", withUsage("ran" to 0, "run" to 36).lemma("ran"))
    }

    /** The ending rules reach "graf" before "grave" and "pas" before "pass"; no reader means those. */
    @Test fun aWordInUseBeatsAnOddityWithTheSameEnding() {
        val e = LookupEngine(FakeDictionary(mapOf("graf" to 0, "grave" to 4, "pas" to 0, "pass" to 26)))
        fun of(w: String) = (e.lookup(w) as LookupResult.Found).entry.lemma
        assertEquals("grave", of("graves")); assertEquals("pass", of("passed")); assertEquals("wolf", of("wolves"))
    }
}
