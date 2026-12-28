# Licences and credits

| Item | Source | Licence | Notes |
| --- | --- | --- | --- |
| App icon artwork (`src/icon/icon.png`) | Supplied by Luna | Luna to confirm she owns or may publish it | If it came from an AI image tool, check that tool's terms for commercial use |
| Reading-buddy portraits (`src/easyread_red_avatars/char (1-4).jpg` = Sora, Rin, Kai, Anonymous) | Supplied by Luna | Luna to confirm source and commercial-use terms | Unknown origin; keep the tool or artist name here once known |
| Fonts | Android system sans-serif | Platform | Atkinson Hyperlegible / OpenDyslexic planned for Day 6: check licence before bundling |
| Sounds | None yet | n/a | |
| Dictionary | WordNet 3.0 | Princeton WordNet licence (permissive) | Full text in the app, see below |
| Text recognition | Google ML Kit text recognition (bundled model), added in Panel Reader Day 9 | ML Kit Terms of Service (not Apache 2.0) | See below |
| Libraries | AndroidX, Jetpack Compose, Room, DataStore, Navigation | Apache 2.0 | Shown in the app under About and licences |

**Release blocker (decide before Play):** the source and licence of the 4 buddy images are unknown. Before a public release, replace any image whose origin you cannot show, or ship privately.

## WordNet 3.0 (dictionary data)
- Source: https://wordnetcode.princeton.edu/3.0/WordNet-3.0.tar.gz (Princeton University). Licence: `app/src/main/assets/licenses/wordnet.txt`, shown in the app under Settings, About and licences.
- Licence terms in short: free to use, copy, modify and distribute, for any purpose including commercial, at no charge, as long as the copyright notice and the licence text stay with every copy (including our modified `dictionary.db`), and Princeton's name is not used to advertise the app. No warranty.
- What we changed: reformatted into SQLite (`tools/build_wordnet_dictionary.py`), keeping one meaning per single word and part of speech, plus usage counts and irregular forms.

## Google ML Kit text recognition (Panel Reader)
- Use: reads the text in the box the person selects. Use the bundled model (`com.google.mlkit:text-recognition`), so it works offline and no model is downloaded.
- Licence: the ML Kit SDK and its models are governed by the ML Kit Terms of Service, https://developers.google.com/ml-kit/terms, not Apache 2.0. The terms bar reverse engineering of the models and say they incorporate the Google APIs Terms of Service. Using it in a free app, including commercially, is allowed under those terms; read them once before release.
- Data: the terms say image processing happens fully on the device and images are not sent to Google, and that the APIs also send performance and usage metrics to Google. With no INTERNET permission in the final manifest nothing can be sent; see docs/PLAY_DECLARATIONS.md section 5.
- Credit: shown in the app under About and licences ("Reading text in pictures"). The app text is already in `LicensesScreen.kt`; if the Day 9 work does not end up using ML Kit, remove that card and this section.
- Check on each ML Kit version bump: the terms link above, and the artifact's licence in the Maven POM.

## Shop guide portraits (Haein, Doyun; ids `han`, `dokja`)
Supplied by Luna (`src/easyread_red_avatars/Han sooyoung.jpg`, `Dokja.jpg`). These are fan-art magazine covers of characters from *Omniscient Reader's Viewpoint*. Artist and rights holder unknown. Same release blocker as the other portraits: before a Play Store release (the in-app names are already original, Haein and Doyun) the artwork needs the artist's permission or replacement with original or licensed art.

## Test pages (`src/panels`)
The 40 to 50 screenshots in `src/panels` are other people's webtoon and manga pages, used only to measure reading accuracy on Luna's own computer. Small cut-outs of them are packed into DEBUG builds only (`app/src/debug/assets/panels`, for the in-app reading test), so never share a debug APK. They are not in the release build, and must not appear in store screenshots, a public repository or a public download. Keep `src/panels` out of any public copy of the project.
