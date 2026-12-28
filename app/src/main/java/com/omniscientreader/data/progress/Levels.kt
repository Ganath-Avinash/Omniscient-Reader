package com.omniscientreader.data.progress

/** One rung of the ladder. Reaching [xpNeeded] total XP unlocks the [title]. */
data class Level(val number: Int, val title: String, val xpNeeded: Int)

/** Where a reader stands: current level, the next one, and how far through the current level they are. */
data class LevelProgress(val level: Level, val next: Level?, val xpIntoLevel: Int, val xpForLevel: Int) {
    /** 0..1; 1 when there is no next level. */
    val fraction: Float get() = if (next == null) 1f else xpIntoLevel.toFloat() / xpForLevel
}

/** XP levels from Beginner to Omniscient Reader. Each level unlocks its title. */
object Levels {
    val all = listOf(
        Level(1, "Beginner", 0),
        Level(2, "Curious Reader", 100),
        Level(3, "Page Turner", 250),
        Level(4, "Word Hunter", 500),
        Level(5, "Bookworm", 900),
        Level(6, "Wordsmith", 1400),
        Level(7, "Lore Keeper", 2100),
        Level(8, "Sage", 3000),
        Level(9, "Grand Scholar", 4200),
        Level(10, "Omniscient Reader", 6000),
    )

    fun forXp(xp: Int): Level = all.last { xp.coerceAtLeast(0) >= it.xpNeeded }

    fun progress(xp: Int): LevelProgress {
        val x = xp.coerceAtLeast(0)
        val level = forXp(x)
        val next = all.getOrNull(level.number)           // numbers start at 1, so index = number is the next level
        return if (next == null) LevelProgress(level, null, x - level.xpNeeded, 0)
        else LevelProgress(level, next, x - level.xpNeeded, next.xpNeeded - level.xpNeeded)
    }
}

/** What the reader earns. XP only goes up (it sets the level); coins are spent in the shop. */
object Rewards {
    const val WORD_XP = 10
    const val WORD_COINS = 5
    const val GOAL_XP = 30
    const val GOAL_COINS = 20
    const val SEVEN_DAY_XP = 100
    const val SEVEN_DAY_COINS = 50
    /** Only the first 20 new words a day pay out, so scrolling through the dictionary cannot farm coins. */
    const val REWARDED_WORDS_PER_DAY = 20
}

/** What one saved word paid out. [levelAfter] above [levelBefore] means a level-up. */
data class Reward(val xp: Int, val coins: Int, val goalMet: Boolean, val sevenDayBonus: Boolean, val levelBefore: Int, val levelAfter: Int) {
    val leveledUp: Boolean get() = levelAfter > levelBefore
    companion object { val None = Reward(0, 0, false, false, 1, 1) }
}
