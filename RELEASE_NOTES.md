<div align="center">

  <img src="assets/release.jpeg" alt="SUNAA 3.0.0 release" width="100%">

  # SUNAA 3.0.0

  **Beyond the music lies your next obsession.**

  Android and Windows. One project. One release.

</div>

> SUNAA 3.0.0 is a modified, rebranded derivative of SUNAA, which is itself a fork of Orpheon / Myspoti. Original credits stay in place. The GPL-3.0 license stays in place. See `THIRD_PARTY_NOTICES.md` for the full list.

---

## Table of contents

- [At a glance](#at-a-glance)
- [Download](#download)
- [What is new in 3.0.0](#what-is-new-in-300)
  - [New name, new package, same app](#new-name-new-package-same-app)
  - [SUNAA for Windows](#sunaa-for-windows)
  - [About page: SUNAA for Windows chip](#about-page-sunaa-for-windows-chip)
  - [Canvas providers](#canvas-providers)
  - [New logo everywhere](#new-logo-everywhere)
  - [Downloads and storage](#downloads-and-storage)
  - [Pages and polish](#pages-and-polish)
- [SUNAA for Windows in detail](#sunaa-for-windows-in-detail)
  - [What you need](#what-you-need)
  - [Setup steps](#setup-steps)
  - [What works on Windows](#what-works-on-windows)
  - [What only works on Android](#what-only-works-on-android)
  - [How Windows playback works](#how-windows-playback-works)
- [Canvas in detail](#canvas-in-detail)
  - [Provider choices](#provider-choices)
  - [Why Canvas did not show](#why-canvas-did-not-show)
  - [Settings that control Canvas](#settings-that-control-canvas)
- [Android in detail](#android-in-detail)
  - [Music accounts](#music-accounts)
  - [Playback](#playback)
  - [Lyrics](#lyrics)
  - [Library and pages](#library-and-pages)
  - [Downloads](#downloads-1)
  - [Appearance](#appearance)
  - [Privacy](#privacy)
- [All files in this release](#all-files-in-this-release)
- [Install and update](#install-and-update)
  - [Android](#android)
  - [Windows](#windows)
  - [Obtainium](#obtainium)
- [Signing and trust](#signing-and-trust)
- [Known limits](#known-limits)
- [For developers](#for-developers)
- [Credits and license](#credits-and-license)

---

## At a glance

| | |
|---|---|
| App | SUNAA |
| Version | 3.0.0 |
| Android package | `com.iamyuvraj0.vela` (debug builds add `.debug`) |
| Android | 10 or later, phone / TV / Wear OS |
| Windows | 10 or 11, 64-bit |
| License | GPL-3.0 |
| Based on | SUNAA (`caruno-git/SUNAA`), itself a fork of Orpheon / Myspoti (`kota-zo/myspoti`) |

SUNAA is a music player for your Spotify account. It draws its own screens. It drives the official Spotify Web Player in the background. Your plays count for artists. Your plays show in your history. Your plays count in your Wrapped — the same as in a browser.

You can also choose YouTube Music in the Android app. YouTube Music gives you its own Home, library, and playback. You switch accounts in Settings. Likes and playlists do not copy between services.

---

## Download

Get every file from [the latest release on GitHub](https://github.com/null-yuvi/SUNAA/releases/latest).

| File | For | Notes |
|---|---|---|
| `app-arm64-v8a-release.apk` | Android phones, 64-bit | Most phones today |
| `app-armeabi-v7a-release.apk` | Android phones, 32-bit | Older phones |
| `app-universal-release.apk` | Any Android device | Largest file; works everywhere |
| `SUNAA-3.0.0.msi` | Windows 10/11 | Normal installer. Recommended. |
| `SUNAA-3.0.0.exe` | Windows 10/11 | Same app, no install step |

> Direct download links start the file at once:
> `https://github.com/null-yuvi/SUNAA/releases/latest/download/SUNAA-3.0.0.msi`
> `https://github.com/null-yuvi/SUNAA/releases/latest/download/SUNAA-3.0.0.exe`

---

## What is new in 3.0.0

### New name, new package, same app

- The app is now **SUNAA 3.0.0**. The app shows only `v3.0.0` — no build hash, no variant text.
- The Android package is **`com.iamyuvraj0.vela`**. Debug builds use `com.iamyuvraj0.vela.debug`.
- Releases are signed with the SUNAA release key (alias `vela`). Certificate SHA-256: `89:44:4D:67:12:BE:33:6B:16:73:57:31:45:79:F3:0A:31:B5:15:3F:B9:DD:6F:1E:14:0B:14:C2:F2:BA:85:98`.
- The old SUNAA package (`app.sunaa.dev`, Caruno key) is a different app. It stays installed side by side. SUNAA 3.0.0 does not overwrite it and does not remove it.
- Updates come from [null-yuvi/SUNAA](https://github.com/null-yuvi/SUNAA) on GitHub.
- A few internal names stay on purpose, so your saved data keeps working: the source id `revera:ytmusic`, the backup schema `revera-settings-backup`, the prefs file `revera_announcements`, and the legacy `Download/Revera` folder. You never see these in the UI.

### SUNAA for Windows

SUNAA now ships for Windows, built from this same repository. There is no copied project and no second codebase to drift out of date.

- New standalone `:desktop` module in `base/`. It sits next to `:app`.
- It reuses the shared code as-is: `:api`, `:api-spotify`, `:host-cdp`, and `:engine`.
- No Android file changed to build the desktop app. Android is unaffected.
- The app launches system Chrome (or Edge) itself, with a SUNAA-owned profile and a debug port on your own machine only.
- You sign in to Spotify once, in that Chrome window. The session stays saved in SUNAA's profile folder.
- Full setup steps: [`docs/desktop.md`](docs/desktop.md).

### About page: SUNAA for Windows chip

- The Android About page has a new chip/tile: **SUNAA for Windows**, with a Windows icon.
- Tapping it opens a separate page inside the app. No browser needed.
- That page explains what you need, the setup steps, and the SmartScreen note.
- It has two big download buttons. The `.msi` button and the `.exe` button open the direct GitHub release download, so the file starts downloading right away.
- The classic About sheet (the small sheet in the Classic look) has the same row. It opens the releases page.

### Canvas providers

Canvas is the short looping video behind the song in the player. It did not show for many songs. Now you can choose where Canvas comes from.

- **Spotify** — the Pathfinder GraphQL `canvas` operation. This is the same catalogue the player streams from.
- **Canvaz** — Spotify's `canvaz-cache` service (protobuf). Only accepts `https://canvaz.scdn.co/*.mp4` links.
- **BetterLyrics** — `https://artwork.boidu.dev/?s=<song>&a=<artist>&storefront=us`.
- **All** — tries Spotify first, then Canvaz, then BetterLyrics. This is the default.
- The choice lives in **Settings → Canvas**, in both the Classic and the Immersive look.
- A missed lookup is no longer cached forever. A miss is trusted for 60 seconds only. After that the app tries again.
- Changing the provider clears cached misses at once.
- Wi-Fi-only and low-data rules still apply. See [Settings that control Canvas](#settings-that-control-canvas).

### New logo everywhere

- One headphones mark. No more tint. The mark stays black in every launcher variant.
- New launcher icons: adaptive icon, mipmap PNGs, Wear OS, and the notification icon.
- The same mark shows on the splash screen, the welcome row, the About hero, and the update dialog — as a white silhouette on dark `#181818`.
- Accent colour no longer tints the logo. The logo reads the same in every colour scheme.

### Downloads and storage

- Visible downloads save to `Download/SUNAA`. The app still reads `Download/Revera`, `Download/Orpheon`, and `Music/Orpheon`, so old files keep playing.
- Four separate storage limits. You set a size for downloads, for the media cache, for Canvas, and for artwork — each on its own.
- Lower a limit and the cache trims at once. You do not wait for the next start.
- Downloaded files carry the song's lyrics and cover inside the file (MP3, M4A, FLAC), plus a `.lrc` sidecar for FLAC.
- A lyrics badge on track rows tells you which songs have synced lyrics. It checks over Wi-Fi only, and it caches the answer.

### Pages and polish

- New **Privacy** page in About. It opens inside the app and reads from `assets/privacy.md`, so the page and the file always match.
- Settings search. Type to find a setting by name.
- Canvas-only cache clear. You can clear Canvas videos without touching downloads.
- The profile card now opens your in-app Spotify profile (`profileRoute`) — the page inside SUNAA, not a web claim page.
- The badge server URL is blank by default. No user id leaves your phone unless you turn badges on.

---

## SUNAA for Windows in detail

### What you need

- Windows 10 or 11, 64-bit.
- Google Chrome or Microsoft Edge, installed.
- A Spotify account. A free account works. Note: the Web Player plays on demand for Premium only — that limit is Spotify's, not SUNAA's.

SUNAA keeps its own data in `%LOCALAPPDATA%\SUNAA\`:

| Path | What it is |
|---|---|
| `chrome-profile\` | The Chrome profile SUNAA opens. Your Spotify sign-in lives here. |
| `desktop.log` | Diagnostics. Useful if you report a bug. |
| `device-id.txt` | A stable device id, so Spotify Connect sees this PC as one device. |

### Setup steps

1. Download `SUNAA-3.0.0.msi` (normal installer) or `SUNAA-3.0.0.exe` (portable, no install) from the release page.
2. Open the file. Windows may show an unknown-publisher or SmartScreen warning. This is normal for a self-signed certificate. Choose **More info → Run anyway**. Only do this with files from the official GitHub release.
3. Finish the install and start **SUNAA**. A Chrome window opens on the Spotify Web Player.
4. Sign in to Spotify in that Chrome window, once. SUNAA detects the signed-in session and opens its main screen. Later starts reuse the saved session — no sign-in again.
5. Use SUNAA like you do on Android: Home, Search, Your Library, Liked Songs, Recently played, My profile, album/playlist/artist pages, synced lyrics, and the player bar.

### What works on Windows

- **Home** — your shelves, your playlists, your mixes.
- **Search** — songs, albums, artists, playlists, shows.
- **Your Library** — playlists, albums, artists, shows. Create a playlist. Rename a playlist. Add and remove tracks. Follow and unfollow.
- **Liked Songs** — paged list, loads as you scroll.
- **Recently played** — what you played, on every device.
- **My profile** — your top tracks and artists, for 4 weeks, 6 months, or all time.
- **Detail pages** — album, playlist, artist (top tracks, releases, related artists), show and episodes, audiobook, other users' profiles.
- **Synced lyrics** — the active line follows playback. Click a line to seek. Toggle credits on and off.
- **Player bar** — play/pause, next/previous, seek bar, shuffle on/off, repeat cycle, like/unlike the current song.
- **Queue panel** — see what plays next. Jump to a queued song.
- **Devices panel** — see your Spotify Connect devices. Move playback to another device. Pull playback to this PC. Set the volume.
- **Volume slider** in the player bar.

### What only works on Android

These need Android. The Windows app does not fake them:

- Offline downloads and download-source extensions (audio files on your phone).
- YouTube Music account (the desktop session is Spotify/Chrome only).
- Android Auto, notifications, widgets.
- Local-file Cast.
- Canvas video playback (no video player on desktop yet — the Android app has it, see below).

### How Windows playback works

- SUNAA launches Chrome itself, with a SUNAA-owned profile, on a free localhost debug port. No Windows Firewall prompt.
- It drives the open.spotify.com Web Player page through the existing `:host-cdp` bridge — the same bridge the Android app uses internally.
- The app is "ready" only when the page is ready **and** you are signed in (token is not anonymous). This matches the Android runtime.
- The bridge re-injects on every page load, and a 2-second poll keeps the session alive.
- If you land on the accounts.spotify.com page with a saved `sp_dc` cookie, SUNAA sends you back to the player on its own.
- Everything goes to `desktop.log` in `%LOCALAPPDATA%\SUNAA\` if something goes wrong.

---

## Canvas in detail

### Provider choices

| Provider | Source | Best for |
|---|---|---|
| Spotify | Pathfinder GraphQL `canvas` operation | Songs where Spotify has an official Canvas |
| Canvaz | `spclient.wg.spotify.com/canvaz-cache/v0/canvases` (protobuf) | Songs Spotify's GraphQL path misses |
| BetterLyrics | `artwork.boidu.dev` | Songs with a BetterLyrics video |
| All (default) | Spotify → Canvaz → BetterLyrics | Least setup. Tries each in order. |

Android and desktop share the same `SpotifyTrackExtras.canvas()` code through a `sourceFor` setting. The setting is read at start from `settings_prefs` / `canvas_source`.

Not implemented: Apple Music, TIDAL, and extension-module providers. No reliable public endpoint could be verified for them. The extension `extras.canvas` typed method already exists, so a future module can provide Canvas through it.

### Why Canvas did not show

Three causes, all fixed:

1. **A miss poisoned the cache forever.** Once a lookup failed, the app trusted the empty answer for good. Now a miss is trusted for 60 seconds (`CANVAS_MISS_MS`), then the app tries again. Changing the provider clears misses at once (`forgetCanvas()`).
2. **Only one source existed.** If the single Spotify GraphQL path had no Canvas for a song, you got the cover — forever. Now three sources feed one setting.
3. **Gating hid failures.** Canvas only fetches when energy policy allows it, data saver is off, Wi-Fi-only is satisfied on metered networks, and playback is not buffering. That is correct behaviour — but with a poisoned miss cache, one gated moment became a permanent empty result.

### Settings that control Canvas

- **On/off** — the master Canvas switch.
- **Provider** — Spotify / Canvaz / BetterLyrics / All (new).
- **Wi-Fi only** — on metered networks, Canvas stays off unless you allow it.
- **Cache limit** — part of the four storage limits. Canvas videos live in the media cache.
- **Clear cached media** — deletes cached Canvas videos and streamed songs. Downloads stay.
- **Energy saver / data saver** — when either is on, Canvas stays off, and the settings page says so.

---

## Android in detail

### Music accounts

- **Spotify** — sign in on Spotify's own login page. Your Home, library, and playback use your account.
- **YouTube Music** — choose it in Settings → Accounts → Music account. Sign in on Google's own page. Home and Your Library then use that account: compact shelves, speed dial and pins, liked music, albums and playlists. Likes, dislikes, and playlist changes go to YouTube Music.
- Switching accounts does not copy likes or playlists between services.

### Playback

- Pick any song. Shuffle (Spotify shuffle, Smart Shuffle, or SUNAA's own shuffle that plays every song once before any repeat). Repeat (all, the song for good, the song once). Crossfade. Sleep timer.
- Spotify Connect: play on your speaker, your TV, your PC. Move playback between devices.
- Android Auto for the car.
- For extension, downloaded, and device songs: 10-band equalizer with presets, playback speed, and skip silence.
- Tracks stream through the official Web Player (Spotify) or YouTube Music's web player, hidden inside the app. The native queue, transport controls, and lyrics follow their playback. Background playback keeps going after you close the app (opt-in for YouTube Music).
- Autoplay and "continue after playlist" are separate switches. Autoplay is about following a single song. Continue-after-playlist is off by default. Recommendations stay outside the playlist itself.

### Lyrics

- Word-by-word synced lyrics, with line-by-line fallback.
- Song meanings from Genius.
- Lyrics providers: Spotify, BetterLyrics, and translation options.
- Downloaded songs keep lyrics offline, and carry them inside the file (see Downloads).
- The lyrics badge on track rows (Wi-Fi only, cached) shows which songs have synced lyrics before you play them.

### Library and pages

- Home, Search, Browse, New releases.
- Your Library with folders.
- Artist, album, playlist, and profile pages.
- Podcasts and shows/episodes.
- Recents, top tracks, listening stats and recap.
- Two looks: **Classic** and **Immersive**. Same data, same playback — pick the one you like. Both looks got the Canvas provider picker and the SUNAA for Windows row.

### Downloads

- SUNAA has no download source of its own. Install a **download-source extension** (Settings, Extensions). The extension decides where files come from and in which formats (FLAC, M4A, MP3).
- SUNAA keeps downloaded files, refuses a file that is not the song's length, and keeps downloaded playlists in step: a song you add on Spotify downloads by itself.
- Visible files go to `Download/SUNAA`. Old locations (`Download/Revera`, `Download/Orpheon`, `Music/Orpheon`) still read, so nothing is lost in the rename.
- Lyrics and cover are embedded in the file: USLT+SYLT / APIC for MP3, ©lyr / covr for M4A, Vorbis LYRICS + PICTURE and an `.lrc` sidecar for FLAC — embedded before the public scan and before private encryption.
- Download quality: require the selected level, or prefer it. "Require" checks the file and rejects anything below it. "Prefer" allows a fallback and marks it in Downloads.
- Four storage limits: downloads, media cache, Canvas, artwork. Each on its own. Lower a limit and the cache trims right away.

### Appearance

- Classic and Immersive looks. Immersive cover size slider (capped at 45% of the old full-screen range) plus a separate full-screen cover art switch. The regular size is kept when you switch modes.
- Accent launcher icon variants keep their tinted foregrounds; the main mark stays black.
- Russian display settings translations included.

### Privacy

- The Privacy page in About reads `assets/privacy.md` — one wording for the page and the file.
- The badge server URL is blank by default. No user id leaves your phone unless you opt in.
- Spotify sign-in happens on Spotify's own login page. YouTube Music sign-in happens on Google's own page.
- Diagnostics: secrets are masked in the diagnostic log.

---

## All files in this release

| File | Size | What |
|---|---|---|
| `app-arm64-v8a-release.apk` | ~64 MB | Android, 64-bit phones |
| `app-armeabi-v7a-release.apk` | ~52 MB | Android, 32-bit phones |
| `app-universal-release.apk` | ~92 MB | Android, any device |
| `SUNAA-3.0.0.msi` | ~64 MB | Windows installer (signed) |
| `SUNAA-3.0.0.exe` | ~65 MB | Windows portable exe (signed) |

APK names in the release use the `SUNAA-<version>-ARMv8.apk` style for the in-app updater (via `api.github.com`). All APKs report `package: name='com.iamyuvraj0.vela'`, `versionCode='30007'`, `versionName='3.0.0'`, label `SUNAA`, and verify with `apksigner`.

---

## Install and update

### Android

1. Download the APK for your device from [the latest release](https://github.com/null-yuvi/SUNAA/releases/latest) — `ARMv8` for 64-bit, `ARMv7` for 32-bit, or `universal`. Android 10 or later. Android asks once to allow installs from your browser or file manager. Allow it, then open the file.
2. Choose your music account and sign in: Spotify, or YouTube Music.
3. Pick the sound quality. Allow what you want (notifications, Bluetooth, local files). You are in.
4. Updates: download from the releases page, or check for updates inside Settings.

> SUNAA 3.0.0 is a new package (`com.iamyuvraj0.vela`). It installs next to the old SUNAA app. Your old downloads still play in the old app; SUNAA 3.0.0 reads the old folders too.

### Windows

1. Download `SUNAA-3.0.0.msi` (or the `.exe`) from the release page.
2. Open it. If Windows warns about an unknown publisher, choose **More info → Run anyway** (see [Signing and trust](#signing-and-trust)).
3. Finish the install, start SUNAA, and sign in to Spotify once in the Chrome window SUNAA opens.

### Obtainium

Open **Add app** and enter `https://github.com/null-yuvi/SUNAA`. Pick `ARMv8` (64-bit) or `ARMv7` (32-bit). If you added SUNAA before, replace that source with the GitHub link. You do not need to uninstall.

---

## Signing and trust

### Android

- Signed directly with the SUNAA release key (alias `vela`, `SHA-256: 89:44:4D:67:12:BE:33:6B:16:73:57:31:45:79:F3:0A:31:B5:15:3F:B9:DD:6F:1E:14:0B:14:C2:F2:BA:85:98`). No lineage rotation.
- Verify any APK yourself: `aapt dump badging` should show `package: name='com.iamyuvraj0.vela' versionCode='30007' versionName='3.0.0'`, and `apksigner verify --verbose --print-certs` should pass.

### Windows

- The `.exe` and `.msi` are signed with a self-signed certificate, subject `CN=SUNAA`, SHA-256, timestamped (DigiCert). Signing is done locally with `osslsigncode` 2.16 (SHA-256 verified download) and the cert in gitignored `build_tools/` — the `.pfx` is never committed.
- A self-signed signature proves the file did not change after signing. It does **not** remove the SmartScreen reputation warning on other machines. Removing that warning for everyone needs a paid OV/EV code-signing certificate. Until then: download only from the official GitHub release, and choose **More info → Run anyway**.
- Check it yourself in PowerShell: `Get-AuthenticodeSignature .\SUNAA-3.0.0.msi` — signer subject should read `CN=SUNAA`. Status `UnknownError` ("terminated in a root certificate which is not trusted") is expected for a self-signed cert on a machine that does not trust it.
- Full signing steps for maintainers: [`docs/desktop.md`](docs/desktop.md).

---

## Known limits

- **Canvas on Windows**: not supported. Desktop has no video player dependency yet.
- **Canvas providers not included**: Apple Music, TIDAL, and extension-module providers. No reliable public endpoint was verified. The extension `extras.canvas` hook exists for a future module.
- **Canvas live check pending**: the providers compile and the settings work, but a clip playing on a real signed-in phone still needs a manual check with a known-Canvas track. Please test on your phone: Settings → Canvas → pick a provider, play a Canvas song, confirm the clip shows.
- **Windows SmartScreen**: self-signed. See [Signing and trust](#signing-and-trust).
- **Free Spotify accounts on Windows**: the Web Player only plays on demand for Premium. That is Spotify's rule.
- **Android-only features stay Android-only**: offline downloads, YouTube Music account, Android Auto, notifications/widgets, local-file Cast.
- **Emulator note**: the x86_64 emulator build can be slow to start. The phone builds (arm64) are the reference.

---

## For developers

Runnable from `base/`. Requirements: JDK 17+ and the Android SDK (compileSdk 37).

```bash
# Android debug
./gradlew :app:assembleDebug

# Android signed release (SUNAA key in base/keystore/)
./gradlew :app:assembleRelease :app:collectApks \
  -PappVersionName=3.0.0 -PappVersionCode=30007

# Windows desktop installers (MSI + EXE on Windows; deb/dmg skipped)
./gradlew :desktop:packageDistributionForCurrentOS

# Run the desktop app without packaging
./gradlew :desktop:run

# Unit tests
./gradlew testDebugUnitTest

# Live API tests (desktop Chrome, signed-in Web Player)
google-chrome --user-data-dir="$HOME/.myspoti-chrome" --remote-debugging-port=9222
./gradlew :host-cdp:test -Pcdp=http://localhost:9222
```

Module map:

- **`:api`** — the contract the UI talks to: player, search, catalog, library, playlists, home, podcasts, users, lyrics, devices, Jam.
- **`:api-spotify`** — the Spotify implementation, including Canvas providers (`CanvasSource` in `SpotifyCanvas.kt`).
- **`:api-web`** — the shared page bridge and playback state. **`:api-ytmusic`** — YouTube Music reads, mutations, Home, and its web-player bridge.
- **`:host-android`** — Android WebView hosts, playback service, media session, notification, Android Auto.
- **`:host-cdp`** — the same API on desktop Chrome. Playback, signing gate, and the bridge the Windows app uses.
- **`:extensions`** / **`:extensions-cli`** — the extension sandbox (plain JVM) and its desktop runner.
- **`:app`** — the Compose UI, Classic and Immersive.
- **`:desktop`** — the Windows app (Compose Desktop). `ChromeLauncher.kt`, `DesktopSession.kt`, `Main.kt`, `Details.kt`, `MoreScreens.kt`.

Every push builds and tests on GitHub Actions. A `vX.Y.Z` tag publishes a stable release. A `vX.Y.Z-beta.N` tag publishes a beta (prerelease; `tools/check_tag.py` checks the number).

More: [`docs/desktop.md`](docs/desktop.md), [`docs/api`](docs/api), `base/api-spotify/README.md`.

---

## Credits and license

SUNAA 3.0.0 is based on SUNAA (`caruno-git/SUNAA`), itself a GPL-3.0 fork of Orpheon / Myspoti (`kota-zo/myspoti`). The Immersive look comes from BitChord. Credits for BitChord, Spotui, InnerTune, and the other projects are in `THIRD_PARTY_NOTICES.md` and stay credited. Myspoti is named as the origin, per the GPL-3.0 notice in `LICENSE`.

Full changelog: [`CHANGELOG.md`](CHANGELOG.md). Fork notes: [`FORK.md`](FORK.md). Desktop docs: [`docs/desktop.md`](docs/desktop.md).

<div align="center">

**SUNAA — Beyond the music lies your next obsession.**

</div>
