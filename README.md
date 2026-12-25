<div align="center">

  <img src="assets/sunaa_logo.png" width="140" height="140" alt="SUNAA logo">

  # SUNAA

  **Beyond the music lies your next obsession.**

  <p>
    <a href="https://github.com/null-yuvi/SUNAA/releases/latest"><img src="https://img.shields.io/badge/%E2%AC%87%20Download-SUNAA%203.0.0-7C4DFF?style=for-the-badge" alt="Download SUNAA"></a>
    <a href="https://github.com/null-yuvi/SUNAA"><img src="https://img.shields.io/badge/GitHub-Source%20code-181717?style=for-the-badge&logo=github&logoColor=white" alt="Source code"></a>
    <a href="https://discord.gg/BkXrRARCMf"><img src="https://img.shields.io/badge/Discord-Join-5865F2?style=for-the-badge&logo=discord&logoColor=white" alt="SUNAA Discord"></a>
  </p>

  <p>
    <img src="https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white" alt="Android 10+">
    <img src="https://img.shields.io/badge/Android%20TV-supported-3DDC84" alt="Android TV">
    <img src="https://img.shields.io/badge/Wear%20OS-supported-3DDC84" alt="Wear OS">
    <img src="https://img.shields.io/badge/Windows-10%2F11-0078D6?logo=windows&logoColor=white" alt="Windows desktop app">
    <img src="https://img.shields.io/badge/License-GPL--3.0-blue" alt="GPL-3.0">
  </p>

</div>

**SUNAA is a music player for Android, Android TV, Wear OS and Windows.** Use Spotify, or choose YouTube Music in the Android app for its Home, library and web playback. Offline downloads come from the built-in sources or from extensions you install; service-specific features depend on the selected account.

<p align="center">
  <sub>A fork of <a href="https://github.com/caruno-git/Revera">caruno-git/Revera</a> (GPL-3.0), itself a fork of <a href="https://github.com/kota-zo/Orpheon">kota-zo/Orpheon</a>, formerly Myspoti. SUNAA 3.0.0 is a modified, rebranded derivative of Revera: the code base is Revera's, and the SUNAA name, icon and presentation come from SUNAA 2.x. Original authorship and the GPL-3.0 notices are kept; see <a href="#credits">Credits</a> and <code>THIRD_PARTY_NOTICES.md</code>.</sub>
</p>

<p align="center">
  <a href="https://github.com/null-yuvi/SUNAA/releases/latest"><b>⬇ Download this fork — ARM64 (ARMv8) &amp; 32-bit (ARMv7) APKs</b></a>
</p>

## What is it?

SUNAA is an Android music app that you install yourself. Spotify accounts sign in on Spotify's own login page; YouTube Music uses Google's own page. The sections below describe Spotify features unless YouTube Music is named explicitly. A free Spotify account is enough.

For Spotify account playback, the official Spotify Web Player plays the music, hidden inside the app, with your phone's DRM. SUNAA draws its own screens on top and drives it. Your plays are reported to Spotify exactly as in a browser: they count for the artists, in your history and in your Wrapped.

<h3 id="screenshots" align="center">Screenshots</h3>

<p align="center">Two looks, switched in Settings → Look. The Immersive look comes from <a href="https://github.com/kushagrasinghx/BitChord">BitChord</a>: see <a href="#bitchord">Credits</a>.</p>

<p align="center"><b>Immersive</b></p>

<div align="center">

<img src="assets/Immersive-Homepage.jpeg" width="30%" alt="Immersive home">
<img src="assets/Immersive-Player-Style.jpeg" width="30%" alt="Immersive player">
<img src="assets/Immersive-Artist-Profile.jpeg" width="30%" alt="Immersive artist profile">

</div>

<p align="center"><b>Classic</b></p>

<div align="center">

<img src="assets/Classic-Homepage.jpeg" width="30%" alt="Classic home">
<img src="assets/Classic-Player.jpeg" width="30%" alt="Classic player">
<img src="assets/Classic-Artist-Profile.jpeg" width="30%" alt="Classic artist profile">

</div>

<h3 id="player-styles" align="center">Player styles</h3>

<p align="center">Next to Classic and Immersive, the Immersive look has six more player screens (Immersive settings → <b>Player styles</b>): Little (V5), Modern (V2), Expressive (V6), Material Extended (V9), Editorial (V10) and Kinetic (V11). Each is a full player screen with its own layout, colours and motion, ported from <a href="https://github.com/ArchiveTune">ArchiveTune</a> (GPL-3.0, credit kept). Swipe the artwork left or right to change the song. Tap the artist name to open the artist profile page.</p>

