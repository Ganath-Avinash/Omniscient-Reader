# Panel Reader: 3-day plan (Days 8 to 10), after the 7-day base plan

Release (old Day 7) moves to after Day 10. Goal: from Webtoon, Chrome or any reading app, tap a floating icon, drag a box over some text, and get the meaning of its words right there, reliably.

## How it works (the design)
1. **Floating bubble**: a small draggable icon that stays on top of other apps ("display over other apps" permission). Tap it to start a selection.
2. **Screen capture**: Android's MediaProjection takes one screenshot of the screen when you tap. The user approves once per reading session (Android 14 and later ask each session). A small "Easy Read is ready" notification shows while the session is on. No screenshot is ever saved or uploaded.
3. **Draw a box** over the text. The screenshot is cropped to the box.
4. **On-device text reading (OCR)**: a bundled model (Google ML Kit text recognition, no internet) reads the words in the box. Light clean-up first: enlarge, boost contrast, handle white-on-dark text.
5. **Answer**: a paper popup appears near the box listing the hard words with meaning and a speaker button; tap any word for its full entry. Save and XP work as in the main app. Uses the same dictionary, so it is fully offline.

"Local model" here means the OCR model. Explaining whole sentences would need a language model (hundreds of MB, slow on many phones), so it is not in these 3 days; it can be a later option.

## Day 8: capture
- Floating bubble service with permission flow (overlay, notifications), a short first-run guide, on/off in Settings.
- MediaProjection session, foreground service, one-tap screenshot, drag-to-select box, crop.
- Handles rotation, status/navigation bars, different screen sizes.
- Detects apps that block screenshots (black capture) and says so plainly instead of failing silently.
- Done when: bubble stays over Chrome and Webtoon, a box gives a correct crop every time, 50 captures in a row without a crash.

## Day 9: reading engine
- ML Kit OCR on the crop, with image clean-up and a second pass for inverted text.
- Word grouping, hyphen and punctuation clean-up, then lookup through the existing dictionary rules.
- Answer popup near the selection; "hard words" highlighting using word frequency; save, speak, XP.
- **Accuracy test**: Luna supplies 40 to 50 real screenshots (Webtoon, Chrome, different fonts and speech bubbles). I measure how many words are read correctly and found in the dictionary, and tune until it is high on clean text (target 95% or better). Hand-lettered or stylised fonts may be lower; those results will be reported honestly.
- Speed budget: under 1.5 seconds from letting go of the box to the answer. Model kept warm.
- Done when: the test set meets the targets and the numbers are written down.

## Day 10: reliability and polish
- Failure paths: permission taken away, session expired, phone low on memory, app killed in the background, rotating mid-selection, no text found.
- Battery and memory check; the bubble costs nothing when idle.
- Bubble settings: side, size, opacity; apps where it hides.
- Accessibility (labels, large text), Reduced motion and high contrast respected.
- Play Store requirements for overlay and screen capture: declarations, privacy text ("images never leave your phone, never saved"). These need your Play Console account.
- Full re-run of every unit and device test; go or no-go checklist for release.
- Done when: a full day of real reading on your phone with no crash, and every earlier feature still works.

## Honest limits
- Some apps block screen capture. Then nothing can be read from them; we show a clear message.
- OCR is very good on clean text and weaker on stylised or very small lettering. "Perfect" is not promised; measured accuracy is.
- Android may ask for screen-capture approval each session; this is a system rule.
- Korean or Japanese text needs different dictionaries. This plan is for English text.

## What I need from Luna
1. About 40 to 50 screenshots of pages you actually read, in `src/panels/`.
2. Your phone's Android version.
3. A yes to download ML Kit (a few MB, via Gradle) and a yes to install test builds on your phone with adb.

## Ease of use (requirements, added at Luna's request)
- **One tap to start, one drag to read.** From the bubble: tap, drag a box, answer. No menus in between. Target: 2 gestures.
- **Setup once.** A single first-run screen walks through the two permissions with big buttons and a "Start reading" at the end; after that the bubble comes back by itself (quick-settings tile and a notification button as backups).
- **Drag the bubble anywhere**; it snaps to the screen edge and fades when idle so it never blocks the page. Long-press to hide it.
- **Forgiving selection**: the box can be resized after drawing; the nearest text is picked up even if the box is a little off; tap a word directly as a fallback.
- **Answer where you look**: the popup appears next to the box, never covers the selected text, and closes with a tap outside or a swipe.
- **Big touch targets** (48 dp or more), readable at the three text sizes, works with high contrast and Reduced motion, and labelled for screen readers.
- **Plain error messages** that say what to do ("This app doesn't allow screenshots", "No text found: try a bigger box").
- **Fast**: answer in under 1.5 seconds.
