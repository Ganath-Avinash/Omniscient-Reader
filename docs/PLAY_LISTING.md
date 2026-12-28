# Google Play listing (draft)

**App name:** Easy Read
**Short description (80 max):** Tap any English word, or box a manga panel, and see its meaning. Streaks and XP.
**Category:** Education. **Price:** Free. **Contains ads:** No.

**Full description:**
Easy Read turns every unknown word into a small win.

Select a word in any app, tap Easy Read, and a paper popup shows its meaning, examples and pronunciation.

Reading manga or webtoons? Turn on Panel Reader. A small bubble floats over your reading app. Tap it, drag a box over the text you cannot read, and Easy Read shows the meaning of the words inside. Panel Reader uses text recognition that runs on your phone, and the screen picture is never saved or sent.

Save words, keep a daily streak, earn XP and coins, and unlock new reading guides and popup papers. Works offline. No accounts, no ads, no tracking.

**Why the description matters:** Play requires a sensitive permission's core feature to be described prominently in the listing. Panel Reader (floating bubble, one screenshot when tapped, on-device text recognition) is that feature, so keep the Panel Reader paragraph in every release that has it.

**Data safety form (answer again for the final build):**
- Does the app collect or share user data? No, provided the final merged manifest has no INTERNET permission and no analytics. See "Open questions" in docs/PLAY_DECLARATIONS.md about ML Kit metrics.
- Panel Reader's screen pictures are processed only on the device, kept in memory, never stored or transmitted, so they are not "collected".
- Delete request: data stays on the phone; Clear storage or uninstall removes it.

**Content rating:** Everyone (answer the questionnaire honestly, no violence or user content).
**Target audience:** 13+ recommended for the first release.
**Privacy policy link:** the hosted version of docs/PRIVACY_POLICY.md (required).

**Screenshots needed (phone, at least 2):** Home, popup, Streak, Shop, Levels, and Panel Reader (bubble over a reading page, then the meanings). Take them from the final build in light and dark. Do not publish other people's manga pages in screenshots: use a page you may publish, or a blank mock page with sample text.
**Graphics needed:** 512x512 icon (from src/icon/icon.png), 1024x500 feature graphic.
