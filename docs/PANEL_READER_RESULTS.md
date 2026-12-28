# Panel Reader: Days 9 and 10

## Measured on the PC (28 December 2026)
- Clean-up, given perfect reading of all 119 sample boxes and the full dictionary: 0 boxes damaged.
- Release manifest: no INTERNET or ACCESS_NETWORK_STATE. Sample panels are not in the release build.
- ML Kit library supports 16 KB memory pages on the 64-bit versions (a Play requirement).

## Not measured yet: needs the phone
ML Kit does not run on a PC, so accuracy and speed are unknown until the in-app test is run.
Run it from Android Studio: Easy Read, Panel Reader, "Reading test (test build only)". It takes the 119 boxes cut from the
46 screenshots (109 clean, 3 small text over art, 7 sound effects) through the real engine. "Copy results" copies the report.

| | Target | Result |
| --- | --- | --- |
| Clean text, words right | 95% | |
| Small text over art | reported only | |
| Sound effects | reported only | |
| Time per box, reading and lookup | under 1500 ms | |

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
