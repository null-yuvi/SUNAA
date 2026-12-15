# SUNAA for Windows

SUNAA has a Windows desktop app, built from the same repository as the Android
app. There is no copied project: the `:desktop` module lives next to `:app` in
`base/`, reuses the shared playback and catalogue code (`:api`, `:api-spotify`,
`:host-cdp`, `:engine`), and does not change any Android file. Android builds
are unaffected.

Release files are on [GitHub Releases](https://github.com/null-yuvi/SUNAA/releases/latest):

- `SUNAA-3.0.0.msi` — the normal installer (recommended)
- `SUNAA-3.0.0.exe` — the same app as a portable exe, no install

## Requirements

- Windows 10 or 11, 64-bit.
- Google Chrome or Microsoft Edge installed. SUNAA opens its own Chrome/Edge
  window with its own profile; playback runs in the Spotify Web Player inside
  that window, exactly as in a browser.
- A Spotify account. Sign in **once** in the Chrome window SUNAA opens. The
  session is kept in SUNAA's profile folder
  (`%LOCALAPPDATA%\SUNAA\chrome-profile`), next to `%LOCALAPPDATA%\SUNAA\desktop.log`
  (diagnostics) and `device-id.txt`.

## Setup steps (what a user does)

1. Download `SUNAA-3.0.0.msi` (or the `.exe`) from the release page. The direct
   links start the download at once:
   `https://github.com/null-yuvi/SUNAA/releases/latest/download/SUNAA-3.0.0.msi`
   and `.../SUNAA-3.0.0.exe`.
2. Open the file. The installers are signed with SUNAA's own self-signed
   certificate (`CN=SUNAA`, SHA-256, timestamped), so the file is provably
   unchanged since signing — but Windows may still show an unknown-publisher /
   SmartScreen warning, because a self-signed certificate is not chained to a
   public CA. Choose **More info → Run anyway**. Only do this with files from
   the official GitHub release. Removing the warning for everyone needs a paid
   OV/EV code-signing certificate; the signature alone does not remove it.
3. Finish the install and start **SUNAA**. A Chrome/Edge window opens on the
   Spotify Web Player.
4. Sign in to Spotify in that window, once. SUNAA detects the signed-in session
   and opens its main screen. Later starts reuse the saved session.
5. Use it like the Android app: Home, Search, Your Library, Liked Songs,
   Recently played, My profile, album / playlist / artist / show / audiobook
   pages, synced lyrics with click-to-seek, and the player bar (play/pause,
   next/previous, seek, shuffle, repeat, like, queue, devices, volume).

## What is in the Windows app

- Home shelves, search (songs, albums, artists, playlists, shows), Your
  Library with create/rename playlist, add/remove tracks, follow/unfollow,
  Liked Songs (paged), Recently played, and My profile (top tracks/artists for
  4 weeks / 6 months / all time).
- Album, playlist, artist (top tracks, releases, related artists),
  show/episode and audiobook pages; other users' profiles.
- Synced lyrics page: the active line follows playback, click a line to seek,
  credits toggle.
- Player bar: shuffle toggle, repeat cycle, like/unlike the current track,
  queue panel (jump to a queued track), devices panel (transfer playback,
  pull playback to this machine, volume), progress and volume sliders.
- Playback is the Spotify Web Player in the Chrome window SUNAA owns, driven
  through `:host-cdp` — the same mechanism the Android app uses internally.
  Your plays count for artists, history and Wrapped exactly as in a browser.
  A free account works; on-demand playback in the Web Player is a Premium
  feature of Spotify itself.

## What is not in the Windows app

Things that only exist on Android stay Android-only — there is no Windows
equivalent, and the app does not pretend otherwise:

- Offline downloads and download-source extensions (audio files on the phone).
- YouTube Music account, Android Auto, notifications/widgets, local-file Cast.
- Canvas video playback (no video player dependency on desktop; the Android
  app has the Canvas providers below).

## Signing (maintainer notes)

Windows installers are signed locally with `osslsigncode` and a self-signed
`CN=SUNAA` code-signing certificate:

- Tool: `build_tools/osslsigncode.exe` (osslsigncode 2.16, from
  <https://github.com/mtrojnar/osslsigncode/releases>), gitignored.
- Certificate: `build_tools/sunaa-signing.pfx` (password in the
  `SUNAA_SIGNING_PFX_PASSWORD` environment variable) and the public
  `build_tools/sunaa-signing.cer`, both gitignored. If you fork this, make your
  own certificate the same way
  (`New-SelfSignedCertificate -Type CodeSigningCert -Subject "CN=SUNAA" ...`,
  then `Export-PfxCertificate`) and never commit the `.pfx`.
- Sign after packaging, timestamps included:

  ```sh
  build_tools/osslsigncode.exe sign -pkcs12 build_tools/sunaa-signing.pfx \
    -pass "$SUNAA_SIGNING_PFX_PASSWORD" -n "SUNAA" \
    -i "https://github.com/null-yuvi/SUNAA" -h sha256 \
    -ts "http://timestamp.digicert.com" \
    -in base/desktop/build/compose/binaries/main/msi/SUNAA-3.0.0.msi \
    -out SUNAA-3.0.0.msi
  ```

  Verify with `Get-AuthenticodeSignature SUNAA-3.0.0.msi` — a self-signed
  signer reports `UnknownError` ("terminated in a root certificate which is not
  trusted") on machines that do not trust the certificate, which is expected;
  the signer subject must read `CN=SUNAA`. Install the `.cer` into Trusted
  People / Trusted Root on your own machine to silence it locally.

## Building the desktop app

From `base/`:

```sh
./gradlew :desktop:packageDistributionForCurrentOS
```

This produces `SUNAA-3.0.0.msi` and `SUNAA-3.0.0.exe` under
`desktop/build/compose/binaries/main/`. The deb/dmg targets are skipped on
Windows. Run without packaging with `./gradlew :desktop:run`.

## Canvas providers (Android)

Canvas (the looping song video) is Android-only today. Settings → Canvas has a
provider choice, implemented in `:api-spotify` (`SpotifyCanvas.kt`) and shared
code paths:

- **Spotify** — the Pathfinder GraphQL `canvas` operation (same catalogue the
  player streams).
- **Canvaz** — `spclient.wg.spotify.com/canvaz-cache/v0/canvases` (protobuf),
  accepting only `https://canvaz.scdn.co/*.mp4`.
- **BetterLyrics** — `https://artwork.boidu.dev/?s=<song>&a=<artist>&storefront=us`.
- **All** — tries Spotify, then Canvaz, then BetterLyrics.

A missed lookup is trusted for 60 seconds only, not forever, and changing the
provider clears cached misses. Apple Music / TIDAL / extension-module canvas
providers are not implemented (no reliable public endpoint was verified for
them here); the extension `extras.canvas` typed method already exists for
modules that want to provide one.
