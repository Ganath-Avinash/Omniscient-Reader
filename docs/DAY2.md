# Day 2: lookup and the paper popup

## What exists
- `data/dictionary/Morphy.kt`: base-form rules (running to run, studies to study, hoping to hope).
- `data/dictionary/LookupEngine.kt`: cleans the selection, tries irregular forms then rule forms, returns Found / NotFound / Empty / TooLong.
- `data/dictionary/SqliteDictionary.kt`: reads the bundled `assets/dictionary.db` (copied once to app storage).
- `ProcessTextActivity.kt`: the "Look up" entry in other apps' text-selection menu.
- `ui/popup/PaperPopup.kt`: paper, torn edge, folded corner, tape, wavy underline, hard shadow, tilt, unfold.
- Save and "I know this" write to Room (`word`, `sighting`).
- - `tools/morphy_prototype.py`: Python twin of the rules (checks pass against the real dictionary). Keep in step with `Morphy.kt`.

## Dictionary: WordNet 3.0 (done)
- 82,730 words, one meaning and example per word and part of speech (most common first), 10.4 MB, built by `tools/build_wordnet_dictionary.py` from the Princeton download.
- When a word and its base form both exist ("stopped" and "stop"), the base wins if it is at least 8 times more common; otherwise the word itself ("morning", "building").
- Licence verified from the downloaded file: see `LICENSES.md`. The licence text is shown in the app (Settings, About and licences).
- Known limits: no sentence context (Android gives only the selected word), so a word with many meanings shows its most common one.

## Manual test (after rebuild)
1. Open Chrome on any article, long-press a word, tap the three-dot menu if needed, choose **Look up**.
2. Expect: paper popup, meaning, example. Tap the speaker to hear it. Try Save, then I know this, then Close.
3. Try: a word with a capital or quotes, "running", "mice", a made-up word, two words selected.
4. Reduced motion on (gallery switch): popup fades only.
5. Timing: Logcat, filter `EasyReadLookup`. Expect under 300 ms after the first lookup (the first one also copies the dictionary file).
