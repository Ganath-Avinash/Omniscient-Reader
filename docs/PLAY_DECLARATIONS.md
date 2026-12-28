# Play Console declarations for Panel Reader (draft, ready to paste)

Rules checked on 28 December 2026 against Google's Play Console Help pages (links at the bottom). Re-read the live form when you fill it in: Google changes these.

## 1. Foreground service type: Media projection (`FOREGROUND_SERVICE_MEDIA_PROJECTION`)

Where: Play Console, your app, Policy and programs, App content, Foreground service permissions, Manage.

**Is it needed?** Yes. The manifest declares `foregroundServiceType="mediaProjection"` on `.reader.PanelReaderService`, and the app targets Android 16 (API 36).

**Task description (paste):**
> Easy Read's Panel Reader feature lets a person read manga and webtoons in other apps. The user starts it from inside Easy Read, approves Android's own screen capture dialog, and a small bubble floats over their reading app. Only when the user taps the bubble, the app captures one still frame of the screen through MediaProjection, so the user can drag a box over text they want explained. The frame is processed on the device with on-device text recognition, kept in memory, and discarded when the user closes the selection. It is never saved or sent. The foreground service keeps the bubble and the user's approved capture session alive while they read, and shows an ongoing notification with Hide and Turn off buttons. It stops when the user turns it off.

**Why a foreground service is needed:** The bubble must stay on screen over other apps, and a MediaProjection session must run inside a foreground service of type mediaProjection on Android 14 and newer.

**Video to record (Play asks for a video showing the user starting the feature):**
1. Open Easy Read, go to Panel Reader.
2. Show "Show over other apps" being switched on in Android settings.
3. Tap Start reading, and show Android's screen capture dialog with the user choosing to share.
4. Show the bubble and the notification with Turn off.
5. Open a reading app, tap the bubble, drag a box, show the meanings.
6. Close the selection, then tap Turn off in the notification.
Use a blank or self-made page, not someone else's manga. Upload it as an unlisted YouTube link or a file.

**Honest risk:** Play's help page describes this type with the example "project media to non-primary display or external devices, including streaming or recording". Panel Reader uses it for single-frame capture of the user's own screen. That is a legitimate use of the API and it is user-initiated and visible, but a reviewer may question it. If the declaration is rejected, the fallbacks are (a) Android's accessibility screenshot API, which brings much stricter accessibility policy rules and is not recommended, or (b) dropping capture and using only the text-selection "Look up" flow. Ask for an appeal with the video before changing the design.

## 2. Display over other apps (`SYSTEM_ALERT_WINDOW`)

Google's sensitive-permissions policy says special permissions of this kind must be granted by sending the user to Android's settings page, and the app must stay usable if the user says no. The app already does both: it opens `ACTION_MANAGE_OVERLAY_PERMISSION`, and Look up through the selection menu works without it.

If Play Console shows a justification box for it, paste:
> The floating bubble of Panel Reader is drawn over the user's reading app with a TYPE_APPLICATION_OVERLAY window. It is the entry point of the feature: the user taps it, then drags a box over text to have the words explained. It appears only after the user has turned Panel Reader on, can be moved, hidden or turned off at any time, and has no other use. The user grants the permission on Android's own settings page, and the rest of the app works without it.

Same video as above.

## 3. Prominent disclosure and consent

Before Android's screen capture dialog, the app must tell the user plainly what happens. The wording is on the Panel Reader screen, step 3:
> Android will ask to record or cast your screen. Easy Read only takes a still picture when you tap the bubble. It is never saved or sent, and the text is read on your phone.

The in-app "How to use Panel Reader" screen repeats this, including how to turn it off. If Play review asks for a stronger consent step, add a one-tap "I understand" dialog with this same text before launching `CaptureConsentActivity`.

## 4. Declarations the app must NOT need (check the merged manifest)

- No `INTERNET` permission today. After Day 9 adds ML Kit, open Android Studio's Merged Manifest view (or run `./gradlew :app:processReleaseMainManifest` and read `app/build/intermediates/merged_manifests/release/...`) and confirm INTERNET and other permissions did not sneak in from a library. If they did, either remove them with `tools:node="remove"` or update the privacy policy and Data safety form.
- No Accessibility service, no `QUERY_ALL_PACKAGES`, no `REQUEST_INSTALL_PACKAGES`, no `READ_MEDIA_*`/storage permissions.

## 5. Open questions (decide at release time)

1. **ML Kit metrics: settled on 28 December 2026.** ML Kit did add INTERNET and ACCESS_NETWORK_STATE; both are removed in AndroidManifest.xml, along with its statistics sender, and the merged release manifest was checked. Check again whenever ML Kit is updated. Background: ML Kit's terms state its APIs send performance and usage metrics to Google. With no internet permission nothing can be sent, which keeps the "collects no data" answer true. If INTERNET is present in the final build, answer the Data safety form for "App info and performance / Diagnostics" honestly and edit the privacy policy paragraph marked "Check before publishing".
2. **Bundled vs unbundled ML Kit model.** Bundled (model inside the app, about a few MB larger) works offline immediately and matches the "text is read on your phone, no internet" promise. Unbundled downloads the model through Google Play services. Prefer bundled.
3. **Target API.** Play requires new apps and updates to target API 36 from 31 August 2026. The app already targets 36.
4. **App content "Government/Financial/Health" forms** do not apply. Content rating: Everyone.

## 6. Testing requirement for a personal developer account

New personal developer accounts must run a closed test with at least 12 testers opted in for 14 days in a row before applying for production access. Organisation accounts are not covered. See docs/RELEASE_CHECKLIST.md, "Only you can do".

## Sources
- Foreground service types and declaration form: https://support.google.com/googleplay/android-developer/answer/13392821
- Permissions and APIs that access sensitive information (special permissions go through system settings): https://support.google.com/googleplay/android-developer/answer/16558241
- Target API level requirements: https://support.google.com/googleplay/android-developer/answer/11926878
- Testing requirements for new personal accounts: https://support.google.com/googleplay/android-developer/answer/14151465
- ML Kit terms and privacy: https://developers.google.com/ml-kit/terms
