package com.omniscientreader.widget

import com.omniscientreader.data.Moment
import java.time.LocalDate

/** How the guide looks and sounds on the Streak widget. */
enum class Mood { RELAXED, WORRIED, STEADY }

/** The rules for the home screen widgets, with no Android in them so they can be unit tested. */
object WidgetLogic {
    /** Relaxed once today's goal is met; worried when the streak is alive but nothing is read today; otherwise steady. */
    fun mood(count: Int, goal: Int, atRisk: Boolean): Mood = when {
        count >= goal -> Mood.RELAXED
        count == 0 && atRisk -> Mood.WORRIED
        else -> Mood.STEADY
    }

    /** The same moments the Home screen bubble uses, so the widget guide never says something the app wouldn't. */
    fun moment(mood: Mood): Moment = when (mood) {
        Mood.RELAXED -> Moment.GOAL_MET
        Mood.WORRIED -> Moment.STREAK_RISK
        Mood.STEADY -> Moment.KEEP_GOING
    }

    /**
     * Today's word: the same for everyone on a given date, walking on to the next word in the list when the dictionary
     * does not have one ([usable] false). Null only if no word in the list is usable.
     */
    fun wordFor(date: LocalDate, usable: (String) -> Boolean): String? {
        val list = WordOfDay.words
        val start = Math.floorMod(date.toEpochDay(), list.size.toLong()).toInt()
        return (0 until list.size).map { list[(start + it) % list.size] }.firstOrNull(usable)
    }
}

/** Words that make good "word of the day" picks: not too common, easy to picture. Every one is in the bundled dictionary. */
object WordOfDay {
    val words = listOf(
        "luminous", "ephemeral", "resilient", "candid", "serendipity", "twilight", "lantern", "gloom", "wisdom", "tranquil",
        "meander", "solace", "vivid", "whisper", "radiant", "tenacious", "eloquent", "hearth", "plateau", "umbrage",
        "zenith", "cascade", "nostalgia", "gossamer", "reverie", "halcyon", "fathom", "quaint", "ardent", "murmur",
        "ember", "verdant", "labyrinth", "benevolent", "dusk", "lull", "ponder", "rapture", "serene", "threshold",
        "tempest", "vestige", "wistful", "jubilant", "ominous", "drizzle", "fervent", "mirth", "nimble", "pensive",
        "resolute", "tangible", "valiant", "wander", "yearn", "zephyr", "brisk", "covet", "dwindle",
    )
}
