package com.omniscientreader.data.dictionary

/** [freq] is how common the word is (WordNet sense-tag count); 0 for words WordNet has never seen tagged. */
data class DictEntry(val lemma: String, val partOfSpeech: String, val meaning: String, val example: String?, val freq: Int = 0)

/** Where meanings come from. The app uses SQLite; unit tests use an in-memory fake. */
interface DictionarySource {
    fun irregular(form: String): String?
    fun entry(lemma: String): DictEntry?
}

sealed interface LookupResult {
    /** [typed] is the cleaned word the reader selected; [entry].lemma may differ ("running" -> run). */
    data class Found(val entry: DictEntry, val typed: String) : LookupResult
    data class NotFound(val word: String) : LookupResult
    data object Empty : LookupResult
    data object TooLong : LookupResult
}

class LookupEngine(private val source: DictionarySource) {
    private companion object { const val BASE_FORM_PREFERENCE = 8 }

    /** "“Luminous,”" -> luminous; "Fog's" -> fog. Leaves only letters and inner apostrophes or hyphens. */
    fun clean(raw: String): String =
        raw.replace('\u2019', '\'').trim()
            .replace(Regex("^[^A-Za-z]+|[^A-Za-z]+$"), "")
            .replace(Regex("'s$", RegexOption.IGNORE_CASE), "")
            .lowercase()

    fun lookup(raw: String): LookupResult {
        val trimmed = raw.trim()
        if (trimmed.length > 60) return LookupResult.TooLong
        val word = clean(raw)
        if (word.isEmpty()) return LookupResult.Empty
        // Several words selected: ask for one (punctuation around a single word is fine).
        if (Regex("\\s").containsMatchIn(trimmed) && !Regex("""[\W\d_]*[A-Za-z'\u2019-]+[\W\d_]*""").matches(trimmed)) {
            return LookupResult.TooLong
        }
        // "stopped" is an adjective in WordNet, but a reader who selects it almost always means "stop".
        // So when the word and its base form both exist, take the base if it is far more common.
        val exact = source.entry(word)
        // Irregular forms come first ("told" -> tell). The ending rules can offer oddities before the real word
        // ("graves" -> graf before grave, "passed" -> pas before pass), so a form WordNet has seen in use wins.
        val base = source.irregular(word)?.takeIf { it != word }?.let { source.entry(it) }
            ?: Morphy.candidates(word).filter { it != word }.mapNotNull { source.entry(it) }.let { f -> f.firstOrNull { it.freq > 0 } ?: f.firstOrNull() }
        val chosen = when {
            exact == null -> base
            base == null -> exact
            exact.freq == 0 || base.freq >= BASE_FORM_PREFERENCE * exact.freq -> base
            else -> exact
        }
        if (chosen != null) return LookupResult.Found(chosen, word)
        return LookupResult.NotFound(word)
    }
}
