package com.omniscientreader.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WordDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(word: Word): Long
    @Query("SELECT * FROM word WHERE lemma = :lemma LIMIT 1") suspend fun byLemma(lemma: String): Word?
    @Query("SELECT * FROM word ORDER BY savedAt DESC") fun observeAll(): Flow<List<Word>>
    @Query("SELECT * FROM word ORDER BY savedAt DESC LIMIT :n") fun observeRecent(n: Int): Flow<List<Word>>
    @Query("SELECT COUNT(*) FROM word") fun observeTotal(): Flow<Int>
    @Query("SELECT COUNT(*) FROM word WHERE savedAt >= :from AND savedAt < :to") fun observeCount(from: Long, to: Long): Flow<Int>
    @Query("UPDATE word SET known = 1 WHERE id = :id") suspend fun markKnown(id: Long)
    @Query("DELETE FROM word") suspend fun deleteAllWords()
    @Query("DELETE FROM sighting") suspend fun deleteAllSightings()
    @Insert suspend fun insertSighting(s: Sighting): Long
    @Query("SELECT * FROM sighting WHERE wordId = :wordId ORDER BY seenAt DESC") suspend fun sightings(wordId: Long): List<Sighting>
}

@Dao
interface DayLogDao {
    @Upsert suspend fun upsert(log: DayLog)
    @Query("DELETE FROM day_log") suspend fun deleteAll()
    @Query("SELECT * FROM day_log WHERE date = :date") suspend fun byDate(date: String): DayLog?
    @Query("SELECT * FROM day_log WHERE date >= :from AND date <= :to ORDER BY date") fun observeRange(from: String, to: String): Flow<List<DayLog>>
}

@Dao
interface WalletDao {
    @Upsert suspend fun upsert(w: Wallet)
    @Query("SELECT * FROM wallet WHERE id = 0") suspend fun get(): Wallet?
    @Query("SELECT * FROM wallet WHERE id = 0") fun observe(): Flow<Wallet?>
    @Query("DELETE FROM wallet") suspend fun deleteAll()
}

@Dao
interface UnlockDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(u: Unlock)
    @Query("SELECT itemId FROM unlock") fun observeIds(): Flow<List<String>>
    @Query("SELECT itemId FROM unlock") suspend fun ids(): List<String>
    @Query("DELETE FROM unlock") suspend fun deleteAll()
}

@Dao
interface StreakDao {
    @Upsert suspend fun upsert(state: StreakState)
    @Query("DELETE FROM streak_state") suspend fun deleteAll()
    @Query("SELECT * FROM streak_state WHERE id = 0") fun observe(): Flow<StreakState?>
    @Query("SELECT * FROM streak_state WHERE id = 0") suspend fun get(): StreakState?
}
