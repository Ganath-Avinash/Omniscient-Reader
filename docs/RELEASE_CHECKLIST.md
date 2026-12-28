# Release checklist (updated for Panel Reader, 28 December 2026)

Done by me (no accounts needed)
- [x] Release build compiles with shrinking on (R8): app-release-unsigned.apk about 50 MB since ML Kit was added, because it carries four processor versions; Play sends each phone only its own from the .aab.
- [x] Privacy policy draft, now covering Panel Reader and ML Kit: docs/PRIVACY_POLICY.md
- [x] Store listing text, Panel Reader paragraph and Data safety answers: docs/PLAY_LISTING.md
- [x] Play declarations (media projection foreground service, display over other apps, disclosure wording, video script): docs/PLAY_DECLARATIONS.md
- [x] Licences screen: WordNet, Google ML Kit, app libraries. LICENSES.md updated to match.
- [x] In-app "How to use Panel Reader" screen (opens from Panel Reader).

Still to do by me, after Panel Reader (Days 9 and 10) is merged
- [x] ML Kit dependency check: the merged release manifest has no INTERNET or other new permission (checked 28 December 2026).
- [ ] Answer the Data safety form again from the final build.
- [ ] Final release build (.aab), full tests and lint, bump versionCode and versionName.
- [ ] Take the Panel Reader screenshots and the declaration video (needs a phone).

Only you can do (I prepare, you click)
1. **Art rights (release blocker).** For every character portrait and the app icon, you need to be able to show you may publish it commercially. The portraits behind Haein and Doyun (the names are already original, the art is not) are fan art of Omniscient Reader's Viewpoint, so you need the artist's written permission, or original or licensed art instead. If an image came from an AI tool, keep that tool's terms. Fill the source and licence into LICENSES.md for each image.
2. **Play Console developer account.** One-time $25 fee, identity verification, accepting Google's developer terms. Choose personal or organisation account. Personal accounts created after November 2023 need the 12-testers rule below.
3. **Upload signing key.** Create a keystore, keep two backups outside the project, and never share or commit it. I can generate it on your PC when you ask; you choose and keep the passwords. Opt in to Play App Signing when asked.
4. **Privacy policy at a public link.** Host docs/PRIVACY_POLICY.md (a GitHub Pages or public Notion page works), put your contact email in it, and paste the link into Play Console.
5. **12 testers for 14 days.** Run a closed test: add 12 or more testers by email, each opts in and stays opted in for 14 days in a row, then apply for production access. Recruit a few extra in case some leave. Testers who leave or rejoin restart their 14 days.
6. **Final package name.** Current com.omniscientreader. It cannot change after the first upload.
7. **Play Console forms.** Paste from docs/PLAY_DECLARATIONS.md, upload the video, answer Data safety, content rating and target audience.

Not checked yet (needs a phone)
- [ ] TalkBack pass on every screen including the new guide, and Largest text size with a large phone font.
- [ ] Test the RELEASE build on a real phone (no adb until you say so; install the APK by hand).
- [ ] Panel Reader on a real page in Chrome and Webtoon after Day 9, plus a 30-minute session (Day 10 exit check).
