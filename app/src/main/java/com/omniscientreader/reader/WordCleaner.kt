package com.omniscientreader.reader

/** One piece of text as the recogniser returned it, with where it was in the captured frame. */
data class RawWord(val text: String, val box: PxBox)

/** A word after clean-up. [text] is what to show, [key] is its lower-case form for lookups, [known] is false for names and misreadings. */
data class CleanWord(val text: String, val key: String, val box: PxBox, val known: Boolean)

/** Words that are never worth a meaning card, and easy words that stay folded away until the reader asks for them. */
object CommonWords {
    private fun words(s: String) = s.trim().split(Regex("\\s+")).toHashSet()

    /** Grammar words. The dictionary has no entry for most of them, or an absurd one ("am" is americium, "at" is astatine). */
    val grammar: Set<String> = words("""
        a an the i me my mine myself you your yours yourself he him his himself she her hers herself it its itself we us our ours
        ourselves they them their theirs themselves this that these those who whom whose which what where when why how
        am is are was were be been being do does did done have has had having will would shall should can could may might must
        and or but nor so if then than as at by for from in into of off on onto out over to up with without about after before
        because until since while though although not no yes oh ok okay ah uh um hm hmm ha haha hey hi huh eh aw ow
        there here too very just also only even else any some all both each either neither such own whoever whatever
        let ought cannot am't gonna wanna gotta mr mrs ms dr vs
    """)

    /** Everyday words most readers know. They keep their meanings, but hidden under "easy words". */
    val easy: Set<String> = words("""
        again against ago ahead air alive almost alone along already always angry animal answer anyone anything area arm around ask away
        baby back bad bag ball bed beef begin behind believe below best better between big bird bit black blood blue boat body book
        bottom boy bread break bring brother build burn business busy buy call car care careful carry cat catch chair change child choose
        city clean clear close clothes cold color come cook cool corner could country cow crazy cry cut dad dark daughter day dead deal
        dear death die different dinner dirty dog door down draw dream dress drink drive drop dry during ear early earth easy eat egg
        eight end enough enter escape evening ever every everyone everything example eye face fact fall family far fast father feel few
        fight find fine finger finish fire first fish five floor fly follow food foot forget four free friend full fun funny game get
        girl give glad glass go god gold good great green ground group grow guess guy hair half hand happen happy hard hat hate head hear
        heart heavy hello help high hill hit hold hole home hope horse hot hour house however human hundred hungry hurry hurt husband ice
        idea important inside interested job join joke jump keep kid kill kind king kitchen know lady land large last late laugh lead learn
        leave left leg less letter lie life light like line listen little live long look lose lost lot love low lunch make man many
        matter maybe mean meat meet men middle mind minute miss mistake mom moment money month moon more morning most mother mountain mouth
        move much music name near need never new news next nice night nine nobody noise nose nothing now number old once one open orange
        other outside page pain paper parent part party pass past pay people perhaps person phone picture piece pink place plan plant play
        please point poor pull push put queen question quick quiet quite rain reach read ready real really red remember rest rice rich
        ride right ring river road rock room round run sad safe same save say school sea second secret see seem sell send serious seven
        shoe shop short shout show shut sick side sing sister sit six sky sleep slow small smart smell smile snow somebody someone
        something sometimes son song soon sorry sound soup speak stand star start stay steak step still stop story street strong student
        study stupid sun sure surprise swim table take talk tall teach teacher tell ten test thank thanks thing think thirty thousand
        three through throw tie time tired today together tomorrow tonight touch town train tree trouble true trust truth try turn
        twelve twenty two under understand use voice wait wake walk wall want war warm wash watch water way weak wear weather week
        welcome well wet white whole wife win wind window wish woman women wonder wood word work world worry write wrong year yellow
        yesterday yet young pasta anyway anywhere everywhere nowhere hello goodbye bye stuff become used thought heard changed built visit
    """)

