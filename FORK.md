# Fork notes

**SUNAA 3.0.0** (`null-yuvi/SUNAA`) is a modified GPL-3.0 rebrand of [SUNAA](https://github.com/caruno-git/SUNAA) (`caruno-git/SUNAA`), itself a modified GPL-3.0 fork of [Myspoti](https://github.com/kota-zo/myspoti) / [kota-zo/Orpheon](https://github.com/kota-zo/Orpheon), named as the origin per the project's GPL-3.0 notice (`LICENSE`, `AGENTS.md`). SUNAA 2.x branding and docs informed this rebrand; the code base here is SUNAA's.

Modifications in this fork:

- Rebranded to **SUNAA 3.0.0**: package `com.iamyuvraj0.vela` across all debug and release builds, labels `SUNAA` / `SUNAA dev` / `SUNAA Mix Lab`, updates via [null-yuvi/SUNAA](https://github.com/null-yuvi/SUNAA) on GitHub. Signed with the SUNAA release key (alias `vela`, `SHA-256: 89:44:4D:67:12:BE:33:6B:16:73:57:31:45:79:F3:0A:31:B5:15:3F:B9:DD:6F:1E:14:0B:14:C2:F2:BA:85:98`) directly — no debug-to-release lineage rotation. The previous SUNAA package (`app.sunaa.dev`, Caruno key, `SHA-256: 1dfadc06...` via lineage) is a different app and is not overwritten.
- SUNAA launcher icon (adaptive + mipmap PNGs) and wordmark in About and the share card; the accent launcher icon variants keep their tinted foregrounds.
- Visible downloads saved in `Download/SUNAA` (with backwards-compatible reading of `Download/SUNAA`, `Download/Orpheon` and `Music/Orpheon`).
- Lyrics and cover embedded in the downloaded file (USLT+SYLT / APIC for MP3, ©lyr / covr for M4A, Vorbis LYRICS + PICTURE + `.lrc` sidecar for FLAC), before the public scan or the private encryption.
- A lyrics badge in the track rows (checked over Wi-Fi only, cached).
- Server-verified profile badges and launcher icons (`ECDSA P-256`).
- Rust ARM64 CDN audio transport (`orpheon-audio-transport`) and Compose backdrop rendering optimizations.
- Login flow and diagnostic log improvements.
- YouTube Music as an Android music account: Home, library, account mutations, web playback, native queue, background playback, lyrics position, downloads through extensions and online radio after downloaded songs. Radio after a playlist is a separate opt-in; recommendation shelves are excluded from the playlist itself.
- YTM document-start ad filtering adapted from uBlock Origin/uAssets, with source revisions and license notices in THIRD_PARTY_NOTICES.md.
- Immersive regular cover sizing (maximum 45% of the former expansion range) with a separate full-screen switch, and Russian display/thermal-setting translations.
- **Windows desktop app** as a new `:desktop` module in this same repo (no copied project): Compose Desktop UI reusing `:api`, `:api-spotify`, `:host-cdp` and `:engine`; it launches Chrome itself with a SUNAA-owned profile and drives the Spotify Web Player through CDP. No Android file changed for desktop v1, so Android is unaffected. Features: Home, Search, Your Library, Liked Songs, Recently played, My profile, album/playlist/artist/show/audiobook/user pages, synced lyrics (click-to-seek), player bar with queue, devices and volume. Release installers are signed with a self-signed `CN=SUNAA` certificate via `osslsigncode` (tool and `.pfx` live in gitignored `build_tools/`; see `docs/desktop.md`). Android-only features stay out: offline downloads/extensions audio, YouTube Music account, Android Auto, notifications/widgets, local-file Cast, Canvas video.
- **About → “SUNAA for Windows”**: new chip/tile on the Android About page (`sunaa://windows`) opens a page with the Windows setup steps and direct `releases/latest/download/SUNAA-3.0.0.msi/.exe` links.
- **Canvas providers** (Android): `CanvasSource` in `:api-spotify` — Spotify Pathfinder GraphQL, Canvaz (`canvaz-cache` protobuf, `canvaz.scdn.co` only), BetterLyrics (`artwork.boidu.dev`), or All; Settings picker in Classic and Immersive; a miss is trusted 60 s instead of forever, provider change clears misses. Apple Music/TIDAL/module providers not implemented (no verified endpoint).

Upstream license (GPL-3.0) and credits are kept unchanged.
