# Easy Read

Android reading helper: select a word anywhere, see a paper-style meaning popup, build a streak.
Kotlin + Jetpack Compose. See `docs/` for user stories and Day 1 checks, `src/ref/` for the UI references.

Open this folder in Android Studio, let Gradle sync, press Run.

- Day 2: `docs/DAY2.md` (lookup and paper popup). Day 3: `docs/DAY3.md` (save, dashboard, streak).

## Build and test from a terminal
```
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat --offline :app:testDebugUnitTest :app:assembleDebug
```
The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
- Rewards idea (not built): `docs/XP_AND_REWARDS.md`.
