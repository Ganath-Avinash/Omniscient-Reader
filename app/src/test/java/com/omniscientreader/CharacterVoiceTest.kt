package com.omniscientreader

import com.omniscientreader.data.CharacterLines
import com.omniscientreader.data.Characters
import com.omniscientreader.data.Moment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the "not botish" work: every guide has their own words, voice and rhythm, and no official names ship. */
class CharacterVoiceTest {
    @Test fun everyGuideHasAPersonalityAndSpeechStyle() {
        for (c in Characters) {
            assertTrue("${c.id} personality", c.personality.isNotBlank())
            assertTrue("${c.id} speechStyle", c.speechStyle.isNotBlank())
        }
    }

    @Test fun noTwoGuidesShareTheSameVoice() {
        val voices = Characters.map { Triple(it.voicePitch, it.voiceRate, it.pauseMs) }
        assertEquals(voices.size, voices.toSet().size)
    }

    @Test fun noTwoGuidesShareAGreeting() {
        val greetings = Characters.flatMap { c -> (0..1).map { CharacterLines.pick(c.id, Moment.GREETING, it) } }
        assertEquals(greetings.size, greetings.toSet().size)
    }

    @Test fun wordLinesFillTheWordSlot() {
        for (c in Characters) for (seed in 0..1) {
            val intro = CharacterLines.pick(c.id, Moment.WORD_INTRO, seed, "gloom")
            assertTrue("${c.id} intro should name the word", intro.contains("gloom"))
            for (m in Moment.entries) assertFalse("${c.id} $m leaves a slot", CharacterLines.pick(c.id, m, seed, "gloom").contains("{"))
        }
    }

    @Test fun everyGuideBreaksTheFourthWallSomewhere() {
        val hints = listOf("phone", "screen", "app", "notification", "icon", "glass", "cover", "buzz")
        for (c in Characters) {
            val all = Moment.entries.flatMap { m -> (0..3).map { CharacterLines.pick(c.id, m, it, "gloom").lowercase() } }
            assertTrue("${c.id} never mentions the phone or screen", all.any { l -> hints.any { l.contains(it) } })
        }
    }

    @Test fun homeBubbleStaysFreeOfFourthWallLongLines() {
        for (c in Characters) for (m in listOf(Moment.KEEP_GOING, Moment.GOAL_MET, Moment.STREAK_RISK))
            for (seed in 0..3) assertTrue(CharacterLines.pick(c.id, m, seed).length <= 40)
    }

    @Test fun storeBuildHasNoOfficialCharacterNames() {
        val official = listOf("sooyoung", "kim dokja", "han sooyoung")
        for (c in Characters) for (n in official) {
            assertFalse("${c.id} name", (c.name + c.tag + c.line).lowercase().contains(n))
        }
    }
}
