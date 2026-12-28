# Panel Reader: Days 9 and 10

## Measured on the PC (28 December 2026)
- Clean-up, given perfect reading of all 119 sample boxes and the full dictionary: 0 boxes damaged.
- Release manifest: no INTERNET or ACCESS_NETWORK_STATE. Sample panels are not in the release build.
- ML Kit library supports 16 KB memory pages on the 64-bit versions (a Play requirement).

## Measured on the phone (28 December 2026)
Luna ran the in-app Reading test on a Motorola Moto G54 5G, Android 15. It takes the 119 boxes cut from the 46 screenshots
(109 clean, 3 small text over art, 7 sound effects) through the real engine.

| | Target | Result |
| --- | --- | --- |
| Clean text, words right | 95% | **98.5%** (872 of 885), 9 extra words |
| Clean text, hard words answered | reported only | 98.0% (145 of 148) |
| Small text over art, words right | reported only | 65.2% (15 of 23), 4 extra words, from only 3 boxes |
| Sound effects, words right | reported only | 0% (0 of 7): hand-drawn lettering is not read at all |
| Time per box, reading and lookup | under 1500 ms | typical 69 ms, 95% within 154 ms, slowest 188 ms |
| Loading the model, once | reported only | 218 ms |

The second pass ran on 18 of the 119 boxes and raised clean text from 98.4% to 98.5%.
The times leave out taking the screenshot. "Read all" on a full screen was not measured.

What went wrong on clean text (12 of 109 boxes):
- Apostrophe lost: 3 boxes. For "can't" this matters, because "cant" is also a dictionary word with another meaning.
- A closing square bracket read as a J on the end of the last word: 2 boxes. The word was then not found.
- Words read correctly but put in the wrong order: 2 boxes. Only the sentence line is affected, not the meanings.
- A very short word missed: 2 boxes. No effect on meanings.
- One letter missing inside a word: 1 box. The word was not found.
- Two short words run together: 1 box.
- A stutter counted as one word instead of two: 1 box. Harmless.

**Fixed afterwards, not yet measured again on the phone:** the lost apostrophe in words such as "can't", "won't" and "she's"
("its" stays as read, because it is a word too), the J from a closing bracket, "if I" run together, and the word order.
Left alone on purpose: missing or wrong letters, because a guess could show a confident wrong meaning, and sound effects.

To run it again: Easy Read, Panel Reader, "Reading test (test build only)". "Copy results" copies the report, which quotes
the comic, so keep the report itself out of the repository.

All samples come from one series, so a good score here does not prove the same for other lettering styles.
The time from lifting your finger to seeing the answer is shown at the bottom of the answer card in test builds.

## Phone checklist
1. Bubble, box around a speech bubble: the answer appears beside the box, hardest words first.
2. Tap a word: full meaning, Hear, the guide's line in the guide's voice. Save gives XP and coins; the word is in Words.
3. Tap one word instead of drawing a box. Tap Read all.
4. Draw a box that cuts slightly through the edge letters: the words are still whole.
5. Box around a picture with no text: "No text found". Try again works.
6. Turn the phone while the picture is frozen: it closes cleanly. Back goes from a word to the list, then closes.
7. Lock the phone and unlock: the bubble is still there or a "paused" notification brings it back.
8. Switch off "Show over other apps" while the bubble is on: a message, no crash.
9. Largest text, high contrast and reduced motion: the card stays readable and the buttons stay visible.
10. Read for 30 minutes: no crash, the phone is not hot, battery use looks normal.
