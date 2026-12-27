<picture>
  <source media="(max-width: 700px)" srcset="docs/images/hero-mobile.webp">
  <img src="docs/images/hero.webp" width="100%" alt="SmartTube Phone on a tablet and a phone. Free and open source, for Android phones and tablets.">
</picture>

# SmartTube, rebuilt for phones and tablets

Watch YouTube in an app made for touch, with a mini player, background play, SponsorBlock and playback on
your TV. It runs on [SmartTube](https://github.com/yuliskov/SmartTube), the open-source Android TV app by
Yuriy Liskov, with a new interface for phones and tablets.

<a href="../../releases/latest"><img src="docs/images/download.webp" height="48" alt="Download for Android"></a>&nbsp;
<a href="https://buymeacoffee.com/JKHosting"><img src="https://cdn.buymeacoffee.com/buttons/v2/default-yellow.png" height="48" alt="Buy me a coffee"></a>

Free and open source, for Android 8.0 or newer. This is an unofficial app: it isn't affiliated with Google,
YouTube or the SmartTube project.

[Install](#install) · [Sign in](#sign-in) · [Open YouTube links](#open-youtube-links-in-the-app) ·
[User guide](docs/GUIDE.md) · [Changelog](CHANGELOG.md) · [Privacy](PRIVACY.md) · [Security](SECURITY.md) ·
[For developers](docs/DEVELOPING.md)

<picture>
  <source media="(max-width: 700px)" srcset="docs/images/phones-mobile.webp">
  <img src="docs/images/phones.webp" width="100%" alt="Four phone screens: the home page with the mini player, the video player, search, and the list of TVs to play on.">
</picture>

<picture>
  <source media="(max-width: 700px)" srcset="docs/images/tablet-mobile.webp">
  <img src="docs/images/tablet.webp" width="100%" alt="The player on a tablet: the video on the left, chapters and suggestions on the right.">
</picture>

<sub>Drawn from the app's own layout, with made-up videos. [Photo credits](docs/images/CREDITS.md)</sub>

## What you get

- **A player made for touch.** Double-tap to skip back or forward, swipe for brightness and volume, and
  watch fullscreen upright or sideways.
- **It keeps playing.** Use the mini player inside the app, picture-in-picture outside it, or just the
  sound in the background.
- **SponsorBlock and DeArrow.** Skip sponsored parts, and swap clickbait titles for clearer ones.
- **The controls you expect.** Quality, speed, subtitles, chapters, comments, live chat, playlists and a queue.
- **Your TV, with the phone as its remote.** Send a video to SmartTube on an Android TV.
  [How it works](docs/GUIDE.md#play-on-a-tv).
- **Every section.** Home, Subscriptions, History, Playlists, Shorts, Music, News, Gaming and Channels. In
  the grids, you choose how many videos fit across.
- **Tablets and foldables.** In landscape, the video and suggestions sit side by side.
- **More than one account**, and search with voice, history and filters.

The [user guide](docs/GUIDE.md) explains the gestures, playing on a TV and the phone settings.

## Install

1. Tap **Download for Android** above and get `SmartTubePhone-<version>-arm64.apk` from the latest release.
2. Open the file. If Android asks, allow installing from that app.
3. To update, install the new version over the old one. Your settings stay.

It works on almost every phone and tablet from the last several years (it needs an arm64 processor). You can
keep it next to the YouTube app or the TV version of SmartTube.

Only install it from this repository's [releases](../../releases/latest). The app doesn't update itself, so
check back here, or let an app such as Obtainium do it. Every release is signed with the same key, and
[SECURITY.md](SECURITY.md) has its fingerprint if you want to check a download.

## Sign in

You can watch without an account. To sign in:

1. Tap the **account button** at the top right, then **Accounts → Sign in**. The app shows a short code.
2. Tap **Open sign-in page**, or go to **yt.be/activate** on any device, and enter the code.
3. Approve it. The app signs in by itself.

You sign in on Google's own page, so the app never sees your password. To undo it later, go to
[myaccount.google.com/security](https://myaccount.google.com/security), open **Your connections to
third-party apps & services**, select **YouTube TV** and remove access.

## Open YouTube links in the app

On Android 12 and newer you have to allow this once:

1. In the app, open **Settings → About → Open YouTube links in SmartTube Phone**.
2. Turn on **Open supported links**, tap **Add links** and tick every YouTube address.

The [user guide](docs/GUIDE.md#youtube-links) has tips for Chrome and HyperOS.

## Found a problem?

[Open an issue](../../issues) and say which phone or tablet you have, your Android version and what happened.
For a security problem, follow [SECURITY.md](SECURITY.md) instead.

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
