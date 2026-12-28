package com.omniscientreader.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A word the reader saved. [lemma] is the dictionary form ("running" is stored as "run"). */
@Entity(tableName = "word", indices = [Index(value = ["lemma"], unique = true)])
data class Word(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lemma: String,
    val partOfSpeech: String,
    val meaning: String,
    val savedAt: Long,            // epoch millis
    val known: Boolean = false,   // "I know this"
)

/** Where a word was met: the sentence and the app it was selected in. */
@Entity(tableName = "sighting", indices = [Index("wordId")])
data class Sighting(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wordId: Long,
    val sentence: String,
    val source: String?,          // package or app name, if known
    val seenAt: Long,
)

/** One row per local calendar day. [date] is ISO yyyy-MM-dd in the phone's local time zone. */
@Entity(tableName = "day_log")
data class DayLog(
    @PrimaryKey val date: String,
    val wordsCount: Int,
    val goal: Int,                // the goal that applied that day, so history stays true
)

/** Single row (id = 0): lifetime XP (sets the level), spendable coins, and the last level whose "level up" message was shown. */
@Entity(tableName = "wallet")
data class Wallet(
    @PrimaryKey val id: Int = 0,
    val xp: Int = 0,
    val coins: Int = 0,
    val seenLevel: Int = 1,
)

/** Something the reader bought (a guide or a paper style). Streak freezes are not stored here: they live in the streak row. */
@Entity(tableName = "unlock")
data class Unlock(
    @PrimaryKey val itemId: String,
    val unlockedAt: Long,
)

/** Single row (id = 0) holding the streak, as defined in the 7-day plan section 1. */
@Entity(tableName = "streak_state")
data class StreakState(
    @PrimaryKey val id: Int = 0,
    val current: Int = 0,
    val best: Int = 0,
    val freezesLeft: Int = 0,
    val lastCountedDate: String? = null,
)
