package com.omniscientreader.data.progress

import androidx.room.withTransaction
import com.omniscientreader.data.db.AppDb
import com.omniscientreader.data.db.DayLog
import com.omniscientreader.data.db.StreakState
import com.omniscientreader.data.db.Wallet
import java.time.LocalDate

/** Turns "a new word was saved today" into the day log, the streak, XP and coins. */
class ProgressRepository(private val db: AppDb) {

    /**
     * Counts one newly saved word for [today] and pays out. The goal that applies to a day is fixed when the day's
     * first word is saved, so changing the goal in settings only takes effect from tomorrow.
     * The streak moves, and the goal bonus is paid, only once per day: when the goal is first reached.
     */
    suspend fun recordNewWord(today: LocalDate, goal: Int): Reward = db.withTransaction {
        val date = today.toString()
        val log = db.dayLogs().byDate(date)
        val dayGoal = log?.goal ?: goal
        val before = log?.wordsCount ?: 0
        val after = before + 1
        db.dayLogs().upsert(DayLog(date = date, wordsCount = after, goal = dayGoal))

        var xp = 0
        var coins = 0
        if (after <= Rewards.REWARDED_WORDS_PER_DAY) { xp += Rewards.WORD_XP; coins += Rewards.WORD_COINS }

        var goalMet = false
        var sevenDay = false
        if (before < dayGoal && after >= dayGoal) {
            goalMet = true
            xp += Rewards.GOAL_XP; coins += Rewards.GOAL_COINS
            val old = db.streak().get() ?: StreakState()
            val new = StreakEngine.onGoalMet(old, today)
            db.streak().upsert(new)
            if (new.current > old.current && new.current % StreakEngine.DAYS_PER_FREEZE == 0) {
                sevenDay = true
                xp += Rewards.SEVEN_DAY_XP; coins += Rewards.SEVEN_DAY_COINS
            }
        }

        val wallet = db.wallet().get() ?: Wallet()
        val newXp = wallet.xp + xp
        db.wallet().upsert(wallet.copy(xp = newXp, coins = wallet.coins + coins))
        Reward(xp, coins, goalMet, sevenDay, Levels.forXp(wallet.xp).number, Levels.forXp(newXp).number)
    }

    /** Marks the "level up" message for [level] as shown so it does not appear again. */
    suspend fun markLevelSeen(level: Int) = db.withTransaction {
        val w = db.wallet().get() ?: Wallet()
        if (level > w.seenLevel) db.wallet().upsert(w.copy(seenLevel = level))
    }

    /** Beta testing helper: wipes words, day log, streak, XP, coins and purchases. Not reachable from release builds. */
    suspend fun clearAll() = db.withTransaction {
        db.words().deleteAllSightings(); db.words().deleteAllWords()
        db.dayLogs().deleteAll(); db.streak().deleteAll()
        db.wallet().deleteAll(); db.unlocks().deleteAll()
    }

    /** Beta testing helper: adds coins so the shop can be tried. */
    suspend fun addTestCoins(amount: Int) = db.withTransaction {
        val w = db.wallet().get() ?: Wallet()
        db.wallet().upsert(w.copy(coins = w.coins + amount))
    }
}