<p align="center"><b>Little (V5)</b></p>

<div align="center">

<img src="assets/Little-Player-Style.jpeg" width="80%" alt="Little (V5) player style">

</div>

<p align="center"><b>Editorial (V10)</b> &nbsp;·&nbsp; <b>Kinetic (V11)</b></p>

<div align="center">

<img src="assets/Editorial-Player-Style.jpeg" width="30%" alt="Editorial (V10) player style">
<img src="assets/Kinetic-Player-Style.jpeg" width="30%" alt="Kinetic (V11) player style">

</div>

<h3 id="features" align="center">Features</h3>

<details>
<summary><b>What you get (expand)</b></summary>
<br>

**Why SUNAA**

- **Offline downloads:** SUNAA ships built-in download sources (YouTube Music, KuGou and Melzo), and you can install more **download-source extensions** (Settings → Sources → Extensions). Download a song, an album, a playlist or all your Liked Songs, and listen with no connection: on the plane, in the metro, with no data. The source decides where the files come from and in which formats (FLAC, M4A or MP3). SUNAA keeps private downloads encrypted on your phone, refuses a file that is not the song's length, and keeps downloaded playlists in step: songs you add on Spotify download by themselves.
- **And everything you expect from Spotify, and more:** your home, search, library, playlists, podcasts, Spotify Connect and Android Auto, plus **word-by-word lyrics** and **song meanings from Genius**.

**Listening**

- Spotify Home, search, Browse, New releases, Your Library with folders, artist, album, playlist and profile pages; or YouTube Music Home, library, search, albums and playlists when it is selected.
- Pick any song: shuffle (Spotify's, or SUNAA's own that plays every song once before any repeats), Smart Shuffle, the queue (drag to reorder), repeat (all, the song for good, the song once), crossfade, sleep timer.
- For extension, downloaded and device songs: a 10-band **equalizer** with presets, playback speed and skip silence; **Stats for nerds** shows the codec, sample rate, bit depth, bitrate and output of what plays.
- Podcasts and audiobooks, with their own player (speed, ±15 s, mark as played).
- Spotify Connect, Jam, Bluetooth with your headphones' name, lock screen, notification, widget and Android Auto.

**Lyrics**

- Synced lyrics, word by word when a source has the timing (or line by line, your choice in Settings), with translation.
- **Song meanings from Genius**: a light bulb for the story of the song, and a long press on an underlined line for its explanation, translated into your language.

**Your playlists**

- Create, edit (name, description, cover), sort, make public, private or collaborative.
- **Add songs** from a Spotify search inside the playlist, with suggestions.
- **Collaborative playlists**: invite friends with a link, see who is in, and who added each song.
- Share any song, album, artist or playlist as a **Spotify Code** (scannable in the Spotify app) or a link.

**Offline**

- With the built-in sources or a download-source extension: download songs, albums, playlists and Liked Songs, in the formats the source offers (or re-encoded to small AAC on the phone).
- Private downloads are encrypted and stay in SUNAA; the visible-files setting saves files in Download/SUNAA. Downloaded lists can stay in step with the selected service, including YTM playlists.
- Your local audio files too.

**Extensions**

