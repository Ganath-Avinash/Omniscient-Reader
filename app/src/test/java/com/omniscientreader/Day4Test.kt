package com.omniscientreader

import com.omniscientreader.data.CharacterLines
import com.omniscientreader.data.Characters
import com.omniscientreader.data.Moment
import com.omniscientreader.data.progress.Milestone
import com.omniscientreader.data.progress.MilestoneKind
import com.omniscientreader.data.progress.Milestones
import com.omniscientreader.data.reminder.ReminderRules
import com.omniscientreader.data.reminder.ReminderTimes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class Day4Test {
    @Test fun everyGuideHasLinesForEveryMoment() {
        for (c in Characters) for (m in Moment.entries) {
            assertTrue("${c.id} has no line for $m", CharacterLines.pick(c.id, m, 0).isNotBlank())
        }
        assertEquals(Characters.map { it.id }.toSet(), CharacterLines.characterIds)
    }

    @Test fun sameSeedSameLineAndNegativeSeedsAreSafe() {
        assertEquals(CharacterLines.pick("kai", Moment.GREETING, 7), CharacterLines.pick("kai", Moment.GREETING, 7))
        CharacterLines.pick("rin", Moment.GOAL_MET, -13)
        assertTrue(CharacterLines.pick("nobody", Moment.GREETING, 1).isNotBlank())    // unknown guide falls back
    }

    @Test fun homeBubbleLinesStayShort() {
        for (c in Characters) for (m in listOf(Moment.KEEP_GOING, Moment.GOAL_MET, Moment.STREAK_RISK))
            for (seed in 0..1) assertTrue("${c.id} $m too long", CharacterLines.pick(c.id, m, seed).length <= 40)
    }

    @Test fun milestoneFiresOnceReached() {
        assertNull(Milestones.next(streak = 2, words = 9, seen = emptySet()))
        assertEquals(Milestone(MilestoneKind.STREAK, 3), Milestones.next(3, 9, emptySet()))
        assertEquals(Milestone(MilestoneKind.WORDS, 10), Milestones.next(2, 10, emptySet()))
    }

    @Test fun seenMilestonesAreNotRepeatedAndTheSmallestComesFirst() {
        val first = Milestones.next(7, 25, emptySet())!!
        assertEquals(3, first.threshold)
        val seen = mutableSetOf<String>()
        val order = mutableListOf<String>()
        while (true) { val m = Milestones.next(7, 25, seen) ?: break; order += m.id; seen += m.id }
        assertEquals(listOf("streak_3", "streak_7", "words_10", "words_25"), order)
        assertEquals(order.size, order.toSet().size)
    }

    @Test fun milestoneIdsAreUniqueAndTitled() {
        assertEquals(Milestones.all.size, Milestones.all.map { it.id }.toSet().size)
        assertEquals("30-day streak", Milestone(MilestoneKind.STREAK, 30).title)
    }

    private val zone = ZoneId.of("Asia/Kolkata")
    private fun at(h: Int, m: Int = 0) = ZonedDateTime.of(2026, 12, 22, h, m, 0, 0, zone)

    @Test fun reminderIsTodayIfStillAheadElseTomorrow() {
        assertEquals(at(19), ReminderRules.nextTrigger(at(10), 19))
        assertEquals(at(19).plusDays(1), ReminderRules.nextTrigger(at(19), 19))        // exactly on time: next one is tomorrow
        assertEquals(at(8).plusDays(1), ReminderRules.nextTrigger(at(20, 30), 8))
    }

    @Test fun reminderSkippedWhenGoalAlreadyMetOrTurnedOff() {
        assertTrue(ReminderRules.shouldNotify(true, wordsToday = 2, goalToday = 3))
        assertFalse(ReminderRules.shouldNotify(true, 3, 3))
        assertFalse(ReminderRules.shouldNotify(false, 0, 3))
    }

    @Test fun reminderTimesHaveLabels() {
        ReminderTimes.hours.forEach { assertNotNull(ReminderTimes.label(it)); assertTrue(it in 0..23) }
    }
}
