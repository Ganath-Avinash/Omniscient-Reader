# Day 3: save, dashboard, streak

## What exists
- `data/progress/StreakEngine.kt`: the streak rules as pure functions (14 unit tests in `StreakEngineTest.kt`; Python twin `tools/streak_prototype.py` passes 15/15).
- `data/progress/ProgressRepository.kt`: saving a new word updates today's day log and, the moment the goal is first met, the streak.
  The day's goal is fixed when its first word is saved, so a goal change applies from tomorrow.
- Screens: Home dashboard (ring, buddy, week bars, recent words), Words list, Streak (calendar), Settings (goal, buddy, appearance link).
- Bottom bar: Home, Words, Streak, Settings. First launch shows the picker; after that the app opens on Home.
- Settings has a "Testing (beta)" section (debug builds only): add a test word, clear progress.

## Rules decided while building (tell me if you want them different)
- Only **newly saved** words count toward the goal. Re-saving a word, or tapping "I know this", does not.
- If a gap is longer than your freezes can cover, the streak restarts at 1 and the freezes are kept (they are only spent when they save a streak).
- Midnight is the phone's local midnight.

## Manual test (after rebuild)
1. Settings, Testing: tap "Add a test word" 3 times. Home ring fills; at 3 of 3 the streak shows 1.
2. Words tab lists them; the speaker button reads a word with your guide's voice.
3. Streak tab: today is filled on the calendar.
4. Chrome: look up and save a word from the starter dictionary (e.g. "lantern"); it appears on Home.
5. Streak days across real days can only be seen by waiting; the rules are covered by the unit tests.
