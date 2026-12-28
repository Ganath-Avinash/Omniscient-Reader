package com.omniscientreader

import com.omniscientreader.data.Moment
import com.omniscientreader.widget.Mood
import com.omniscientreader.widget.WidgetLogic
import com.omniscientreader.widget.WordOfDay
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class WidgetLogicTest {
    @Test fun goalMetIsRelaxedEvenIfStreakWasAtRisk() = assertEquals(Mood.RELAXED, WidgetLogic.mood(3, 3, atRisk = true))
    @Test fun nothingReadAndStreakAliveIsWorried() = assertEquals(Mood.WORRIED, WidgetLogic.mood(0, 3, atRisk = true))
    @Test fun midwayIsSteady() = assertEquals(Mood.STEADY, WidgetLogic.mood(1, 3, atRisk = true))
    @Test fun noStreakToLoseIsNotWorried() = assertEquals(Mood.STEADY, WidgetLogic.mood(0, 3, atRisk = false))

    @Test fun momentsMatchTheHomeBubble() {
        assertEquals(Moment.GOAL_MET, WidgetLogic.moment(Mood.RELAXED))
        assertEquals(Moment.STREAK_RISK, WidgetLogic.moment(Mood.WORRIED))
        assertEquals(Moment.KEEP_GOING, WidgetLogic.moment(Mood.STEADY))
    }

    @Test fun sameDayGivesTheSameWordAndTheNextDayAnother() {
        val d = LocalDate.of(2026, 12, 28)
        assertEquals(WidgetLogic.wordFor(d) { true }, WidgetLogic.wordFor(d) { true })
        assertNotEquals(WidgetLogic.wordFor(d) { true }, WidgetLogic.wordFor(d.plusDays(1)) { true })
    }

    @Test fun missingWordsAreSkippedAndAnEmptyDictionaryGivesNull() {
        val d = LocalDate.of(2026, 12, 28)
        val first = WidgetLogic.wordFor(d) { true }!!
        assertNotEquals(first, WidgetLogic.wordFor(d) { it != first })
        assertNull(WidgetLogic.wordFor(d) { false })
    }

    @Test fun everyWordIsUniqueAndLowercase() {
        assertEquals(WordOfDay.words.size, WordOfDay.words.toSet().size)
        assertTrue(WordOfDay.words.all { it == it.lowercase() && it.all(Char::isLetter) })
    }
}
