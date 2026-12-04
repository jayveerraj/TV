# TV

A minimal live TV app for Android with Indian channels in Gujarati, Hindi and English.
Built the same way as the Radio app (Kotlin, Compose Multiplatform, Media3), without anything extra.

Based on the Radio app, which is based on [RadioWave](https://github.com/OneDroid/RadioWave) by OneDroid (GPL-3.0).

## Features

- **Official** tab: Doordarshan and news channels that are officially free to watch.
- **Community** tab: other channels hand-picked from the public [iptv-org](https://github.com/iptv-org/iptv) list.
- Filter by language (Gujarati, Hindi, English) and by category (News, Movies, Music…), and search.
- Favourites shown at the top.
- Full-screen landscape player: tap to show controls, previous/next channel, automatic switch to a backup stream.
- Channels that fail to play are marked "Not working" until they play again.
- Settings:
  - **Show more channels** (off by default): adds a **More** tab with every Indian Gujarati/Hindi/English
    channel from iptv-org (about 390), grouped by category. Tap **+** to add a channel to Community, or the
    tick to take it out again. Nothing extra is downloaded while this is off.
  - **Check channels**: downloads the latest channel list and checks which channels are working.
  - Theme (light, dark or same as phone) and Clear data.

## Changing the channel list

The channels shipped with the app come from [iptv-org-india-channels.xlsx](iptv-org-india-channels.xlsx):

1. Edit the spreadsheet: delete rows you don't want, or put `Yes` in **Already in Official tab** to show a
   channel in the Official tab instead of Community.
2. Regenerate the app's list:

   ```
   pip install openpyxl
   python tools/excel_to_channels.py
   ```

   This writes `composeApp/src/commonMain/composeResources/files/channels.json`.
3. Push to GitHub. Installed apps download the new list from the `main` branch on their next start, so
   broken links can be fixed without a new release.

## Build

GitHub Actions runs the unit tests and builds a debug APK on every push
(see [.github/workflows/android.yml](.github/workflows/android.yml)); download it from the run's
**TV-debug** artifact.

To build locally you need JDK 17 and the Android SDK:

```
./gradlew :composeApp:testDebugUnitTest
./gradlew :composeApp:assembleDebug
```

## Note

The Community and More tabs use links collected by iptv-org. Many of them are not published by the
channels themselves and can stop working at any time. Keep the app for personal use.
