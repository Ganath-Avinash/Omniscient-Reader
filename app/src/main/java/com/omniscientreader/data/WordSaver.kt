package com.omniscientreader.data

import com.omniscientreader.data.db.Sighting
import com.omniscientreader.data.db.Word
import com.omniscientreader.data.db.WordDao
import com.omniscientreader.data.dictionary.DictEntry
import com.omniscientreader.data.progress.ProgressRepository
import com.omniscientreader.data.progress.Reward
import com.omniscientreader.data.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** The one way a word gets saved, shared by the Look up popup and Panel Reader so both give the same XP, coins and streak. */
class WordSaver(private val dao: WordDao, private val progress: ProgressRepository, private val settings: SettingsRepository) {
    /**
     * Returns the reward for a brand-new saved word, otherwise null.
     * Re-saving does not count, and neither does "I know this" (that is not learning it).
     */
    suspend fun save(entry: DictEntry, sentence: String, source: String?, known: Boolean): Reward? {
        val existing = dao.byLemma(entry.lemma)
        if (existing != null) {
            if (known && !existing.known) dao.markKnown(existing.id)
            return null
        }
        val now = System.currentTimeMillis()
        val id = dao.insert(Word(lemma = entry.lemma, partOfSpeech = entry.partOfSpeech, meaning = entry.meaning, savedAt = now, known = known))
        if (id <= 0) return null
        dao.insertSighting(Sighting(wordId = id, sentence = sentence, source = source, seenAt = now))
        return if (known) null else progress.recordNewWord(LocalDate.now(), settings.settings.first().dailyGoal)
    }
}
