# Privacy

SmartTube Phone (`com.jk.smarttubephone`) runs on your device. The project has no servers, and the app
has no analytics, no ads of its own and no crash reporting. The developer receives nothing about you or
what you watch.

## What the app connects to

| Service | When | What it gets |
|---|---|---|
| YouTube and Google | Always: this is where videos, images, search, comments and sign-in come from | What any YouTube client sends: your IP address, what you search for and watch, and your account if you sign in |
| [SponsorBlock](https://sponsor.ajay.app) | On by default, can be turned off in Settings | The ID of the video |
| [DeArrow](https://dearrow.ajay.app) | If you turn it on | The IDs of the videos shown |
| [Return YouTube Dislike](https://returnyoutubedislike.com) | To show dislike counts | The ID of the video |
| Google Drive | If you set up Drive backups | A backup of the app's settings, in your own Drive |
| Your TV | When you cast | The video and playback commands, through YouTube's servers. TVs on the same Wi-Fi are found on the local network |

These services see your IP address, as any website does, and have their own privacy policies.

## What stays on your device

Settings, search history and the sign-in tokens are kept in the app's own storage. Android may include
them in your phone's own backup if you have that switched on. The app never sees your Google password.
To revoke its access, go to [your Google account](https://myaccount.google.com/security) and remove
**YouTube TV** from the connected apps.

Backups you make in the app are written to its own folder and to Documents.

## Contact

Open an issue in this repository. Issues are public, so leave personal details out.
