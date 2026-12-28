# Day 4: guide personality, opening scene, milestones, daily reminder

- **Guide lines** (`data/Lines.kt`): every guide has 2 lines for 7 moments (greeting, keep going, goal met, streak at risk, reminder, milestone, level up), written to their personality. Home bubble, opening scene, milestone pop-up and the reminder notification all use them. The line changes once a day (seeded by the date). Voices (pitch and speed) are in `Characters.kt`.
- **Opening scene** (`ui/screens/OpeningScene.kt`): shown once per app start for returning readers; closes on tap or after about 3 seconds; speaker button reads the line aloud. Switch it off in Settings. Reduced motion removes the slide-in.
- **Milestones** (`data/progress/Milestones.kt`): streak 3, 7, 14, 30, 50, 100, 200, 365 days and 10, 25, 50, 100, 250, 500, 1000 saved words. Each is celebrated once; the ids are kept in settings.
- **Daily reminder** (`data/reminder/Reminder.kt`): choose 8 AM, 1 PM, 7 PM or 9 PM. An alarm fires at that time, skips the notification if today's goal is already met, then lines up tomorrow. It is re-armed after a restart. Android 13+ asks for the notification permission when the switch is turned on. The alarm is "inexact" on purpose, so no exact-alarm permission is needed; it may arrive a few minutes late.

Not done: recorded voice clips (TTS pitch and speed only, see CHARACTER_VOICES.md); bonus coins for milestones (easy to add later).
Testing tip: set the reminder time, then change the phone clock, or temporarily use the debug "Clear progress" button to replay milestones.
