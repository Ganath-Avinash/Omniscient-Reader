package com.omniscientreader

import com.omniscientreader.data.db.StreakState
import com.omniscientreader.data.progress.StreakEngine
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakEngineTest {
    private val d = LocalDate.of(2026, 3, 1)
    private fun run(state: StreakState, vararg offsets: Long) = offsets.fold(state) { s, o -> StreakEngine.onGoalMet(s, d.plusDays(o)) }

    @Test fun firstGoalStartsStreakAtOne() {
        val s = run(StreakState(), 0)
        assertEquals(1, s.current); assertEquals(1, s.best); assertEquals(0, s.freezesLeft)
    }

    @Test fun sameDayTwiceDoesNotDoubleCount() {
        val s = run(StreakState(), 0, 0)
        assertEquals(1, s.current)
    }

    @Test fun consecutiveDaysAdd() {
        assertEquals(4, run(StreakState(), 0, 1, 2, 3).current)
    }

    @Test fun seventhDayEarnsOneFreeze() {
        val s = run(StreakState(), 0, 1, 2, 3, 4, 5, 6)
        assertEquals(7, s.current); assertEquals(1, s.freezesLeft)
    }

    @Test fun freezesCapAtThree() {
        val s = run(StreakState(), *(0L..27L).toList().toLongArray())   // 28 days: four sevens
        assertEquals(28, s.current); assertEquals(3, s.freezesLeft)
    }

    @Test fun missedDaySpendsAFreezeAndKeepsTheStreak() {
        val s = run(StreakState(current = 7, best = 7, freezesLeft = 1, lastCountedDate = d.toString()), 2)   // skipped day 1
        assertEquals(8, s.current); assertEquals(0, s.freezesLeft)
    }

    @Test fun twoMissedDaysSpendTwoFreezes() {
        val s = run(StreakState(current = 14, best = 14, freezesLeft = 2, lastCountedDate = d.toString()), 3)
        assertEquals(15, s.current); assertEquals(0, s.freezesLeft)
    }

    @Test fun notEnoughFreezesResetsToOneAndKeepsThem() {
        val s = run(StreakState(current = 9, best = 9, freezesLeft = 1, lastCountedDate = d.toString()), 3)   // missed 2, has 1
        assertEquals(1, s.current); assertEquals(9, s.best); assertEquals(1, s.freezesLeft)
    }

    @Test fun noFreezesMissedDayResets() {
        assertEquals(1, run(StreakState(current = 5, best = 5, lastCountedDate = d.toString()), 2).current)
    }

    @Test fun bestNeverGoesDown() {
        val s = run(StreakState(current = 5, best = 12, lastCountedDate = d.toString()), 4)
        assertEquals(1, s.current); assertEquals(12, s.best)
    }

    @Test fun clockMovedBackIsIgnored() {
        val before = StreakState(current = 3, best = 3, lastCountedDate = d.plusDays(5).toString())
        assertEquals(before, StreakEngine.onGoalMet(before, d))
    }

    @Test fun displayShowsAliveStreakWhileTodayIsOpen() {
        val st = StreakState(current = 6, best = 6, lastCountedDate = d.toString())
        assertEquals(StreakEngine.Display(6, 0, atRisk = true), StreakEngine.display(st, d.plusDays(1)))
        assertEquals(StreakEngine.Display(6, 0, atRisk = false), StreakEngine.display(st, d))
    }

    @Test fun displayShowsZeroWhenTheStreakHasLapsed() {
        val st = StreakState(current = 6, best = 6, lastCountedDate = d.toString())
        assertEquals(0, StreakEngine.display(st, d.plusDays(3)).current)
    }

    @Test fun displayShowsFreezeThatWillBeSpent() {
        val st = StreakState(current = 7, best = 7, freezesLeft = 1, lastCountedDate = d.toString())
        assertEquals(StreakEngine.Display(7, 0, atRisk = true), StreakEngine.display(st, d.plusDays(2)))
    }
}