    // An apostrophe is a tiny mark in comic lettering and often goes missing. "cant" and "wont" are in the dictionary, but
    // nobody means those. Forms that are everyday words ("its", "well", "ill", "shell") are left alone.
    private val lostApostrophe = mapOf("dont" to "don't", "doesnt" to "doesn't", "didnt" to "didn't", "cant" to "can't", "isnt" to "isn't",
        "arent" to "aren't", "wasnt" to "wasn't", "werent" to "weren't", "wouldnt" to "wouldn't", "couldnt" to "couldn't",
        "shouldnt" to "shouldn't", "hasnt" to "hasn't", "havent" to "haven't", "hadnt" to "hadn't", "wont" to "won't", "aint" to "ain't",
        "shes" to "she's", "hes" to "he's", "im" to "i'm", "ive" to "i've", "youre" to "you're", "youve" to "you've", "youll" to "you'll", "theyre" to "they're",
        "theyll" to "they'll", "thats" to "that's", "theres" to "there's", "whats" to "what's", "itll" to "it'll", "itd" to "it'd")

    fun restoreApostrophe(key: String): String? = lostApostrophe[key]

    fun isGrammar(key: String): Boolean {
        if (key in grammar) return true
        val at = key.indexOf('\'')
        if (at <= 0) return false
        val stem = key.substring(0, at); val tail = key.substring(at)
        return key.endsWith("n't") || (tail in setOf("'re", "'ve", "'ll", "'d", "'m", "'s") && stem in grammar)
    }
}

/**
 * Turns raw recogniser output into words worth looking up: joins words split across lines, splits words that ran
 * together, fixes digits and symbols read in place of letters, and drops specks of artwork read as text.
 * [inDictionary] must accept lower-case words, including inflected ones. No Android classes, so it is unit tested.
 */
class WordCleaner(private val inDictionary: (String) -> Boolean) {
    private val cache = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    fun known(key: String): Boolean = when {
        key.length == 1 -> key == "a" || key == "i"
        CommonWords.isGrammar(key) || key in CommonWords.easy -> true
        key.length == 2 -> false               // WordNet is full of two-letter symbols that would let noise through
        else -> cache.getOrPut(key) { inDictionary(key) }
    }

    fun clean(lines: List<List<RawWord>>): List<CleanWord> {
        val flat = lines.flatMap { line -> line.mapIndexed { i, w -> w.copy(text = straighten(w.text)) to (i == line.lastIndex) } }
        val out = ArrayList<CleanWord>()
        var i = 0
        while (i < flat.size) {
            val (word, endsLine) = flat[i]
            val next = flat.getOrNull(i + 1)?.first
            if (endsLine && next != null && BROKEN.containsMatchIn(word.text)) {
                val joined = trim(word.text).trimEnd('-') + trim(next.text)
                if (known(joined.lowercase())) { out += CleanWord(joined, joined.lowercase(), word.box, true); i += 2; continue }
            }
            val whole = trim(word.text)
            if ('-' in whole && known(whole.lowercase())) out += CleanWord(whole, whole.lowercase(), word.box, true)
            else word.text.split(BREAKS).forEach { out += fix(it, word.box) }
            i++
        }
        return out
    }

