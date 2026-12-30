# For developers

[Back to the main page](../README.md)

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
a section to `CHANGELOG.md`, push to `main`, then run **Actions → Release** and approve it. Tick
**Test only** to try the build and the signing key without publishing anything.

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
- `ChannelLink` (new), used by `IntentExtractor`, `SplashPresenter` and `ChannelPresenter`: opens channel
  links that have a name instead of an id. The id comes from the canonical link of the channel's page.
  MediaServiceCore has the same lookup for `@name`, but it drops the `@`, and most of those pages don't exist.
- `ChannelPresenter`: tells the screen when a channel has nothing to show (`ChannelView.showLoadError`).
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
[`553d5f0`](https://github.com/yuliskov/SmartTube/commit/553d5f0) (SmartTube 33.07, 28 December 2026),
with the submodules at the revisions upstream uses there. When syncing, files in `common/` that
upstream changed keep the `MessageHelpers` import swap
(`import com.liskovsoft.sharedutils.helpers.MessageHelpers;` →
`import com.liskovsoft.smartyoutubetv2.common.utils.MessageHelpers;`).

The app's package name is `com.jk.smarttubephone`. The pictures on the main page are drawn by
[`docs/art`](art): run `npm install && node render.js` there after changing a screen.
