# Feature: character voices and personalities (scheduled for Day 4)

Each buddy gets a personality (how they talk) and a voice (how they sound).

## Personality (text), Day 4
- `Character.personality` holds a one-line brief; each buddy has a lines file (JSON) with 6 situations:
  greeting, word of the day, word saved, "I know this", streak milestone (3, 7, 30, 100), missed day (gentle, no shaming).
- Lines use `{word}` and `{meaning}` slots, as in the opening scene.
- Sora: calm, sleepy, gentle. Rin: cool, music-loving, short sentences. Kai: upbeat, turns words into beats. Anonymous: mysterious, dry, short riddles.

## Voice (audio)
- **Day 4, free and offline:** Android `TextToSpeech` with a per-character pitch and speed (`voicePitch`, `voiceRate`, already in `Character`). Same engine as the pronunciation button, no licence issues. The voice itself depends on the phone's installed TTS voices, so characters sound different but not identical on every phone.
- **v1.1, recorded or generated clips:** short voice lines per character. Only with a voice whose rights are clear: your own recording, a voice actor with a written release, or an AI voice tool whose terms allow commercial app use. Never imitate a real person's or a famous character's voice.
- Settings: "Character voice" on/off, and the voice never plays automatically when Reduced motion or "Haptics and sound" is off.
- Accessibility: every spoken line is also shown as text.

## Done when
Pick Sora and Anonymous: their greeting lines and voices clearly differ.


---

## Update: Day 4 rewrite, "sounds less botish" pass

**The cast** (all original; Haein and Doyun are "inspired by" a kind of reader, with no official names or art in the store build):

| Guide | Personality | How they talk | Voice (pitch / speed / pause) |
|---|---|---|---|
| Sora | Calm, sleepy, gentle | Soft, trails off with "...", "mm", no exclamation marks | 0.95 / 0.9 / 450 ms |
| Rin | Cool, deadpan, secretly kind | Short flat sentences, "okay", "yeah", hides praise behind a shrug | 1.10 / 1.0 / 150 ms |
| Kai | Upbeat, loud, loyal | Fast and hyped, "yo", "fam", beat and drop | 1.00 / 1.1 / 100 ms |
| Anonymous | Mysterious, dry-humoured | Cryptic short lines, long dramatic gaps | 0.80 / 0.95 / 650 ms |
| Haein (shop, id `han`) | Confident, playful, brags first and helps second | "obviously", "of course", theatrical | 1.05 / 1.1 / 250 ms |
| Doyun (shop, id `dokja`) | Quiet, bookish, dry humour | Talks in chapters, pages and endings | 0.85 / 0.95 / 500 ms |

Why it sounded botish before: lines had no contractions ("Do not drop it now"), every guide used the same sentence shape, and
no one ever talked about the word being looked up. Now lines (with an occasional fourth-wall wink, as planned early on) use contractions and small reactions, each guide keeps their
own habits (`Character.speechStyle`), and there are three new moments: `WORD_INTRO` (shown in the word popup, says the word),
`WORD_SAVED`, `WORD_KNOWN`.

**Spoken delivery.** `SpeechEngine.speakLine` speaks a whole line sentence by sentence with the guide's `pauseMs` of silence between sentences, on top of their pitch and speed. The opening greeting and the new "hear the guide explain" button in the word popup use it (intro line, then the meaning).

**Rules for writing more lines:** contractions; one reaction word at most per line; keep to the guide's `speechStyle`; Home-bubble lines stay under 40 characters; guides DO break the fourth wall now and then (they know they live in the reader's phone, screen and notifications), each in their own way and only in GREETING, REMINDER, WORD_INTRO and WORD_SAVED; use `{word}` only in `WORD_INTRO` lines. `CharacterVoiceTest` checks these.

**Ids kept on purpose:** `han` and `dokja` keep their ids so anyone who already bought those guides (shop items `guide_han`, `guide_dokja`) keeps them. Only the display names changed. The two portraits are still fan art and still a release blocker (see LICENSES.md).
