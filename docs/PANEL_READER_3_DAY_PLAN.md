# Easy Read: Panel Reader, the 3-day build plan (Days 8 to 10)

**What it is.** While reading in Webtoon, Chrome or any reader app, a floating icon is always one tap away. Tap it, drag a box over some text, and the meanings of the words appear right there. Everything runs on the phone, with no internet, and nothing is saved or uploaded.

**Where it sits.** After the 7-day base plan (Days 5 to 7 still to come). The Play Store release moves to after Day 10, so it ships with the Panel Reader built in.

**Promise and honesty.** "Perfectly reliable" is the aim, so every day ends with a measured exit check, not a feeling. Where a limit exists (apps that block screenshots, stylised lettering) the app says so plainly, and this document says so too.

---

## The experience we are building
1. First time only: one setup screen with two big buttons (allow "display over other apps", allow notifications), then **Start reading**.
2. A small bubble floats over any app. Drag it anywhere; it snaps to the edge and fades when idle.
3. **Tap the bubble** (the screen is captured), **drag a box** over the text.
4. A paper popup appears next to the box: the hard words with a one-line meaning and a speaker button. Tap a word for its full entry, then Save (XP and coins as usual).
5. Tap outside or swipe to close. The bubble is ready again.

Target: **two gestures** from "I want to know this" to the answer, under **1.5 seconds** for the answer.

---

## Day 8: Capture (get a correct picture of the right text, every time)

### Build
- **Bubble service**: a foreground service showing a draggable overlay icon (overlay permission). Edge snapping, fade when idle, long-press to hide, quick-settings tile and a notification button to bring it back.
- **Setup flow**: first-run screen, permission checks, deep links to the exact system settings page, clear wording if the user says no.
- **Screen capture session** with MediaProjection: starts from "Start reading", stays alive while the bubble is on, takes a single frame when the bubble is tapped, never records video, never writes to storage.
- **Selection overlay**: dim the screen, drag a box, resize handles, confirm by letting go. Crops the captured frame to the box (accounting for status bar, navigation bar, notch, rotation, screen density).
- **Blocked-app detection**: if the capture is blank or black (apps that forbid screenshots), show "This app doesn't allow screenshots" instead of failing silently.
- **Settings**: Panel Reader on/off, bubble side, size and opacity.

### Test
- Unit tests: crop maths for every rotation and a notch, snapping logic, permission state machine.
- On your phone (adb installs, with your OK): bubble stays over Chrome and Webtoon after screen off and on, rotation, split screen, app switching.
- Stress: 50 captures in a row, memory flat; kill and restore the app mid-session.

### Exit check (must all be true to start Day 9)
- A correct crop in 50 of 50 tries, in both Chrome and Webtoon.
- No crash and no leaked memory over the 50 captures.
- Blocked-capture case shows the plain message.

---

## Day 9: Reading engine (turn the picture into correct answers)

### Build
- **Text reading (OCR)**: Google ML Kit on-device text recognition (bundled model, no internet). The model is loaded once and kept warm.
- **Image preparation**: enlarge small text, boost contrast, a second pass for white-on-dark text, keep the better result.
- **Word clean-up**: join broken lines and hyphens, strip punctuation and stray symbols, split run-together words, drop obvious noise, keep apostrophes ("don't").
- **Lookup**: every word goes through the existing dictionary and inflection rules (stopped to stop, dogs to dog).
- **Answer popup**: placed beside the box, never covering it; shows the hard words first, using word frequency (common words like "the" are hidden unless tapped); tap for the full entry; speaker button; Save, XP and coins hook into the existing system.
- **Fallback**: if no text is found, say "No text found. Try a bigger box", and let the user tap a single word.
- **Speed**: measure each stage; the full path from letting go of the box to the answer must stay under 1.5 s on your phone.

### Accuracy test (the key to "reliable")
- You provide 40 to 50 screenshots in `src/panels/`: Webtoon, Chrome, different fonts, speech bubbles, text on busy art.
- I mark what the text really says, run the reader on every image, and report: words read correctly, words found in the dictionary, and time taken.
- Tune the preparation steps until clean text reaches **95% or better**. Results for stylised or hand-lettered fonts are reported separately and honestly.
- Failing images are saved as a regression set, so later changes can never make them worse without a test failing.

### Exit check
- Accuracy numbers written down in `docs/PANEL_READER_RESULTS.md`, with the 95% target met on clean text.
- Median answer time under 1.5 s.
- A saved word from the Panel Reader shows up in Words, gives XP and counts for the streak.

---

## Day 10: Reliability, ease of use and release readiness

### Build
- **Failure paths**: permission revoked, capture session expired, phone short of memory, app killed in the background, rotation during selection, no text, dictionary not ready. Each gives a clear message and recovers without restarting the app.
- **Battery and memory**: idle cost near zero; frame released immediately after the crop; checked on a longer session.
- **Ease of use**: bubble never covers page controls by default; resizable box; nearest-text snapping when the box is slightly off; big touch targets (48 dp or more); works at all three text sizes, high contrast and Reduced motion; labelled for screen readers.
- **Polish**: gentle open and close animation, haptic tick when the box is captured (optional), consistent manga styling with the rest of the app.
- **Play Store requirements**: overlay and screen-capture declarations, a short privacy statement ("images never leave your phone and are never saved"), the foreground-service justification. These need your Play Console account.
- **Docs**: user guide screen inside the app ("How to use Panel Reader"), LICENSES updated for ML Kit.

### Test
- Full unit test suite plus new Panel Reader tests, lint, and a clean release-mode build.
- A real reading session: 30 minutes of normal reading on your phone with no crash.
- Re-check every older feature: lookup popup from Chrome, saving, streak, shop, reminder, opening scene.

### Exit check (go or no-go for release)
- All tests pass; lint has no errors; no crash in the 30-minute session.
- Every day-8 and day-9 exit check still holds.
- Remaining known limits listed plainly in the app's help screen.

---

## Risks and how we handle them
| Risk | Plan |
|---|---|
| Some apps block screenshots | Detect and tell the user; nothing else is possible |
| Stylised or tiny lettering reads poorly | Prepare the image, measure, report honestly; offer "tap a word" as a fallback |
| Android asks for capture approval every session | Make the session start one tap; keep it alive while the bubble is on |
| Overlay and capture are sensitive permissions on Play | Prepare the declarations and privacy text on Day 10; screenshots are never stored or sent |
| Phone kills the background service to save battery | Foreground service with a clear notification; recover cleanly if killed |
| Dictionary is English only | Plan covers English text. Korean or Japanese would be a separate later project |

## What I need from you
1. About 40 to 50 screenshots of pages you actually read, in `src/panels/` (more is better).
2. Your phone's Android version.
3. A yes to download ML Kit (a few MB, through Gradle).
4. A yes to install test builds on your phone with adb.
5. Later, for release: a Google Play Console account (one-time $25 fee) and 12 testers.
