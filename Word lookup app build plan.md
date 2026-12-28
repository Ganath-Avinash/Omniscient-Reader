# Word lookup app build plan

Dec 21, 2026 · @Ganath Avinash

## Summary

Build a native Android app (Kotlin + Jetpack Compose) that explains any word on screen without leaving the reading app. Manhwa and novels come first, but it works on any text, including words drawn inside images.l

- **Who:** solo side project, no deadline. Ship to Google Play, and keep the code open source on GitHub.
- **Edge over Circle to Search:** one tap gives a short meaning that fits the sentence, not a full Google page. Every word is saved into a fun review loop.
- **Three ways to grab a word:** the text selection menu for normal text, a floating bubble with on-device OCR for images, and later an optional accessibility mode.
- **Working name:** Glossy (placeholder, change it freely).
- **Biggest risk:** Play Store rules on screen reading. The plan keeps v1 on the low-risk path (selection menu and screen capture with consent) and leaves accessibility mode for later.

## Core user flow

A lookup takes two taps and never leaves the reading app.

*Diagram: Every lookup lands on one card, and AI runs only when you ask (lookup flow · 2 ways in, 1 card, AI on demand)*

Normal text\
Words in images\
Select text, tap Look up\
Tap the floating bubble\
Freeze-frame and on-device OCR\
Tap the word on the frame\
Word card: offline meaning\
Need more?\
AI meaning in this sentence\
Save word with panel crop\
Word list, quiz and streaks\
yes\
no

Both ways in end on the same word card. The AI meaning is a second, optional tap, and closing the card returns the reader to the page.

## Features: MVP vs later

The MVP proves one thing: tap a word in a manhwa panel and get a useful meaning in under a second, without switching apps.

| Feature | Release | Why it is there |
| --- | --- | --- |
| “Look up” in the text selection menu (works in novel apps, browsers, Chrome) | MVP | Cheapest win: no special permission, covers all selectable text |
| Floating bubble that captures the screen, runs OCR and lets you tap a word | MVP | The core gap: words inside images |
| Offline dictionary meaning, part of speech, pronunciation (text to speech) | MVP | Instant and free, works without internet |
| “In this sentence” button: AI meaning that fits the context | MVP | Handles slang, idioms and genre terms |
| Save word with its sentence, app and time into a word list | MVP | Feeds every fun feature later |
| Word list screen with search and delete | MVP | Basic control over saved data |
| Series tags (which manhwa or novel the word came from) | v0.2 | Makes the list personal |
| Review mode, streaks, word of the day widget (see next section) | v0.2 | The fun layer that brings people back |
| Genre glossary for cultivation, murim, isekai and regression terms | v0.2 | Instant answers for the most common confusing words |
| Translate the meaning into Tamil, Hindi or another language | v0.3 | Helps readers whose first language is not English |
| Export to Anki (CSV) and backup or restore | v0.3 | Power users and open-source fans expect it |
| Optional accessibility mode: tap a word in selectable text with no screenshot | v0.3 | Faster for novels, but needs a Play Store declaration |
| Bring your own AI key, or on-device AI where the phone supports it | Later | Keeps running costs near zero |

## Fun and interactive ideas

The fun comes from one idea: every word you look up keeps the panel or sentence it came from, so review feels like rereading your favourite scenes, not studying.

**While reading (the lookup moment)**

- **Lens scan:** long-press the bubble and drag a small magnifier over the panel. Words under the lens light up, and lifting your finger opens the meaning.
- **Word drop:** when you save a word, it shrinks and drops into the bubble with a small bounce and a counter (“+1, 14 today”).
- **Two-depth card:** the card shows a one-line meaning first. Swipe up for the AI explanation in this scene, an example sentence and similar words.
- **Tone switch:** pick how the AI explains, such as “simple”, “detailed” or “like a friend”.
- **Genre badge:** terms like dantian, qi, murim or regressor get a coloured badge and a short lore card from the built-in glossary.

**Building your collection**

- **Series shelves:** words group by the manhwa or novel they came from, shown as book spines on a shelf.
- **Panel cards:** each saved word keeps a small crop of the panel around it (stored only on the phone), so the card looks like a collectible.
- **Rarity:** common words are grey cards, rare words are gold, based on word frequency lists.

**Review that feels like a game**

- **Panel quiz:** you see the original crop with the word blanked out and pick the meaning from four options.
- **Swipe review:** swipe right if you remember a word, left if not. Spaced repetition decides when it comes back.
- **Streaks and reader level:** a daily goal (for example 3 reviews), streak flames, and levels like “Apprentice” to “Grand Lexicon Master” in a cultivation theme.
- **Word of the day widget:** a home screen widget that shows one word from your own list with its panel crop.
- **Weekly recap:** a short story-style summary: words learned, top series, rarest word found.