- Scripts written by other people, in a sandbox: lyrics from other sources, where a song's audio or download comes from, Home sections, menu entries, tools that use your Spotify account.
- Installing shows what an extension will do (each action with its author's reason, the critical ones marked) and asks for one tick: you install it on your own responsibility. An extension gets every action it lists, or is not installed; an update that asks for more waits for your OK and shows only what changes.
- For Spotify tracks, an audio-source extension can play a recording in the local player, falling back to Spotify when it has nothing. YTM account streams use its web player; downloaded YTM files use the local player.
- An extension can bring its own settings to Settings, Playback or Downloads (its quality, per network if it likes): the first source of the order shows its own, and an extension above Spotify replaces Spotify's quality settings there.
- New to extensions? [The user guide](docs/extensions/GUIDE.md): the kinds, installing one, the order of the sources, and what to do when one does not work (Android Auto and Android TV too).
- For authors: [the extensions API](docs/extensions/API.md), and a desktop runner to test without a phone.

**And also**

- Your recap: your top songs, artists and albums, kept on your phone.
- **Live Radio**, off until you turn it on (Settings → Playback): internet radio from the free [Radio Browser](https://www.radio-browser.info) directory, https streams only, favorites kept on your phone. Searches go to Radio Browser, and each station's logo and stream come from that station's own server.
- 73 languages and regional variants, following the phone or picked by hand.
- Data saver, battery saver, AMOLED black, accent colour.
- Immersive cover sizing: a slider for the regular cover size, followed by a separate **Full-screen cover art** switch. The regular slider stops at 45% of the former square-to-full-screen range and keeps its value when full screen is turned on.

</details>

<details>
<summary><b>YouTube Music</b></summary>
<br>

Choose **Settings → Accounts → Music account → YouTube Music** and sign in on Google's own page. Home and Your Library then use that account: compact shelves, speed dial and pins, liked music, albums and playlists. Likes, dislikes and playlist changes are sent to YouTube Music. Switching the music account does not copy likes or playlists between services.

Tracks stream through YouTube Music's web player inside SUNAA. The native queue, transport controls and lyrics follow its playback; the page stays active while music plays in the background. To keep music playing after removing SUNAA from recent apps, enable **Continue playing after closing the app** in Playback settings.

With **Autoplay** on, single tracks and downloaded YTM songs can load similar tracks when online. **Continue after playlist** is a separate Playback switch, off by default. Recommendations stay outside the playlist itself; the playlist ends at its own last entry. YTM queue filters use the service's own recommendations.

A download-source extension can also download YTM tracks, albums and playlists. Existing sources may find a matching recording on Spotify before looking for a file; availability depends on the extension and the recording. The download keeps the original YTM identity and plays locally, including after a restart. Similar tracks after a download need an internet connection. Streaming does not automatically save a complete offline copy of every track.

</details>

<details>
<summary><b>New since 1.1</b></summary>
<br>

Version 2.0 is a new app, rebuilt from the ground up.

- 🚀 **A new engine**: faster screens, quicker skips, and playback that recovers by itself when Spotify's player stumbles.
- 🎧 **Downloads through extensions** instead of built-in YouTube audio, encrypted on your phone.
- 🎤 **Word-by-word lyrics**, from more sources, with **Genius song meanings**.
- 👥 **Collaborative playlists**, an **Add songs** screen, and full playlist editing.
- 🔀 **Smart Shuffle**, a draggable queue, crossfade.
- 🎙️ **Podcasts and audiobooks** are back, with their own player and downloads.
- 📷 **Spotify Codes** to share, and profiles, Recents, Browse and New releases.
- 🌍 **Four new languages**, in-app updates and a diagnostic report you can send in one tap.

Every change is in the [changelog](CHANGELOG.md).

</details>

<h3 id="start" align="center">Get started</h3>

<details>
<summary><b>Install and sign in (expand)</b></summary>
<br>

1. Download the APK matching your device (`ARMv8` for 64-bit, `ARMv7` for 32-bit, or `universal` / `TV`) from [this fork’s latest release](https://github.com/null-yuvi/SUNAA/releases/latest) and open it (Android 10 or later). Android asks once to allow installs from your browser or file manager.
2. Choose your music account and sign in: Spotify, or YouTube Music for its Android Home, library and playback.
3. Pick the sound quality, allow what you want (notifications, Bluetooth, local files…), and you are in.

**Windows desktop app**

SUNAA also has a Windows 10/11 (64-bit) desktop app, built from this same repository. It plays through the Spotify Web Player in a Chrome/Edge window that SUNAA opens for you: start SUNAA, sign in to Spotify once in that window, and use Home, Search, Your Library, Liked Songs, Recently played, My profile, the full player (queue, devices, volume, synced lyrics), Canvas clips and a fullscreen focus mode. Build the installers with `./gradlew :desktop:packageDistributionForCurrentOS` from `base/`; the desktop installers are signed and attached to a release by hand, so CI builds Android APKs only. The installers are signed with SUNAA's own certificate; Windows may still show a SmartScreen warning — choose **More info → Run anyway** with files from the official release. Full setup, feature list and building instructions: [`docs/desktop.md`](docs/desktop.md). Offline downloads, YouTube Music, Android Auto, notifications and widgets stay Android-only.

**Updates and Obtainium**

For this fork, download updates from [our releases](https://github.com/null-yuvi/SUNAA/releases/latest) or check for updates directly inside Settings.

This fork publishes **ARM64 (`ARMv8`)**, **32-bit (`ARMv7`)**, **universal**, and **Android TV (`TV`)** APKs.

For Obtainium, open **Add app** and enter `https://github.com/null-yuvi/SUNAA`. Then pick `ARMv8` (64-bit) or `ARMv7` (32-bit).

</details>

<details>
<summary><b>Architecture, modules and building from source (expand)</b></summary>
<br>

The Android project is in `base/`. Its main modules include:

- **`:api`** is the contract the UI talks to: plain Kotlin models and interfaces (player, search, catalog, library, playlists, home, podcasts, users, lyrics, devices, Jam).
- **`:api-spotify`** implements it on Spotify's Web Player. Playback stays in the official player, in a hidden WebView (`:host-android`), driven by a small bridge script. Catalog, search and library calls go straight to Spotify's servers. When Spotify ships a new Web Player, the app reads its new operation list by itself.
- **`:api-web`** supplies the shared page bridge and playback state. **`:api-ytmusic`** implements YTM account reads, mutations, Home and recommendations, plus the bundled web-player bridge and document-start ad filter.
- **`:host-android`** hosts the account WebViews, plus the playback service (media session, notification, Android Auto browsing) and the app's Android-only pieces (logbook, covers).
- **`:host-cdp`** runs the same API on desktop Chrome, so the whole API is tested against the real Web Player without a phone.
- **`:engine`** and **`:engine-android`** are the native playback core (device registration, track resolution, license transport, playback state reports), shared by Android and the desktop app.
- **`:catalog`** holds the shared catalog models. **`:automix`** is the AutoMix song analysis and transition planning, plain Kotlin.
- **`:extensions`** is the sandbox third-party scripts run in (manifest, permissions, catalogue), plain JVM: an extension runs the same on a desktop. **`:extensions-cli`** is that desktop runner. **`:pass`** moves the app's setup from one device to another by QR code.
- **`:app`** is the Compose UI, in its Classic and Immersive looks, with the six ArchiveTune player styles. **`:wear`** is the Wear OS app.
- **`:desktop`** is the Windows desktop app (Compose Desktop), built from this same project with no copy: it reuses `:api`, `:api-spotify`, `:host-cdp` and `:engine`, launches Chrome itself and drives the Web Player. Build the signed installers with `./gradlew :desktop:packageDistributionForCurrentOS` from `base/`; see [`docs/desktop.md`](docs/desktop.md) for signing and setup.

More: [`base/api-spotify/README.md`](base/api-spotify/README.md) and [`docs/api`](docs/api).

Requirements: JDK 17+ and the Android SDK (compileSdk 37).

```bash
cd base
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

To collect the ARMv8, ARMv7, universal and TV debug APKs, run `./gradlew :app:collectDebugApks` without `-Pabis`. Outputs are in `base/app/build/debug-apks/`. The debug build reports version `3.0.0`; the APK file names from `collectDebugApks` add the Git commit (`3.0.0+<hash>`). `-PappVersionName` and `-PappVersionCode` override the base version and code. With the SUNAA key in `base/keystore/`, release builds sign directly with that key (no lineage rotation).

Live API tests (desktop Chrome with a signed-in Web Player):

```bash
google-chrome --user-data-dir="$HOME/.myspoti-chrome" --remote-debugging-port=9222
./gradlew :host-cdp:test -Pcdp=http://localhost:9222
```

Pushes to `master`/`main`, pull requests and `v*` tags build and test on GitHub Actions. A `vX.Y.Z` tag publishes four signed APKs (ARMv8, ARMv7, universal and TV) as a stable release; a `vX.Y.Z-beta.N` tag publishes the same APKs as a prerelease (`tools/check_tag.py` checks the number).

</details>

<h3 id="faq" align="center">FAQ</h3>

<details>
<summary><b>Frequently asked questions (expand)</b></summary>
<br>

**Is it safe for my account?** SUNAA uses the services' own sign-in pages and web players. Spotify Connect ad muting and a YTM player-response ad filter are included; the YTM filter's sources and licenses are listed in THIRD_PARTY_NOTICES.md. Ad filtering may conflict with service terms; see the disclaimer below.

**"Spotify refused to play this"?** Some new or free accounts get refused by Spotify. Settings → **Export a diagnostic report** and attach it to an [issue](https://github.com/null-yuvi/SUNAA/issues): it holds the app's recent log (what Spotify answered) and your phone's model, never your password or your login tokens.

**Do downloads count in my Wrapped?** They always count in SUNAA's own recap. A downloaded song plays only from the phone: it is not played on Spotify and nothing is reported. Streamed songs count as usual.

**What leaves my phone?** Account streams and account actions go to the selected service (Spotify or YouTube Music); matching a YTM download to Spotify may also query its catalogue. Lyrics are looked up on lyrics sites, song meanings on Genius, translations on Google Translate, and downloads on the hosts the built-in sources or your download-source extension use (an extension shows its hosts before you install it). Live Radio, once turned on, searches [Radio Browser](https://www.radio-browser.info) and loads each station's logo and stream from that station's own server. Nothing is sent to the developer.

</details>

## Not included

- No DRM circumvention, and no Spotify audio download: offline songs come from the built-in sources or the download-source extension you install, and a song no source has is marked unavailable.
- No ad is ever marked as heard.

## Disclaimer

Blocking ads goes against Spotify's Terms of Use, and Spotify may suspend accounts that do it. Use this app at your own risk. If you can, support artists with Premium or by buying their music.

Not affiliated with or endorsed by Spotify. Spotify is a trademark of Spotify AB.

<h3 id="support" align="center">Support</h3>

<div align="center">

<a href="https://discord.gg/BkXrRARCMf"><img src="https://img.shields.io/badge/Discord-Join%20the%20SUNAA%20Discord-5865F2?style=for-the-badge&logo=discord&logoColor=white" alt="Join the SUNAA Discord"></a>
<a href="https://github.com/null-yuvi/SUNAA/issues"><img src="https://img.shields.io/badge/GitHub-Bugs%20and%20requests-181717?style=for-the-badge&logo=github&logoColor=white" alt="SUNAA issues"></a>

</div>

## Credits

### Contributors

- **carunodev** ([@caruno-git](https://github.com/caruno-git))
- **Not-a-dude** ([@Not-a-dude](https://github.com/Not-a-dude))
- **DgM** ([@doggywatty](https://github.com/doggywatty))

### BitChord

Orpheon owes a lot to [BitChord](https://github.com/kushagrasinghx/BitChord) by kushagrasinghx and its contributors (GPL-3.0-or-later), in code:
- **The Immersive look** is ported from it: the player and its mesh backdrop, the swept word-by-word lyrics, the queue panel, the glass tab bar, the top bars, the sheets, the motion and the Home, Search, Library, artist, album, playlist, profile and podcast pages.
- **The equalizer** of the songs the app plays itself: its filters and the way a change glides.

Every file taken from BitChord keeps its GPL-3.0-or-later header and names the BitChord file it comes from; the full list is in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md#bitchord--gpl-30-or-later). Thank you, BitChord.

### Others

- [ArchiveTune](https://github.com/ArchiveTune) (GPL-3.0): the six player styles — Little (V5), Modern (V2), Expressive (V6), Material Extended (V9), Editorial (V10) and Kinetic (V11) — ported from commit `2973fbb`; see [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md#archivetune--gpl-30).
- [SpatialFlow](https://github.com/MythicalSHUB/SpatialFlow) (Apache-2.0): the Haptics page and haptics engine, and the spatial/8D audio processors and Effects layout; see [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md#spatialflow--apache-20).
- UI derived from [Spotui](https://github.com/Spotui/Spotui) / [Metrolist](https://github.com/MetrolistGroup/Metrolist) (GPL-3.0); Spotui also gave the DASH-to-FLAC remux.
- [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) (GPL-3.0): music videos.
- [Reorderable](https://github.com/Calvin-LL/Reorderable) (Apache-2.0): dragging the rows of the queue.
- Lyrics: [LRCLIB](https://lrclib.net), LyricsPlus, lrc.red, Kugou and NetEase; song meanings: [Genius](https://genius.com).
- [Material Icons](https://github.com/google/material-design-icons) (Apache 2.0) and the [Manrope](https://github.com/googlefonts/manrope) font (SIL OFL 1.1, see `base/licenses/`).

Full notices: [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).

## License

GPL-3.0. If you reuse this code, you must credit SUNAA, [Revera](https://github.com/caruno-git/Revera), [Myspoti](https://github.com/kota-zo/myspoti) and Orpheon, keep the license notices and publish your complete source under GPL-3.0. Closed-source or uncredited copies are violations and will be reported to the hosting platform (DMCA takedown). See also [`AGENTS.md`](AGENTS.md).

<sub>Search terms: SUNAA, Sunaa music, Spotify player, YouTube Music client, Android music player, Android TV music player, Wear OS music, Windows music player, offline music, word-by-word lyrics, Genius song meanings, BitChord Immersive, ArchiveTune player styles, GPL-3.0.</sub>
