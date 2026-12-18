# HLABANE TV Home

A landscape Android TV home-screen launcher for HLABANE, no. 629 (16:9, D-pad friendly).

## What is live
- App tiles launch the real apps (Netflix, YouTube, Showmax, Disney+, Prime Video, DStv, Spotify). Missing apps open a Play Store search. Real app icons are used when installed.
- All apps / Apps: grid of every installed app.
- Search, Settings and Cast open the system screens. Power blacks out the screen until any key is pressed (Android does not let a launcher switch a TV off).
- Weather: live from Open-Meteo (no key needed), refreshed every 15 minutes. Location uses the TV's last known location, otherwise the `Config.kt` fallback.
- Music card: real now-playing (title, artist, artwork, play/pause/next/previous) from any media app. Needs "Notification access" enabled for this app once (the card has an Allow button). The frequency bars sit on the artwork.
- Date/time from the device clock.

## Look
- Frosted ice-glass cards over a mountain-lake wallpaper (`app/src/main/res/drawable-nodpi/wallpaper.jpg`). Replace that file with any 16:9 photo (keep the name) to change the background.
- Left rail lines up with the Recently / DStv / Music cards. Music card shows full-bleed album art, a live waveform and a progress bar.
- Optional card artwork: add `recent_art.jpg` and/or `live_art.jpg` to `app/src/main/res/drawable-nodpi/`. Card text (title, time left, progress, live match) is edited in `Config.kt`.

## Not live
- Netflix and DStv do not offer any "continue watching" data to other apps, so their cards just open the app.

## Set as default home
After installing, press Home on the remote and choose HLABANE TV Home -> Always. On Google TV / Android TV with a locked launcher, set it through Settings or use `adb shell cmd package set-home-activity com.hlabane.tvhome/.MainActivity`.

## Build
Open in Android Studio and Build APK, or push to GitHub and use the included Actions workflow.
