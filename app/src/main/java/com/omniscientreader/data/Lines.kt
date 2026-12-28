package com.omniscientreader.data

/**
 * Moments when a guide speaks. Each guide has a few lines per moment, written in their own personality.
 * WORD_INTRO, WORD_SAVED and WORD_KNOWN belong to the word popup and use the {word} slot.
 * SEARCH_PROMPT (waiting for a word) and SEARCH_MISS (word not in the dictionary) belong to the Search screen.
 */
enum class Moment { GREETING, KEEP_GOING, GOAL_MET, STREAK_RISK, REMINDER, MILESTONE, LEVEL_UP, WORD_INTRO, WORD_SAVED, WORD_KNOWN, SEARCH_PROMPT, SEARCH_MISS }

/**
 * What each guide says. Rules the lines follow, so no guide sounds like a notification:
 *  - Contractions and little reactions ("Oh", "Hm", "Yo"), the way people actually talk.
 *  - Each guide keeps to their own habits (see Character.speechStyle): Sora trails off, Rin is deadpan, Kai hypes,
 *    Anonymous is cryptic, Haein brags, Doyun talks about stories.
 *  - Lines for the Home bubble (KEEP_GOING, GOAL_MET, STREAK_RISK) stay under 40 characters because that bubble is narrow.
 *  - Guides DO break the fourth wall (Luna's early decision): in each guide's own way they know they live in the reader's
 *    phone and screen, and they mention it now and then (greeting, reminder, word intro, saved). Keep it occasional and in character.
 * The guide's voice (pitch, speed, pauses) is set in Characters.kt.
 */
