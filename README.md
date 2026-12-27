<picture>
  <source media="(max-width: 700px)" srcset="docs/images/hero-mobile.webp">
  <img src="docs/images/hero.webp" width="100%" alt="SmartTube Phone on a tablet and a phone. Free and open source, for Android phones and tablets.">
</picture>

# SmartTube, rebuilt for phones and tablets

This is the playback engine, YouTube API and settings of [SmartTube](https://github.com/yuliskov/SmartTube)
(the open-source Android TV client by Yuriy Liskov) with a new touch UI in a dark style for Android phones
and tablets. It isn't affiliated with Google, YouTube or the SmartTube project.

<a href="../../releases/latest"><img src="docs/images/download.webp" height="48" alt="Download for Android"></a>&nbsp;
<a href="https://buymeacoffee.com/JKHosting"><img src="https://cdn.buymeacoffee.com/buttons/v2/default-yellow.png" height="48" alt="Buy me a coffee"></a>

For Android 8.0 or newer on arm64, which is almost every phone and tablet from the last several years.

[**Changelog**](CHANGELOG.md) · [Install](#install) · [Sign in](#sign-in) ·
[Open YouTube links](#open-youtube-links-in-the-app) · [Using the player](#using-the-player) ·
[Play on a TV](#play-on-a-tv) · [How it's built](#how-its-built) · [Build it yourself](#build-it-yourself) ·
[Privacy](PRIVACY.md) · [Security](SECURITY.md) · [Support](#support)

<picture>
  <source media="(max-width: 700px)" srcset="docs/images/phones-mobile.webp">
  <img src="docs/images/phones.webp" width="100%" alt="Four phone screens: the home page with the mini player, the video player, search, and the list of TVs to play on.">
</picture>

<picture>
  <source media="(max-width: 700px)" srcset="docs/images/tablet-mobile.webp">
  <img src="docs/images/tablet.webp" width="100%" alt="The player on a tablet: the video on the left, chapters and suggestions on the right.">
</picture>

<sub>Drawn from the app's own layout, with made-up videos. [Photo credits](docs/images/CREDITS.md)</sub>

## Features

- **Browse** every SmartTube section (Home, Subscriptions, History, Playlists, Shorts, Music, News,
  Gaming, Channels...) as grids and shelves sized for a phone.
- **Your layout per section**: Subscriptions, History, Playlists and the other grids 1, 2 or 3 videos
  wide, and Channels as a list or tiles 2, 3 or 4 wide, picked from the view menu next to the section
  pills. Podcast and other one-shelf pages scroll as grids too.
- **Search** with suggestions, history, voice search and filters.
- **Player made for touch**: gestures, brightness and volume swipes in fullscreen, portrait and
  landscape fullscreen, an in-app **mini player**,
  **picture-in-picture** when you leave the app, and background audio with a media notification.
- **Everything SmartTube's player does**: quality, speed, subtitles, SponsorBlock, DeArrow,
  storyboard seek previews, live chat, comments, like/subscribe, playlists and queue.
- **Play on your TV**: send a video to SmartTube on an Android TV and use the phone as its remote.
  TVs on the same Wi-Fi show up by themselves; any other TV links with a one-time code. No YouTube
  app needed on either side.
- **Sign in** with the same one-time code as the TV app. Multiple accounts are supported.
- **Tablets and foldables** get their own layouts: in landscape the video and suggestions sit side
  by side, settings stay in a readable column, and grids add columns.
- **One card in Recents**, YouTube links from other apps open in the app, and settings that only
  matter on a TV are hidden.
- **Phone settings** (Settings → Phone): brightness and volume swipes, pop-up messages on or off,
  and whether Back closes the app in one press (the default) or two.

## Install

1. Download `SmartTubePhone-<version>-arm64.apk` from the [latest release](../../releases/latest).
2. Open it on the phone or tablet and allow installing from that app if asked. You need Android
   8.0 or newer on an arm64 device (almost every phone and tablet from the last several years).
3. New versions install over the old one and keep your settings. Every release is signed with the
   same key; [SECURITY.md](SECURITY.md) has its fingerprint, to check a download.

Only install it from this repository's releases. The app doesn't update itself, so check back here (or
let an app such as Obtainium do it).

SmartTube Phone uses its own package name (`com.jk.smarttubephone`), so it can be installed next
to the TV app or the official YouTube app.

## Sign in

Tap the **account button** at the top right, then **Accounts → Sign in**. A long press on the
button goes straight to Accounts. The app shows a short code. Tap **Open sign-in page** (or go to **yt.be/activate** on any device), enter the
code and approve. The app picks up the sign-in by itself.

This is the YouTube TV device-code flow SmartTube has always used. The app never sees your Google
password. To revoke access later, go to [myaccount.google.com/security](https://myaccount.google.com/security),
open **Your connections to third-party apps & services**, select **YouTube TV** and remove access.

## Open YouTube links in the app

Android 12 and later only lets an app open links for a website it doesn't own if you allow it:

1. In SmartTube Phone, open **Settings → About → Open YouTube links in SmartTube Phone**.
2. Turn on **Open supported links**, tap **Add links** and tick every YouTube address.

On HyperOS the same page is also under **Settings → Apps → Default apps → Opening links**.
After that, YouTube links in other apps open here. Chrome only hands a link over when you tap it
on another website. For a YouTube page you're already on, use **Share → SmartTube Phone**.

## Using the player

| Gesture or button | What it does |
|---|---|
| Tap the video | Show or hide the controls |
| Double-tap left / right | Seek back / forward (keep tapping to go further) |
| Double-tap the centre | Play / pause |
| Down arrow, or swipe down | Minimise into the mini player (in fullscreen: leave fullscreen) |
| Swipe up (fullscreen) | Suggestions |
| Drag up / down at the left edge (fullscreen) | Brightness. It only applies to the player in fullscreen: leaving fullscreen goes back to the system brightness, and it comes back when you return |
| Drag up / down at the right edge (fullscreen) | Media volume |
| Rotate, or the fullscreen button | Phones: landscape fullscreen (vertical videos fill the screen upright). Tablets: the button toggles fullscreen and rotating keeps the side-by-side layout |
| ⋮ | Quality, subtitles, speed, repeat, zoom, rotate, flip, stats and the other player options |
| Back | Minimise when background playback is on and works on Back (the default), otherwise close |
| Home | Picture-in-picture, or audio only, set in **Settings → General → Background playback** |

In fullscreen the outer fifth of the screen on each side is for brightness and volume, so swipe
anywhere in between for suggestions or to leave fullscreen. **⋮ → Brightness and volume swipes**
or **Settings → Phone** turns them off, which brings back swipes across the whole width.

Tap the mini player to bring the full player back. Its ✕ stops playback.

## Phone settings

**Settings → Phone** has the options that only exist in the phone app:

| Option | What it does |
|---|---|
| Brightness and volume swipes | The fullscreen edge swipes above (on by default) |
| Pop-up messages | SmartTube's short messages at the bottom of the screen: errors, "added to playlist" and other confirmations, playback notes. Off hides them all (on by default) |
| Press Back twice to close the app | Back on the main screen closes the app straight away. With this on, the first press asks for a second one (off by default) |

Back on the main screen closes the app completely, playback included. Home leaves it running:
the video carries on as set in **Settings → General → Background playback**.

## Play on a TV

SmartTube Phone can send videos to [SmartTube](https://github.com/yuliskov/SmartTube) on an
Android TV and act as its remote. It uses YouTube's "link with TV code" connection (the one the
YouTube app uses), which goes through YouTube's servers, so the phone and the TV can be on
different networks.

1. **On the TV**, open SmartTube, go to **Settings → Remote control**, switch it on and choose
   **Add device**. The TV shows a 12-digit code.
2. **On the phone**, start a video, tap the **cast button** at the top of the player, choose
   **Link a TV** and type the code. The video continues on the TV from where it was.

**On the same Wi-Fi, no code is needed** (SmartTube 32.69 or newer on the TV): on the TV, also
switch on **Settings → Remote control → Show in YouTube cast list**. The cast button then finds the
TV by itself; tap it to link it and play. This is the same DIAL discovery the YouTube app uses.

The TV is remembered, so next time the cast button lists it: tap it to play there, on any network. SmartTube has
to be running on the TV (it listens for about 10 seconds after it starts). If the TV doesn't
answer, the player says so.

While casting:

| On the phone | On the TV |
|---|---|
| Play/pause, seek back/forward, previous/next, seek bar in the player | Does the same |
| Open another video (suggestion, search, history...) | Plays it |
| Volume keys, headset or notification play/pause | TV volume, play/pause |
| Mini player | Shows the TV's video and position. With the player closed, tap to open the remote, long-press for the cast menu, ✕ to stop casting |
| Cast button → **Stop casting** | Stops, and the phone picks up from the TV's position |
| Cast button → **Disconnect** | Keeps playing |

## How it's built

The app is one new Gradle module, `smarttubephone/`, on top of SmartTube's core, which is almost unchanged:

| Part | Where | Notes |
|---|---|---|
| Phone UI | `smarttubephone/` | Every screen, the player UI, the mini player, the media notification service, launcher icons |
| Casting | `smarttubephone/.../cast/` | A lounge-protocol remote (`LoungeClient`, plain Java), Wi-Fi discovery of SmartTube TVs over DIAL (`DialClient`, plain Java), the session (`CastManager`) and the cast sheet. Checked against YouTube's servers by `.github/workflows/lounge-check.yml` |
| App logic | `common/` | SmartTube's presenters, player controllers, settings and data, used as they are |
| YouTube API | `MediaServiceCore/` (submodule) | Unchanged |
| Player engine | `exoplayer-amzn-2.10.6/` | Unchanged |
| TV app | `smarttubetv/` | Kept from upstream, not built by CI |

The phone UI implements SmartTube's view interfaces (`BrowseView`, `PlaybackView`, `AppDialogView`
and the others), so features, fixes and settings from SmartTube keep working. A few small,
clearly marked changes in `common/` switch TV behaviour off for the phone build only:

- `MotherActivity`: a phone-UI switch that skips the TV DPI scaling, edge-swipe and forced
  fullscreen, and overrides only the language (the TV wrapper froze screen orientation).
- `ViewManager`: brings an open screen to the front instead of starting a second copy, so the
  whole app is one task.
- `CustomOverridesRenderersFactory`: uses the seamless video surface switch on phones, which the
  mini player needs.
- `common/.../utils/MessageHelpers` (new): a pass-through to SharedModules' `MessageHelpers` with
  the on/off switch for **Pop-up messages**. The classes in `common/` import it instead of the
  SharedModules one; that import line is the only change in them.

- `BackupAndRestoreManager`: on Android 11 and later, backups stay in the app's own folder and
  Documents. Upstream asks for access to all files instead; the phone manifest removes that permission.

Gradle takes libraries from Google's mirror of Maven Central first (`build.gradle`,
`settings.gradle` and `smarttubetv/build.gradle`), because Maven Central itself rate-limits busy
addresses.

Release builds go through R8 (`minifyEnabled` and `shrinkResources`), which removes the code and
resources the phone app never uses, and debug symbols are stripped from the native libraries.
Together that takes a third off the APK. The rules are in `smarttubephone/proguard-rules.pro`:
SmartTube's own code is kept whole and nothing is renamed, because it finds JSON models, player
fields and even its settings files by name.

TV-only settings are filtered out at display time in `smarttubephone/.../PhoneSettings.java`, so
the shared settings code stays as upstream wrote it.

The shared code is in sync with SmartTube upstream at
[`004262a`](https://github.com/yuliskov/SmartTube/commit/004262a) (SmartTube 33.02, 21 December 2026),
with the submodules at the revisions upstream uses there. When syncing, files in `common/` that
upstream changed keep the `MessageHelpers` import swap
(`import com.liskovsoft.sharedutils.helpers.MessageHelpers;` →
`import com.liskovsoft.smartyoutubetv2.common.utils.MessageHelpers;`).

## Build it yourself

Needs JDK 17 and the Android SDK (compile SDK 34). Install the NDK named by `ndkVersion` in
`smarttubephone/build.gradle` too: without it the build works, but the APK is 12 MB bigger. Clone
with submodules:

```bash
git clone --recurse-submodules https://github.com/jk-hosting/SmartTubePhone.git
cd SmartTubePhone
./gradlew :smarttubephone:assembleRelease
# → smarttubephone/build/outputs/apk/release/SmartTubePhone-<version>-arm64-unsigned.apk
```

That APK is unsigned, so Android won't install it as it is. For one you can install, either add
`-PtestSigned` (signs with your machine's debug key) or put a `keystore.properties` with `storeFile`,
`storePassword`, `keyAlias` and `keyPassword` in the root folder to sign with your own key. An APK signed
with another key can't be installed over an official release: uninstall that first.

GitHub Actions:

| Workflow | What it does |
|---|---|
| `build.yml` | Builds every push to `main` and every pull request. No access to the signing key |
| `release.yml` | Started by hand on `main`: builds, then waits for the owner's approval to sign and publish |
| `smoke.yml` | Started by hand: installs an x86_64 build on an emulator and keeps screenshots and logcat (`.github/scripts/smoke.sh`) |

R8 renumbers lines, so `RetrofitHelper.java:12` in an error message isn't line 12 of the file. Each
release has a `mapping-<version>.txt.gz`. Unpack it, write the frame as
`at <full class name>.<method>(<file>:<line>)` in a text file, and the Android SDK's
`retrace mapping.txt frame.txt` prints the real line.

To ship a new version: bump `versionCode` and `versionName` in `smarttubephone/build.gradle`, add
a section to `CHANGELOG.md`, push to `main`, then run **Actions → Release** and approve it.

## Support

SmartTube Phone is free. If you'd like to support work on the phone app, you can
[buy me a coffee](https://buymeacoffee.com/JKHosting), or scan this with your phone:

<a href="https://buymeacoffee.com/JKHosting"><img src="docs/buymeacoffee-qr.png" width="180" alt="QR code for buymeacoffee.com/JKHosting"></a>

That goes to the phone app's developer, not to the SmartTube project. To support SmartTube itself, go to
[smarttubeapp.github.io](https://smarttubeapp.github.io).

## Credits and licence

SmartTube is © 2020-present [Yuriy Liskov (yuliskov)](https://github.com/yuliskov) and
contributors, released under the [MIT licence](LICENSE), which also covers this project. The
phone UI was written for this repository.

YouTube is a trademark of Google LLC. This app is an unofficial client. The other bundled libraries keep
their own licences, in their folders.
