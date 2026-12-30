# Changelog

All notable changes to SmartTube Phone. Each section is also used as the notes of the matching
GitHub release. Versions are built from `main` by GitHub Actions; every APK is signed with the same
key, so each one installs over the previous one. Versions up to 1.0.20 were made before this
repository was public and aren't available here.

## 1.0.23

### Changed
- **SmartTube core updated to the latest upstream** (SmartTube 33.07, 28 December 2026):
  - **Long videos don't stop after about 6 hours:** YouTube's links to a video run out by then. They're
    now renewed while it plays, instead of the video stopping for a few seconds to load again.
  - **Videos open faster:** the one you tap no longer waits for other things that are still loading.
  - **Fewer stalls:** a YouTube server that keeps failing is left alone for longer, and the app
    remembers which way of loading videos worked last.
  - **Live streams** that couldn't be rewound can be again.
  - The comments show how many there are.
  - The audio delay can be typed with a comma (1,5).
- **Not interested takes one tap,** and tells YouTube you don't like the video. Hold it to choose the
  reason yourself, as before.

### Fixed
- **Blocked channels stay hidden** with the new way YouTube writes video titles. Channels are also told
  apart when they have the same name.

## 1.0.22

### Fixed
- **Every kind of YouTube channel link opens the channel:** `/@name` (kept loading forever), `/name`
  ("Can't process intent", or the player if the name had 11 characters), `/c/name` and `/user/name`,
  as well as `/channel/UC…`. A tab after the name (`/videos`, `/about`) and names with accents work too.
- **A channel that can't be loaded says so** instead of loading forever, with a button to try again.
- A channel opened from a link no longer shows the name of the channel opened before it, and searching
  in it no longer searches the old one.

## 1.0.21