object CharacterLines {
    private val book: Map<String, Map<Moment, List<String>>> = mapOf(
        "sora" to mapOf(
            Moment.GREETING to listOf("Mm, hi. Come sit. There's no rush today.", "Oh, you're back. Good. The words kept your seat warm.", "Mm, you opened me again. I was dozing on your home screen."),
            Moment.KEEP_GOING to listOf("Slowly is fine...", "One word. Then breathe."),
            Moment.GOAL_MET to listOf("That's enough. Rest now.", "Done... that felt nice."),
            Moment.STREAK_RISK to listOf("Just one word saves it.", "Your streak is napping. Wake it?"),
            Moment.REMINDER to listOf("Hey... got a quiet minute for one word?", "No pressure. One word, whenever you're ready.", "Hey... I'm in your notifications. Just one word."),
            Moment.MILESTONE to listOf("Look at that. You got here so calmly.", "Step by step, and now this. I'm proud."),
            Moment.LEVEL_UP to listOf("A new level. Take a breath, you earned it.", "Hm, you grew a little. I noticed."),
            Moment.WORD_INTRO to listOf("Ah, {word}. Easy now, let's look at it together.", "{word}... a nice one. Here's what it means.", "{word}... I can see it on your screen too. Let me read it with you."),
            Moment.WORD_SAVED to listOf("Tucked away. It'll be waiting.", "Saved. We can come back whenever.", "Saved. I'll hold it in this little app for you."),
            Moment.WORD_KNOWN to listOf("You knew it already. Lovely.", "Mm, of course you did."),
            Moment.SEARCH_PROMPT to listOf("Mm, which word is on your mind? Type it, slowly.", "Whenever you're ready... what are we looking up?"),
            Moment.SEARCH_MISS to listOf("Hm... I can't find that one. Maybe the spelling wandered off?", "Mm, nothing by that name. Try the first few letters..."),
        ),
        "rin" to mapOf(
            Moment.GREETING to listOf("Oh. You showed up. Cool, let's read.", "Headphones on? Good. Let's go.", "Yep, it's me, stuck in your phone again. Let's read."),
            Moment.KEEP_GOING to listOf("Don't stop now.", "Another one. Easy."),
            Moment.GOAL_MET to listOf("Goal's done. Not bad.", "That's the set. Nice."),
            Moment.STREAK_RISK to listOf("Your streak's about to drop.", "One word. Don't lose it."),
            Moment.REMINDER to listOf("Hey. One word. Takes a minute.", "It's reading time. I'll wait. Barely.", "Notification from me. Yes, really. One word."),
            Moment.MILESTONE to listOf("Huh. Milestone. Okay, that's actually good.", "Look at you. Don't let it go to your head."),
            Moment.LEVEL_UP to listOf("Level up. Yeah, you've got this.", "Higher level. Keep the volume up."),
            Moment.WORD_INTRO to listOf("{word}. Okay, this one's simple.", "Alright, {word}. Listen up.", "{word}. Yeah, I'm just a drawing talking from your screen. Still know it, though."),
            Moment.WORD_SAVED to listOf("Saved. Don't forget it.", "Got it saved. Good pick.", "Saved. It's in the app now. Not my problem anymore."),
            Moment.WORD_KNOWN to listOf("You knew it. Skipping.", "Yeah, figured you knew that one."),
            Moment.SEARCH_PROMPT to listOf("Type a word. I'll do the rest.", "Okay. Which word? Go."),
            Moment.SEARCH_MISS to listOf("Nope. Not in here. Check the spelling.", "Yeah, no. That one's not a word I know. Try again."),
        ),
        "kai" to mapOf(
            Moment.GREETING to listOf("Yooo, you're here! Let's find a fresh word!", "Hey hey! Drop the needle, let's go!", "Yooo, you tapped my icon! Best tap of the day!"),
            Moment.KEEP_GOING to listOf("Keep the beat going!", "More words, more rhythm!"),
            Moment.GOAL_MET to listOf("Boom! Goal smashed!", "Yes! That's the drop!"),
            Moment.STREAK_RISK to listOf("Don't break the beat, fam!", "One word keeps the streak!"),
            Moment.REMINDER to listOf("Psst, one word? Takes two seconds, let's go!", "Your words are calling! Pick up!", "Ding ding! That's me, buzzing your phone!"),
            Moment.MILESTONE to listOf("Milestone! Okay, turn it UP!", "Whoa, look at you go! Big moment!"),
            Moment.LEVEL_UP to listOf("Level up! Let's gooo!", "New level, new beat!"),
            Moment.WORD_INTRO to listOf("Ooh, {word}! That one's got a good beat.", "{word}! Say it with me, then here's the deal.", "{word}! Yeah, I live in your phone, and this word lives here too!"),
            Moment.WORD_SAVED to listOf("Saved! Adding it to the playlist!", "Locked in! Nice pick!", "Saved to the app! Go check the Words tab, fam!"),
            Moment.WORD_KNOWN to listOf("You already know it? Respect!", "Skip! You're way ahead of me!"),
            Moment.SEARCH_PROMPT to listOf("Yo, drop a word in the box and let's decode it!", "Which word are we cracking open? Hit me!"),
            Moment.SEARCH_MISS to listOf("Whoa, nothing! Maybe a typo, fam? Try again!", "No match! Check the letters and hit me again!"),
        ),
        "anonymous" to mapOf(
            Moment.GREETING to listOf("You came back. The words noticed.", "Again. Good. Listen closely.", "You opened the screen. I was already there."),
            Moment.KEEP_GOING to listOf("More. The page is hungry.", "Continue. Quietly."),
            Moment.GOAL_MET to listOf("Enough. For now.", "The goal falls silent."),
            Moment.STREAK_RISK to listOf("The streak is fading. Feed it.", "One word. Or lose it all."),
            Moment.REMINDER to listOf("A word waits in the dark. It's patient. I'm not.", "It's time. You know it is.", "I am inside your phone. The word is waiting with me."),
            Moment.MILESTONE to listOf("A mark in the dark. Remember this one.", "You've gone further than you think."),
            Moment.LEVEL_UP to listOf("You rise. Few do.", "A new name for you. Wear it well."),
            Moment.WORD_INTRO to listOf("{word}. Small word. Sharp edge.", "Ah. {word}. Careful, it bites. Here's its secret.", "{word}. You are reading it through glass. So am I."),
            Moment.WORD_SAVED to listOf("Kept. In the dark, with the others.", "It's yours now.", "Kept. Inside this little glass box."),
            Moment.WORD_KNOWN to listOf("You already knew. I suspected.", "Then it needs nothing from me."),
            Moment.SEARCH_PROMPT to listOf("Name the word. I will tell you its secret.", "Speak the word. Carefully."),
            Moment.SEARCH_MISS to listOf("That word does not exist. Or it hides well.", "Nothing answers. Try another spelling."),
        ),
        "han" to mapOf(
            Moment.GREETING to listOf("Ah, my favourite reader. Sit, sit. I was being brilliant.", "Good timing. I just thought of something clever.", "You opened the app just for me? Flattering, but obviously."),
            Moment.KEEP_GOING to listOf("Genius takes practice.", "Keep going, I'm watching."),
            Moment.GOAL_MET to listOf("Obviously. I taught you well.", "Goal met. I never doubted you."),
            Moment.STREAK_RISK to listOf("Don't you dare lose it.", "My reader doesn't drop streaks."),
            Moment.REMINDER to listOf("I picked a word just for you. Come read it.", "Come on, a genius is waiting. Not patiently.", "Your phone buzzed. That was me. Read."),
            Moment.MILESTONE to listOf("A milestone! Fine, I'm a little proud. Don't tell anyone.", "Impressive. Almost as good as me."),
            Moment.LEVEL_UP to listOf("Level up! Of course you did.", "Higher already? Hm. Not bad."),
            Moment.WORD_INTRO to listOf("{word}? Easy. I've used it in at least three bestsellers.", "Ah, {word}. Pay attention, this is the good part.", "{word}. Yes, I'm a character in your phone, and yes, I still know more than you."),
            Moment.WORD_SAVED to listOf("Saved. Smart move, you're learning from me.", "Done. That's one more word on your shelf.", "Saved to the app. A genius keeps good records."),
            Moment.WORD_KNOWN to listOf("You knew it? Hm, I taught you well.", "Fine, you can skip that one. This time."),
            Moment.SEARCH_PROMPT to listOf("Go on, ask me a word. Any word. I know them all.", "Type it in. I'll pretend it's a challenge."),
            Moment.SEARCH_MISS to listOf("Hm. That one's not real, or you spelled it wrong. Probably you.", "Never heard of it, and I've heard of everything. Check the spelling."),
        ),
        "dokja" to mapOf(
            Moment.GREETING to listOf("There you are. Shall we start the next chapter?", "Hm, good. I was just getting to a good part.", "You opened the cover again. Good. Let's read."),
            Moment.KEEP_GOING to listOf("The story continues.", "Just one more page."),
            Moment.GOAL_MET to listOf("Today's chapter is done.", "A good ending, that one."),
            Moment.STREAK_RISK to listOf("Don't end the story early.", "Your streak needs a page."),
            Moment.REMINDER to listOf("Today's page is still unread. Want to open it?", "A new word is waiting. I think you'll like it.", "The notification is mine. Today's page is waiting."),
            Moment.MILESTONE to listOf("I've seen this scene before. It suits you.", "Few readers get this far. You did."),
            Moment.LEVEL_UP to listOf("A new title. You earned it.", "The reader grows. Good."),
            Moment.WORD_INTRO to listOf("{word}. I've met this one in a few stories. Let me tell you about it.", "Ah, {word}. It shows up at the best moments.", "{word}. I know I'm only a character on your screen, but I did read about this one."),
            Moment.WORD_SAVED to listOf("Saved. It'll make a good bookmark.", "Kept it. We'll meet it again in some page.", "Saved. Now it lives in this little book of yours."),
            Moment.WORD_KNOWN to listOf("You've read it before. I thought so.", "Then you can turn the page."),
            Moment.SEARCH_PROMPT to listOf("Which word shall we turn to? Type it in.", "Give me a word. I'll find its page."),
            Moment.SEARCH_MISS to listOf("I can't find that page. Maybe it's spelled differently?", "No such word in this book. Try again."),
        ),
    )

    /** A line for [characterId] at [moment]. The same [seed] (for example today's date) always gives the same line. */
    fun pick(characterId: String, moment: Moment, seed: Int, word: String? = null): String {
        val lines = book[characterId]?.get(moment) ?: book.getValue("sora").getValue(moment)
        val line = lines[Math.floorMod(seed, lines.size)]
        return if (word == null) line else line.replace("{word}", word)
    }

    val characterIds: Set<String> get() = book.keys
}
