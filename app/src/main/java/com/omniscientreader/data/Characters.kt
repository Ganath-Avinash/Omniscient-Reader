package com.omniscientreader.data

import androidx.compose.ui.graphics.Color
import com.omniscientreader.R

enum class HairStyle { MessySpiky, Ponytail, Bushy, Cap, Bob, Neon }

/**
 * One reading buddy. Art is a placeholder drawn in code (see CharacterAvatar) until
 * Luna decides where the real art comes from; swap [artRes] in when it exists.
 * Han and Dokja (ids kept so bought guides stay unlocked) are original characters, "inspired by" a type of reader,
 * with no official names. Their portraits are still fan art and must be replaced before a store build (see LICENSES.md).
 */
data class Character(
    val id: String,
    val name: String,
    val tag: String,           // label on the picker card
    val line: String,          // sample speech bubble
    val bg: Color,             // card tint
    val skin: Color,
    val hair: Color,
    val hairStyle: HairStyle,
    val glasses: Boolean = false,
    val animated: Boolean = false,
    val minLevel: Int = 1,     // shop guides also need this reader level before they can be bought
    val price: Int = 0,        // 0 = free from the start; above 0 = locked until bought in the shop (item id: guide_<id>)
    val artRes: Int? = null,   // portrait art; when null a placeholder is drawn in code
    val personality: String = "",  // one line used to write this buddy's lines (Day 4)
    val voicePitch: Float = 1.0f,    // Android TextToSpeech pitch (0.5 to 2.0)
    val voiceRate: Float = 1.0f,     // Android TextToSpeech speed (0.5 to 2.0)
    val pauseMs: Int = 300,          // silence between sentences when this buddy speaks a line (their rhythm)
    val speechStyle: String = "",    // how they talk: habits to keep when writing or editing their lines
    val focusX: Float = 0.5f,  // 0..1: which part of a wide image stays visible in tall crops
)

val Characters = listOf(
    Character("sora", "Sora", "SORA", "Take it easy. Words will wait for you.",
        Color(0xFF5E6B4E), Color(0xFFF1CDB5), Color(0xFF1B1210), HairStyle.Bob,
        personality = "Calm, sleepy, gentle. Never rushes you.", voicePitch = 0.95f, voiceRate = 0.9f, pauseMs = 450,
        speechStyle = "Soft and slow. Trails off with \"...\". Says \"mm\" and \"hey\". Never uses exclamation marks.",
        artRes = R.drawable.avatar_sora, focusX = 0.3f),
    Character("rin", "Rin", "RIN", "Music on, world off. Let's read.",
        Color(0xFF8B2B33), Color(0xFFF1CDB5), Color(0xFF1B1210), HairStyle.Bushy,
        personality = "Cool, deadpan, secretly kind. Music is always on.", voicePitch = 1.1f, voiceRate = 1.0f, pauseMs = 150,
        speechStyle = "Short, flat sentences. Says \"okay\" and \"yeah\". Hides praise behind a shrug.",
        artRes = R.drawable.avatar_rin, focusX = 0.5f),
    Character("kai", "Kai", "KAI", "Tune in. Today's word has a good beat.",
        Color(0xFF9FB8C8), Color(0xFFF1CDB5), Color(0xFF1B1210), HairStyle.MessySpiky,
        personality = "Upbeat, loud, loyal. Turns words into beats.", voicePitch = 1.0f, voiceRate = 1.1f, pauseMs = 100,
        speechStyle = "Fast and hyped. Exclamation marks, \"yo\", \"fam\", music words (beat, drop, playlist).",
        artRes = R.drawable.avatar_kai, focusX = 0.4f),
    Character("anonymous", "Anonymous", "ANONYMOUS", "No name, no face. Just the right word.",
        Color(0xFF444444), Color(0xFFF1CDB5), Color(0xFF111111), HairStyle.MessySpiky,
        personality = "Mysterious, dry-humoured, watches more than speaks.", voicePitch = 0.8f, voiceRate = 0.95f, pauseMs = 650,
        speechStyle = "Short cryptic lines, long pauses. Talks about the dark and the page. Dry jokes land quietly.",
        artRes = R.drawable.avatar_anonymous, focusX = 0.4f),
    // Locked guides: bought in the shop, and only once the reader has reached the level.
    Character("han", "Haein", "HAEIN", "Confident? Of course. I wrote half of these words.",
        Color(0xFF3B4254), Color(0xFFF1CDB5), Color(0xFF111111), HairStyle.Bob,
        price = 600, minLevel = 8, personality = "Confident, playful, a little arrogant. Calls herself a genius, cares more than she shows.",
        voicePitch = 1.05f, voiceRate = 1.1f, pauseMs = 250,
        speechStyle = "Brisk and theatrical. Says \"obviously\" and \"of course\". Brags first, helps second.", artRes = R.drawable.avatar_han, focusX = 0.6f),
    Character("dokja", "Doyun", "DOYUN", "I have read this word before. Let me tell you how it ends.",
        Color(0xFF2B2B2E), Color(0xFFF1CDB5), Color(0xFF1B1210), HairStyle.MessySpiky,
        price = 2000, minLevel = 10, personality = "Quiet, thoughtful, dry humour. The reader who has read everything.",
        voicePitch = 0.85f, voiceRate = 0.95f, pauseMs = 500,
        speechStyle = "Calm and measured. Talks in chapters, pages and endings. Understated, never raises his voice.", artRes = R.drawable.avatar_dokja, focusX = 0.45f),
)

/** The guides everyone starts with (the picker on first launch shows only these). */
val StarterCharacters = Characters.filter { it.price == 0 }

/** Guides the reader can use now: the free ones plus any bought in the shop. */
fun availableCharacters(unlockedItemIds: Collection<String>): List<Character> =
    Characters.filter { it.price == 0 || "guide_${it.id}" in unlockedItemIds }
