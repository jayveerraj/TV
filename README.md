# TV

A minimal, privacy-first live TV app for Android phones and Android TV, with Indian channels in
Gujarati, Hindi and English. Built the same way as the Radio app (Kotlin, Compose Multiplatform, Media3).

Based on the Radio app, which is based on [RadioWave](https://github.com/OneDroid/RadioWave) by OneDroid (GPL-3.0).

## Privacy

- No ads, no tracking, no analytics, no accounts, no logging.
- Only two permissions: internet, and network state (to know whether you are online and on mobile data).
- Only encrypted (https) connections. Channels that only offer plain http are not included.
- Channel logos are bundled with the app, so logo websites are never contacted. Channels in the More
  tab show a TV icon instead of their logo.
- Favourites, history and settings stay on the device; Android backup (Google Drive and device
  transfer) is turned off.
- The app only connects to: GitHub for the channel list (can be turned off in Settings), the stream of
  the channel you watch, and iptv-org only when **Show more channels** is on. Settings → **About &
  privacy** lists this inside the app.

## Features

- **Official** tab: Doordarshan and news channels that are officially free to watch.
- **Community** tab: other channels hand-picked from the public [iptv-org](https://github.com/iptv-org/iptv) list.
- Filter by language and by category, and search.
- **Recently watched** row, and **Favourites** at the top in your own order (Reorder).
- Long-press a channel (or press Menu on a remote) to favourite it, hide it, mark it as working or not
  working, or report it on GitHub.
- Full-screen player: tap to show controls, play/pause, previous/next channel, Fit/Stretch/Zoom,
  audio track choice when a stream has several, picture-in-picture, and swipe up/down on the left
  for brightness and on the right for volume.
- Pauses for phone calls and when headphones are unplugged; retries by itself after short network drops
  and starts again when the internet comes back. Switches to the backup stream when the main one fails.
- Channels that fail to play while online are marked "Not working" until they play again.
- Android TV / Fire TV: shows in the TV launcher, works with the remote (channel up/down, play/pause,
  left/right to switch channels).
- English, Gujarati and Hindi app text (follows the phone language; on Android 13+ it can be chosen per
  app in system settings).
- Settings:
  - **Show more channels** (off by default): adds a **More** tab with every Indian Gujarati/Hindi/English
    https channel from iptv-org. Tap **+** to add a channel to Community.
  - **Update channel list automatically** (on by default).
  - **Check channels**: checks which channels are working.
  - **Data saver** (on by default): limits video to 480p on mobile data.
  - **Open last channel at start**.
  - **Hidden channels**, **Theme**, **Clear data** and **About & privacy**.

## Changing the channel list

Edit [channels.json](composeApp/src/commonMain/composeResources/files/channels.json). Each channel has an
`id`, `name`, `language`, `category`, `official`, an https `streamUrl` and optionally `backupUrl`,
`logoUrl`, `userAgent` and `referrer`.

For a new channel, put the logo's web address in `logoUrl`, then run:

```
pip install pillow
python tools/update_channels.py
```

This removes channels without an https stream, downloads each logo once into
`composeResources/files/logos`, and changes `logoUrl` to the bundled file.

Push to GitHub. Installed apps download the new list from the `main` branch on their next start (when
automatic updates are on). Logos of channels added after an app release are loaded from this repository.

## Build

GitHub Actions runs the unit tests and builds the APKs on every push
(see [.github/workflows/android.yml](.github/workflows/android.yml)):

- **TV-release**: signed, minified release APK. Install this one.
- **TV-debug**: debug APK for testing.

The release key is stored only as the repository secrets `TV_KEYSTORE_BASE64`, `TV_KEYSTORE_PASSWORD`
and `TV_KEY_ALIAS`. Keep a backup of it: updates must be signed with the same key.

To build locally you need JDK 17 and the Android SDK:

```
./gradlew :composeApp:testDebugUnitTest
./gradlew :composeApp:assembleDebug
```

## Licences

App: GPL-3.0 (see [LICENSE](LICENSE)). Fonts: Mukta and Mukta Vaani by Ek Type, SIL Open Font
License 1.1 (see [licenses](composeApp/src/commonMain/composeResources/files/licenses)).

## Note

The Community and More tabs use links collected by iptv-org. Many of them are not published by the
channels themselves and can stop working at any time. Keep the app for personal use.