**Sharing (optional, later)**

- **Share card:** export a word card as an image for Instagram or WhatsApp.
- **Community glossary:** readers vote on the best meaning for a term in a series (needs a backend and moderation, so last).

## Android technical approach

Screen capture plus on-device OCR is the core path, because it is the only one that reads words inside images and it avoids the accessibility API in v1.

**1. Getting the word**

| Path | How it works | Permission | Use for |
| --- | --- | --- | --- |
| Text selection menu | Register an activity for the `ACTION_PROCESS_TEXT` intent, so “Look up” appears next to Copy | None | Novels, browsers, any selectable text |
| Floating bubble + screen capture | Bubble drawn with `WindowManager` (`TYPE_APPLICATION_OVERLAY`). Tap it to take one frame through MediaProjection | “Display over other apps” + capture consent | Manhwa and any image |
| Accessibility mode (later) | `AccessibilityService` reads the text nodes under your tap | Accessibility, plus a Play declaration | Faster lookups in selectable text |

**2. Screen capture rules (Android 14 and up)**

- The user must agree before each capture session, and a consent token works only once ([Android docs](https://developer.android.com/media/grow/media-projection)).
- Capture must run in a foreground service with type `mediaProjection`.
- The user can choose to share one app instead of the whole screen. On Android 15 QPR1 and up, a status bar chip shows while capturing, and capture stops when the screen locks.
- Design choice: start one capture session when the bubble opens and keep it alive while reading, so the consent dialog appears once per reading session, not per word. Grab a single frame only when the user taps.

**3. Reading the word (OCR and hit-testing)**

- Use ML Kit Text Recognition v2 on the device. It returns blocks, lines, words (“elements”) and characters, each with a bounding box ([ML Kit docs](https://developers.google.com/ml-kit/vision/text-recognition/v2)).
- After the user taps, show a dimmed freeze-frame. The tap point is matched to the nearest word box, and the line it sits in becomes the sentence context.
- Crop and upscale the area around the tap before OCR when text is small. Manhwa fonts and speech bubbles are the main accuracy risk, so test this first.
- Clean the word: strip punctuation, rejoin hyphenated breaks, lemmatize (“cultivating” to “cultivate”) before the dictionary lookup.

**4. Getting the meaning**

- **First answer, instant and offline:** a bundled SQLite dictionary built from WordNet or GCIDE (both free to reuse; check each licence before shipping). Online fallback: the free dictionaryapi.dev.
- **Second answer, on demand:** “In this sentence” sends only the word and its sentence to an LLM. It returns short JSON: meaning in context, simple example, genre note.
- **Genre glossary:** a small hand-made JSON of about 200 common manhwa and web novel terms, checked before the AI call.
- Cache every AI answer by word + sentence, so repeat lookups are free and instant.

**5. Speed targets**

| Step | Target |
| --- | --- |
| Tap bubble to freeze-frame | under 300 ms |
| OCR on the cropped area | under 500 ms |
| Dictionary card shown | under 1 s from the tap |
| AI meaning streamed in | 1 to 3 s, only when asked |

These are targets to measure in the first spike, not tested numbers.

## Tech stack recommendation

Go native: Kotlin with Jetpack Compose. Nearly all the hard parts (overlay, screen capture, foreground service, OCR, accessibility) are Android-only APIs, so a cross-platform layer would add work without saving any.

| Option | Fits overlay, capture and OCR work | Fit for you | Verdict |
| --- | --- | --- | --- |
| Kotlin + Jetpack Compose | Full access, best docs and samples | Close to your Java, and Compose feels like React | Recommended |
| Flutter | Overlay plugins exist, but capture, OCR and services still need Kotlin through platform channels | New language (Dart) plus Kotlin anyway | Only if iOS becomes a goal |
| React Native | Same as Flutter: native modules for every core feature | Uses your JS and React skills for screens only | Not worth the bridge for this app |

**The stack**

- **App:** Kotlin, Jetpack Compose, Coroutines and Flow, Hilt for dependency injection.
- **Device features:** WindowManager overlay, MediaProjection with a foreground service, ML Kit Text Recognition v2, Android TextToSpeech, Glance for the home screen widget.
- **Data:** Room (SQLite) for the word list and AI cache, a bundled read-only SQLite dictionary, DataStore for settings, WorkManager for review reminders.
- **AI proxy:** a small FastAPI service (your strongest backend tool) that holds the API key, rate-limits per install, and returns JSON. Host it on a free or low-cost tier.
- **LLM:** any small, cheap chat model with JSON output. Keep the model name in server config so you can switch without an app update.
- **Tooling:** GitHub Actions to build and test, Firebase Crashlytics (optional) for crash reports, an MIT or Apache 2.0 licence for the repo.

## Architecture

One Android app with a small server that exists only to keep the AI key safe.

*Diagram: Everything runs on the phone except the AI call (app architecture · 8 parts on the phone, 1 small server)*

On the phone (Kotlin app)\
Your server\
Selection menu · Look up next to Copy\
Floating bubble · Overlay that starts capture\
Capture and OCR · MediaProjection, ML Kit v2\
Lookup engine · Clean word, glossary, cache\
Offline dictionary · Bundled SQLite (WordNet)\
Word card · Meaning, AI button, save\
Room database · Words, crops, AI cache\
Review loop · Quiz, streaks, widget\
AI proxy · FastAPI, key, rate limit\
LLM API · Short JSON answer\
word + sentence, on tap

The lookup engine is the centre: it cleans the word, checks the genre glossary and the cache, then the offline dictionary. Only the word card’s AI button reaches the server.

**Code layout (Gradle modules)**

- `app`: Compose screens, navigation, first-run permission flow
- `overlay`: bubble, capture foreground service, freeze-frame view
- `ocr`: ML Kit wrapper and tap-to-word matching
- `lookup`: word cleaning, glossary, dictionary access, AI client
- `data`: Room entities (Word, Sighting, AiCache, ReviewState) and repositories
- `server/` (separate folder): FastAPI proxy with one endpoint, `POST /explain`

## Privacy, cost and Play Store risks

Screenshots never leave the phone. Only a word and its sentence go to the AI, and only when the user taps “In this sentence”.

**Privacy rules to build in**

- OCR runs on the device. Freeze-frames are deleted after the lookup; only the small panel crop of a saved word is kept, and only on the phone.
- Capture stops when the bubble is closed. Never capture in the background.
- No ads or tracking SDKs. A plain privacy policy page and an honest Data safety form in Play Console.
- The AI proxy stores nothing beyond rate-limit counters.

**Running cost**

- Dictionary, OCR and text to speech are free and on-device.
- AI calls are the only real cost. Keep it low with the cache, the genre glossary, short prompts, and a daily cap per install (for example 30 AI lookups).
- Open-source builds can offer “bring your own API key”, so heavy users pay for their own use.

**Play Store risks**

| Risk | What the rule says | How the plan handles it |
| --- | --- | --- |
| Accessibility API | An app that is not an accessibility tool must file a declaration, show an in-app disclosure with clear consent, and send a video of that flow ([Play policy](https://support.google.com/googleplay/android-developer/answer/10964491)) | Not in v1. Add it later as an opt-in mode with the disclosure screen built first |
| Screen capture | Consent each session, foreground service, status bar chip | Normal Android flow; explain it on a first-run screen |
| Display over other apps | The user turns it on in system settings | First-run screen with a clear “why” and a settings button |
| Review for a new developer account | New personal accounts usually need a closed test with testers before going public | Recruit classmates for the test early. Check the current tester rules in Play Console |

Publishing on Google Play needs a one-time developer registration fee. F-Droid is a free, open-source-only store and a good second home for the app.

## Milestones and build order

Build the riskiest piece first: reading a word off a real manhwa panel. Start after the India AI Open build is in on Dec 27, and keep it light around the EY Techathon idea deck due Jan 17. Sizes are rough guesses in free weekends.

1. **Spike: OCR on a panel (1 weekend).** A bare Compose app loads saved manhwa screenshots, runs ML Kit, and highlights the word you tap. Done when 9 of 10 test taps pick the right word on 20 screenshots from different series.
2. **Selection menu lookup (1 weekend).** “Look up” in the text menu opens a card with the offline dictionary meaning and pronunciation. Done when it works in Chrome and one novel app.
3. **Bubble and capture (2 weekends).** Overlay bubble, capture service, freeze-frame, tap a word, card. Done when a full lookup inside a webtoon app takes under a second on your phone.
4. **AI meaning (1 weekend).** FastAPI proxy, “In this sentence” button, cache, daily cap. Done when slang and genre terms get a correct short answer.
5. **Word list (1 weekend).** Save with sentence and panel crop, list screen, search, delete. Done when this is your own daily reading tool.
6. **Fun layer, v0.2 (2 to 3 weekends).** Word drop, series shelves, panel quiz, swipe review, streaks, widget, genre glossary.
7. **Release prep (1 to 2 weekends).** First-run permission screens, privacy policy, Data safety form, store listing and screenshots, closed test with classmates, public GitHub repo with a README and demo GIF.
8. **v0.3 and later.** Translation, Anki export, backup, optional accessibility mode, bring your own key.

**Done well looks like:** you use it daily while reading, a few friends keep using it after a week, and the repo is a strong portfolio piece with a demo video.
