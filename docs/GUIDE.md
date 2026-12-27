# User guide

[Back to the main page](../README.md)

- [Using the player](#using-the-player)
- [Play on a TV](#play-on-a-tv)
- [Sections and layout](#sections-and-layout)
- [Phone settings](#phone-settings)
- [YouTube links](#youtube-links)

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

## Sections and layout

Subscriptions, History, Playlists and the other grids can be 1, 2 or 3 videos wide. Channels can be a list,
or tiles 2, 3 or 4 wide. Pick a layout from the view menu next to the section pills. Wider screens add
columns by themselves.

A long press on the **account button** goes straight to Accounts.

## Phone settings

**Settings → Phone** has the options that only exist in the phone app:

| Option | What it does |
|---|---|
| Brightness and volume swipes | The fullscreen edge swipes above (on by default) |
| Pop-up messages | SmartTube's short messages at the bottom of the screen: errors, "added to playlist" and other confirmations, playback notes. Off hides them all (on by default) |
| Press Back twice to close the app | Back on the main screen closes the app straight away. With this on, the first press asks for a second one (off by default) |

Back on the main screen closes the app completely, playback included. Home leaves it running:
the video carries on as set in **Settings → General → Background playback**.

## YouTube links

[Turn links on first](../README.md#open-youtube-links-in-the-app).

- **HyperOS:** the same page is also under **Settings → Apps → Default apps → Opening links**.
- **Chrome** only hands a link over when you tap it on another website. For a YouTube page you're already
  on, use **Share → SmartTube Phone**.
