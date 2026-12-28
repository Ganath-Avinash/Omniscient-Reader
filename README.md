# Easy Read

An offline Android app that explains words while you read. Select a word in any app, or draw a box over the text in a manga or webtoon panel, and get the meaning straight away. Saved words build a streak, XP and coins, with manga-style guides cheering you on.

- **Look up:** select a word anywhere, tap Look up, and a paper-style card shows the meaning.
- **Panel Reader (Android 10+):** a floating bubble. Tap it, then drag a box over a panel or tap one word.
- **Guides:** six characters, each with their own lines and voice.
- **Private:** no account and no internet permission. Text is read on the phone.

Built with Kotlin and Jetpack Compose. Needs Android 8.0 or newer. Not on Google Play yet.

## Run it
Open this folder in Android Studio, let Gradle sync and press Run. From a terminal:
```
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

## Not in this repository
The sample panels behind the in-app "Reading test" and the UI reference images belong to other people, so they stay on the developer's computer. The app builds without them; only that test has nothing to read.

## More
- [Panel Reader results and phone checklist](docs/PANEL_READER_RESULTS.md)
- [Release checklist](docs/RELEASE_CHECKLIST.md) and [privacy policy draft](docs/PRIVACY_POLICY.md)
- [Licences and credits](LICENSES.md). The character portraits still need cleared rights before a public release.
