# My IPTV

### [⬇ Download latest version](../../releases/latest)

![My IPTV](docs/mockup.png)

An IPTV player for Android, Google TV, LG and Samsung. No channels or content included; add your own playlist.

## Features
- Xtream API login and M3U playlists
- Live TV, Movies, TV Shows, categories, search
- Channel logos and posters from your provider
- Favourites
- Account expiry and connection details
- Settings panel with daily or weekly data updates
- 4 screens (needs provider and device support)
- TV mode and Phone mode, remote control support
- Android: native player, AC3/EAC3/DTS audio, audio and subtitle selection
- Android: in-app update

**Also:** TV guide (Xtream, M3U with XMLTV, MAC portal). Recording and MAC (Stalker) login with TV, Movies and Shows are Android only.

## Screenshots (demo data)
![TV](docs/home.png)
![Login](docs/login.png)
![Channels](docs/browse.png)
![Settings](docs/settings.png)
![Player](docs/player.png)
![4 screens](docs/four-screens.png)
<img src="docs/phone.png" width="300">

## Download
On the Releases page: `android.apk`, LG `.ipk`, Samsung `.wgt` (sign it in Tizen Studio before installing).

## Install
See the [install guide](INSTALL.md) for Android, LG and Samsung.

## Setup
1. Settings > Secrets and variables > Actions: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`.
2. Settings > Pages: branch `main`, folder `/docs`.
3. Every push builds and publishes a release automatically.