    private fun fix(part: String, box: PxBox): List<CleanWord> {
        fun word(text: String, known: Boolean = true) = CleanWord(text, text.lowercase(), box, known)
        val text = trim(part)
        val key = text.lowercase()
        // Before anything else, or "5WEAR" would lose its 5 and pass as "wear". "N0THING", "TH!S", a lone "|" for "I". A plain number has no letters to repair, except 1, which is nearly always "I" on its own.
        val bare = part.trim('"', '\'', '.', ',', '?', '!', ':', ';', '(', ')', '[', ']', '*', '~')
        if (bare == "1" || bare == "|" || bare == "l") return listOf(word("I"))
        if (bare.any { it.isLetter() } && bare.any { it in LOOKALIKES }) for (one in "IL") {
            val repaired = bare.map { if (it in "1|!") one else LOOKALIKES[it] ?: it }.joinToString("")
            if (known(repaired.lowercase())) return listOf(word(repaired))
        }
        // Before the dictionary check, or "CANT" would be explained as "cant".
        CommonWords.restoreApostrophe(key)?.let { return listOf(word(if (text == text.uppercase()) it.uppercase() else it)) }
        if (key.isNotEmpty() && known(key)) return listOf(word(text))

        if (key.none { it.isLetter() }) return emptyList()

        // "NOOOO", "WHAAAT"
        for (keep in listOf("$1$1", "$1")) {
            val shorter = text.replace(STRETCHED, keep)
            if (shorter != text && known(shorter.lowercase())) return listOf(word(shorter))
        }
        // A closing bracket is read as a J stuck to the last word.
        if (key.length >= 4 && key.endsWith("j") && known(key.dropLast(1))) return listOf(word(text.dropLast(1)))
        // Too short for the general split, which would also cut names such as MEI and AMI in two.
        if (key in I_STUCK_ON) return listOf(word(text.dropLast(1)), word(text.takeLast(1)))
        split(text)?.let { parts -> return parts.map { word(it) } }
        return if (key.length <= 2) emptyList() else listOf(word(text, known = false))
    }

    /**
     * "OFTHE" -> OF, THE. One side must be an everyday word, and an uncommon side needs four letters or more,
     * so that names such as SANGAH are left whole.
     */
    private fun split(text: String, depth: Int = 0): List<String>? {
        if (text.length < 4 || !text.all { it.isLetter() }) return null
        fun common(s: String) = s.lowercase().let { if (it.length <= 2) it in JOINERS else it in CommonWords.grammar || it in CommonWords.easy }
        fun fits(s: String) = common(s) || s.length >= 4 && known(s.lowercase())
        val cuts = (1 until text.length).map { text.substring(0, it) to text.substring(it) }
        cuts.filter { (a, b) -> fits(a) && fits(b) && (common(a) || common(b)) }
            .maxByOrNull { (a, b) -> maxOf(a.length, b.length) }?.let { return listOf(it.first, it.second) }
        if (depth > 0 || text.length < 7) return null
        return cuts.filter { (a, _) -> a.length > 1 && common(a) }.sortedByDescending { it.first.length }
            .firstNotNullOfOrNull { (a, b) -> split(b, 1)?.takeIf { p -> p.all { it.length > 1 } }?.let { listOf(a) + it } }
    }

    private fun straighten(s: String) = s.map { if (it in "\u2019\u2018`\u00B4") '\'' else if (it in "\u2010\u2011\u2013\u2014") '-' else it }.joinToString("")
    private fun trim(s: String) = s.replace(EDGES, "")

    private companion object {
        /** The only short words allowed when splitting: "ah" or "ha" would cut names in half. */
        val JOINERS = setOf("i", "of", "to", "in", "is", "it", "be", "we", "he", "my", "me", "us", "up", "on", "or", "so", "no", "do", "go", "at", "as", "by", "if", "an", "am")
        val I_STUCK_ON = setOf("ifi", "asi", "doi")
        val EDGES = Regex("^[^A-Za-z]+|[^A-Za-z]+$")
        val BROKEN = Regex("[A-Za-z]-$")
        val BREAKS = Regex("[-/\u2026]+|\\.{2,}|[,.!?;:\"]+(?=[A-Za-z]{2})")
        val STRETCHED = Regex("([A-Za-z])\\1{2,}")
        val LOOKALIKES = mapOf('0' to 'O', '1' to 'I', '|' to 'I', '!' to 'I', '5' to 'S', '$' to 'S', '8' to 'B', '6' to 'G', '\u20AC' to 'E')
    }
}

/** How sure we are about a reading: letters in real words count for it, letters in unknown words against it. */
object ReadScore {
    fun of(words: List<CleanWord>): Float = words.sumOf { (if (it.known) it.key.length.toDouble() else -0.5 * it.key.length) }.toFloat()
    /** Good enough to skip a second attempt. */
    fun isClean(words: List<CleanWord>): Boolean {
        val all = words.sumOf { it.key.length }
        return all > 0 && words.filter { it.known }.sumOf { it.key.length } >= 0.9 * all
    }
}
