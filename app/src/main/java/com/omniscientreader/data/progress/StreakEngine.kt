package com.omniscientreader.data.progress

import com.omniscientreader.data.db.StreakState
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * The streak rules from the plan, as pure functions (no Android, easy to test):
 *  - A day counts when the reader meets that day's goal.
 *  - Every 7th day in a row earns 1 freeze, up to 3.
 *  - A missed day automatically spends 1 freeze and the streak carries on.
 *    If there are not enough freezes to cover every missed day, the streak starts again at 1
 *    and the freezes stay (they are only spent when they actually save the streak).
 */
object StreakEngine {
    const val MAX_FREEZES = 3
    const val DAYS_PER_FREEZE = 7

    /** Call once, the first time today's goal is met. Calling again for the same day changes nothing. */
    fun onGoalMet(state: StreakState, today: LocalDate): StreakState {
        val last = state.lastCountedDate?.let(LocalDate::parse)
        if (last == today) return state
        if (last != null && last.isAfter(today)) return state              // clock moved back: ignore

        val missed = if (last == null) 0 else (ChronoUnit.DAYS.between(last, today) - 1).toInt()
        val (current, freezes) = when {
            last == null -> 1 to state.freezesLeft
            missed == 0 -> state.current + 1 to state.freezesLeft
            missed <= state.freezesLeft -> state.current + 1 to state.freezesLeft - missed
            else -> 1 to state.freezesLeft
        }
        val earned = current > state.current && current % DAYS_PER_FREEZE == 0
        return state.copy(
            current = current,
            best = maxOf(state.best, current),
            freezesLeft = if (earned) minOf(MAX_FREEZES, freezes + 1) else freezes,
            lastCountedDate = today.toString(),
        )
    }

    /**
     * What to show on the dashboard today, before the goal is met. The stored streak is only rewritten
     * when a goal is met, so a lapse would otherwise look alive until then.
     */
    fun display(state: StreakState, today: LocalDate): Display {
        val last = state.lastCountedDate?.let(LocalDate::parse) ?: return Display(0, state.freezesLeft, atRisk = false)
        val missedSoFar = (ChronoUnit.DAYS.between(last, today) - 1).toInt().coerceAtLeast(0)
        return when {
            missedSoFar == 0 -> Display(state.current, state.freezesLeft, atRisk = last != today)   // yesterday counted; today still open
            missedSoFar <= state.freezesLeft -> Display(state.current, state.freezesLeft - missedSoFar, atRisk = true)
            else -> Display(0, state.freezesLeft, atRisk = false)
        }
    }

    data class Display(val current: Int, val freezes: Int, val atRisk: Boolean)
}