**The first public release.** SmartTube Phone is [SmartTube](https://github.com/yuliskov/SmartTube), the
open-source YouTube client for Android TV, with a new touch interface for phones and tablets: a player
with gestures, a mini player, picture-in-picture and background audio, SponsorBlock and DeArrow, and
casting to SmartTube on a TV. It's free, has no analytics, and isn't affiliated with Google, YouTube or
the SmartTube project.

### Changed
- **The app is now called SmartTube Phone** on the phone, in the share menu and in Settings, so it isn't
  mistaken for the TV app. It's still the same app: it installs over earlier versions and keeps your
  settings and sign-in.
- **The source code is public**, with a [privacy page](https://github.com/jk-hosting/SmartTubePhone/blob/main/PRIVACY.md)
  and a [security page](https://github.com/jk-hosting/SmartTubePhone/blob/main/SECURITY.md) that shows how
  to check a download.

## 1.0.20

### Changed
- **A third smaller:** the download goes from 55 MB to 36 MB, and the app takes that much less space
  on the phone. Code and pictures that only the TV app uses are left out, and so are the debugging
  symbols of the JavaScript engine that reads YouTube's player. Nothing is removed from the app
  itself, and your settings and sign-in stay.
- Line numbers in error messages no longer match the source files directly. The README says how to
  look them up.

## 1.0.19

### Changed
- **SmartTube core updated to the latest upstream** (SmartTube 33.02, 21 December 2026):
  - **Playback keeps up with YouTube's changes:** a large update to SABR streaming (YouTube's newer
    way of sending video) and to the tokens YouTube checks before it sends anything. Streams follow
    YouTube to another server and renew slow sessions, and errors reload the video sooner.
  - **Videos no longer start again from the beginning** when the last seconds don't arrive.
  - **Live streams** use SABR by themselves when they need it, so its switch in Developer options is
    gone.
  - **Watch history:** YouTube keeps the point where you stopped in long videos.
  - **Your settings and sign-in survive a crash or a dead battery:** files are replaced in one step
    instead of being rewritten in place.
  - **Browsing:** Home stops loading when it starts repeating itself, channel uploads keep loading
    when Shorts are hidden, and Shorts and mixes are recognised more reliably.
  - The *voice boost* sound track is only used if you pick it, and is marked **VB** in the list.
  - `vnd.youtube:` links from other apps open, and the app no longer crashes with a proxy set and
    the phone in Turkish.
  - New languages: Belarusian and Malay. Better Swedish and Traditional Chinese.

SmartTube on the TV now asks for access to all files for its backups. The phone app doesn't: backups
still go through its own folder and Documents.

## 1.0.18

### Fixed
- **The video no longer shrinks into a corner when you open settings or a player menu.** It stays
  where it is, at its usual size, in fullscreen too (it used to sit small in a black frame and jump
  back when the menu closed). Settings over the fullscreen player also keep the status and
  navigation bars hidden instead of flashing them in and out.
- **Tablets (and phones held sideways): no more empty band across the bottom of the screen** while
  the mini player shows. The screen runs on beside the mini player in its corner, and lists scroll
  far enough for their last videos to come out from under it.

## 1.0.17

### Added
- **TVs on your Wi-Fi show up in the cast button by themselves.** Tap one to link it and play there,
  no code needed. On the TV, switch on SmartTube → *Settings → Remote control → Show in YouTube cast
  list* (SmartTube 32.69 or newer). Once linked, the TV works from any network, as before. TVs
  elsewhere still link with the code from the TV (**Link a TV**).

### Changed
- **SmartTube core updated to the latest upstream** (SmartTube 32.71, 6 November 2026):
  - **Fixes pages and videos that sometimes failed to load** when a lot loaded at once (network
    work could end up on the main thread).
  - **Watch history:** a video you finished on another device no longer shows older progress from
    this phone.
  - **Fewer playback errors:** the automatic DNS fix only runs at the start of a video (it used to
    restart the app when a resumed video failed) and uses Google DNS; streaming errors reload the
    video instead of retrying the same request. The subscribe button shows the right state more
    often.
  - **Live streams stay where you are:** a live stream that falls behind no longer jumps back to the
    live point by itself. Switch on **Keep up with live** (Settings → Player → Misc) to have it do
    that again.
  - **Network settings** (proxy, Conscrypt, preferred DNS, network engine, network error fixing)
    are together under Settings → General → Network settings.
  - Live streams can play over SABR (Settings → Player → Developer options → *SABR live streams*,
    off by default). The seek bar then covers only the part of the stream you can rewind into.
  - Links from other apps can add a video to the queue instead of playing it (`add_to_queue` extra).
  - Translations for many languages are more complete.

## 1.0.16

### Added
- **Settings → Phone**, at the top of Settings, for the options that only exist in the phone app:
  - **Brightness and volume swipes** in fullscreen (also still in the player's ⋮ menu).
  - **Pop-up messages**: turn off SmartTube's short messages at the bottom of the screen (errors,
    confirmations, playback notes). On by default.
  - **Press Back twice to close the app**, for anyone who wants the old safety net. Off by default.

### Changed
- **Back on the main screen closes the app in one press,** like other phone apps, instead of showing
  "Press back again" first. Home still leaves the app running.
- SmartTube's TV exit settings (*Exit from the app*, *Exit from the player*, *Exit from the search*)
  are hidden and no longer apply, so search and the player never ask for a second Back either.

## 1.0.15

### Changed
- **SmartTube core updated to the latest upstream** (SmartTube 32.68, 22 October 2026):
  - **Less buffering when a video server stalls.** If a YouTube media server stops answering,
    playback moves to another one after 4 seconds instead of waiting. A seek that fails is tried
    again, and streaming errors reload the video instead of restarting the player.
  - **Your quality setting stays put.** A one-off decoder failure, for example after the phone has
    been asleep, no longer permanently switches videos to 1080p.
  - **Force software decoder** now works on Snapdragon and MediaTek phones: their decoders weren't
    recognised as hardware ones before.
  - Subtitles no longer offer translations made from auto-dubbed audio, audio description tracks
    are labelled as such, search retries properly after an error, and upstream's live stream
    handling is newer.
  - When the app fixes a DNS problem it now restarts, so the fix takes effect straight away.
  - Translations: Georgian is new, Spanish and Azerbaijani are more complete.

## 1.0.14

### Added
- **Brightness and volume swipes in fullscreen.** Drag up or down at the left edge of the video
  for brightness, at the right edge for the media volume (the outer fifth of the screen on each
  side). A pill at the top shows the level.
  - The brightness is the player's own and only applies in fullscreen. Leaving fullscreen goes
    back to the system brightness, and the level you set comes back when you return to fullscreen.
  - The volume is the same media volume the volume keys set.
  - Swipe up for suggestions and swipe down to leave fullscreen work anywhere between the two
    edges. Taps, double-tap seeking and the small player's swipes are unchanged.
  - **⋮ → Brightness and volume swipes** turns them off, which brings back swipes across the
    whole width. They're also off while casting, as the phone's player is paused.

## 1.0.13

### Added
- **Play on a TV running SmartTube.** The new cast button at the top of the player sends the video
  to SmartTube on an Android TV, from where you are in it, and pauses it on the phone. It uses the
  same "link with TV code" connection as the YouTube app, so the phone and the TV don't have to be
  on the same Wi-Fi.
  - **Linking, once per TV:** on the TV, open SmartTube → *Settings → Remote control*, switch it
    on and choose *Add device*. Type the 12-digit code into the phone. Linked TVs are remembered;
    the ✕ next to a TV forgets it.
  - **While casting,** the video area of the player becomes a remote for the TV: play/pause, seek
    back/forward, previous/next and a seek bar showing the TV's position. Videos you open on the
    phone (suggestions, search, history...) play on the TV, and when the TV moves on by itself
    the phone follows it.
  - **The phone's volume keys** set the TV's volume, and the headset and notification
    play/pause buttons control the TV.
  - **The mini player** shows what's on the TV. With the player closed, tap it to open the TV's
    video with the remote, long-press it for the cast menu, and ✕ stops casting.
  - **Stop casting** (from the cast button) stops the TV and picks up on the phone from the TV's
    position. **Disconnect** leaves the video playing on the TV.
- Picture-in-picture and background playback are skipped while casting, as the phone's player is
  paused.

## 1.0.12

### Fixed
- **The main screen was blank in 1.0.11.** The new edge fades stretched the pills row to the full
  screen height, which pushed the section content off screen and left the view menu floating in
  the middle. The fades are now drawn inside the pills row, so they can't change the layout.

## 1.0.11

### Fixed
- **Section pills next to the view menu.** The edge fade drew a dark band with a sharp coloured
  strip over the last visible pill. It's now a clean fade into the background on each side, and
  it only shows when there are more pills to scroll to in that direction.

## 1.0.10

### Added
- **View menu for each section.** Subscriptions, History, Playlists, Shorts and every other grid
  section can show **1, 2 or 3 videos wide**, set separately for each section and remembered.
  With two or more across, the cards use smaller text. Sections made of shelves (Home, Music...)
  and Settings don't have the menu.

### Changed
- **The view menu sits at the right end of the section pills row,** in a spot of its own. The
  pills scroll up to it, with a soft fade, instead of to the screen edge. Channels (List,
  2/3/4 wide) uses the same menu, so its separate control above the grid is gone.

## 1.0.9

### Changed
- **Channels list view** is now a plain text list: one line per channel name, a blue dot for new
  videos and a thin divider, with no pictures.
- **The view switch is smaller.** The row of pills is gone. A small "4 wide ▦" label at the top
  right opens a menu with List, 2 wide, 3 wide and 4 wide.

## 1.0.8

### Added
- **Channels view options.** A *View* row at the top of Channels switches between **List** (one
  row per channel, with name and details) and tiles **2, 3 or 4 wide**. With fewer columns the
  channel pictures get bigger. Your choice is remembered, and tablets scale the column count up
  to fit the width.

### Fixed
- **Channel tab tiles** (Videos, Shorts, Live, Playlists, Podcasts, Releases, Posts) on a channel
  page showed empty grey circles. Each now shows a matching icon. The tab is recognised from its
  link, so this works in any app language.

## 1.0.7

### Added
- **Tablets and foldables.** Screens with a shorter side of at least 600dp (tablets, unfolded
  foldables) get a layout of their own:
  - **Player in landscape:** the video and its info sit on the left, with suggestions in a column
    on the right, like YouTube on a tablet. In portrait the video sits on top, as on a phone.
  - **Fullscreen** on tablets is the fullscreen button's choice in any orientation. Turning the
    tablet no longer forces fullscreen, and leaving fullscreen no longer forces portrait.
  - **Settings and sign-in** stay in a centred column instead of stretching across the screen.
    Dialogs open as a 600dp sheet.
  - **The mini player** is a compact card in the bottom corner.
  - Video grids and channel tiles add columns to fill the width.
- The app declares support for all screen sizes, and the layout follows split-screen and
  freeform windows as they're resized.

## 1.0.6

### Added
- **Settings → About → "Open YouTube links in SmartTube"** shows whether YouTube links are set to
  open in the app (On/Off). Tapping it opens Android's hidden "Open by default" page, which
  HyperOS doesn't show under App info. If that page can't be opened, it falls back to Default
  apps, then to App info.

## 1.0.5

### Fixed
- **Mini player picture froze while the sound played on.** Going back to the full player also
  needed a seek before the picture moved again. SmartTube's shared player code restarts the video
  decoder whenever the picture moves to another view, which is a fix for some TV boxes. The phone
  build now switches the picture over without a restart. As a safety net, if no frame shows 1.5 s
  after a switch, the player seeks to the current position to wake the decoder.

### Changed
- **Podcast pages and other one-shelf channel pages** show their videos as a vertically
  scrolling grid that loads more as you scroll, with the shelf name as a heading. They used to
  show a single horizontal row. Pages with several shelves keep the rows.

## 1.0.4

### Added
- **In-app mini player.** The down arrow, or a swipe down on the video, shrinks the player into a
  card at the bottom of every screen. The card shows the live video, title, channel, a progress
  line, play/pause and close. Tap it to go back to the full player.
- **Back minimises too** when *Settings → General → Background playback* is set to work on Back
  (the default). With it set to Home only, Back closes the player as before.
- Leaving the app with a minimised video follows the background playback setting. When background
  playback is off, the video pauses.

### Fixed
- **Fullscreen and rotation broke after choosing another app language.** The shared language code
  copied the whole startup screen configuration (portrait size and orientation) into each screen.
  The phone build now overrides only the language, and the player reads the real window size.
- The down arrow sent the player into picture-in-picture from inside the app, where the window
  vanished while the sound carried on. Picture-in-picture is now only used when you leave the app
  with Home.
- Closing the picture-in-picture window reliably stops playback. This used to depend on the
  order of system callbacks.

## 1.0.3

### Fixed
- **A minimised video showed up as a second SmartTube card in Recents.** All screens now share one
  task, so the app is a single card. Screens that are already open are brought to the front
  instead of being opened a second time.
- Tapping the media notification opens the player that's already running, instead of a new copy.
- Closing the picture-in-picture window closes the player for good, so reopening the app shows the
  screen you were on instead of a dead player.

## 1.0.2

### Changed
- **TV-only settings are hidden.** This covers Auto frame rate, remote-control and key options, UI
  scale, colour schemes, card styles, clocks, fixes for specific TV boxes, the TV screensaver, TV
  keyboard and voice options, Link device and the QR share option. Nothing is removed:
  *Settings → About → Show TV-only settings* brings them all back.
- **Settings sits behind the account button** instead of being the last section pill. The button
  shows a ring while Settings is open. Back or a second tap returns you to where you were, and a
  long press opens Accounts directly.
- New **About** page with links to the releases and the original SmartTube project. It replaces the
  TV updater and the TV voice-search installer.

### Fixed
- Search honours *Settings → Search → Disable typing corrections*.

## 1.0.1

### Changed
- **Channels** shows every subscribed channel as a tile (avatar, name and a dot for new videos) in a
  vertically scrolling grid that loads more as you scroll. Tap a tile to open the channel, and
  long-press for the channel menu (unsubscribe and so on). The TV app's side-by-side uploads
  column is gone on the phone.

## 1.0.0

First release: SmartTube's playback engine, YouTube API and settings behind a new touch UI for
phones, in a dark style.

### Added
- **Browse**: all SmartTube sections as pills (Home, Subscriptions, History, Playlists, Shorts,
  Music, News, Gaming...) shown as grids or shelves. Tap a pill again to reload it, and long-press
  for the section menu.
- **Search** with suggestions, search history, voice search and filters.
- **Channels and playlists** with their shelves and in-channel search.
- **Sign in** with the same device-code flow as SmartTube. The app shows a code to enter at
  yt.be/activate, with "Open sign-in page" and "Copy code" buttons. Multiple accounts are supported.
- **Player**:
  - portrait layout with the video on top and info, actions and suggestions below
  - fullscreen in landscape, and portrait fullscreen for vertical videos
  - tap to show the controls
  - double-tap left or right to seek (keep tapping to seek further), double-tap the centre to
    play or pause
  - swipe up in fullscreen for suggestions
  - scrubbing with storyboard previews, and SponsorBlock segments on the seek bar
  - quality, subtitles, speed, repeat, zoom, rotate, flip and stats in the ⋮ menu
  - live chat, comments with replies, like/dislike, subscribe, save to playlist and queue
- **Background playback**: Home turns the video into a picture-in-picture window by default, or
  switch to audio only. A media notification has previous, play/pause and next.
- **Settings, menus and dialogs** as bottom sheets, using SmartTube's own settings screens.
- **Links**: YouTube links from other apps and the share menu open in the app.
- Signed arm64 APK built by CI on every push and published as a GitHub release.
