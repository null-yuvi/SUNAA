# Phase 1 — Repository reconnaissance

Date: 2026-12-13
Target: SUNAA Immersive UI (Settings and Library)
Source: ArchiveTune

## 1. Sources

### ArchiveTune (source of truth)

- Repository: https://github.com/rukamori/ArchiveTune
- Branch: `main`, commit `2973fbb` ("Fix/issue 1505 quick picks refresh reset (#1555)").
- License: GPL-3.0. Every file starts with this notice:

  ```
  /*
   * ArchiveTune (2026)
   * © Rukamori — github.com/rukamori
   * GPL-3.0 License | Contributors: see git history
   * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
   */
  ```

  The notice must stay in every transplanted file.
- The clone is **not** in the SUNAA tree. It is at `/tmp/archivetune`
  (Windows: `C:\Users\<user>\AppData\Local\Temp\archivetune`).
  Phase 4 needs a durable copy (see the plan: `third_party/archivetune-source`
  or a pinned submodule), because the licence requires the source of the
  derivative work to be available.

### SUNAA (target)

- Fork of Myspoti / Orpheon, GPL-3.0.
- Android project root: `base/`.
- Account and UI modules: `:app`, `:api`, `:api-spotify`, `:api-ytmusic`,
  `:api-web`, `:host-android`, `:host-cdp`, `:extensions`, `:extensions-cli`,
  `:engine`, `:engine-android`, `:automix`, `:catalog`, `:wear`, `:pass`.
- Build: AGP 9.4.1, Kotlin 2.4.21, JDK 17 toolchain, compileSdk 37, minSdk 29,
  targetSdk 36, applicationId `app.sunaa.dev`.

## 2. SUNAA architecture (relevant parts)

### UI

- Jetpack Compose, one activity.
- Two looks, one data layer:
  - Classic: `base/app/src/main/java/com/music/spotui/ui/screens/*`
    (`SettingsScreen.kt` 1406 lines, `LibraryScreeen.kt` 1003 lines).
  - Immersive: `base/app/src/main/java/com/music/spotui/ui/immersive/*`
    (`pages/ImmersiveSettingsScreen.kt` 1501 lines,
    `screens/ImmersiveLibraryScreen.kt` 911 lines).
- The look is chosen by `LookPref.look` (`Look.CLASSIC` / `Look.IMMERSIVE`).
  Both looks are reached from the same `NavHost` (`ui/navigation/`).
- Immersive design tokens: `ui/immersive/ImmersiveTheme.kt` (`Immersive`
  object: colours, type, shapes, gutters).
- Immersive chrome: `ui/immersive/shell/` (`ImmersiveTopBar`,
  `ImmersiveLargeTitle`, `FloatingTabBar`, glass and haze helpers).

### Navigation

- `ui/navigation/Routes.kt`: sealed class of routes (Home, Search, Library,
  Settings, Equalizer, Downloads, ...) plus route builders.
- Settings is one route (`settings`); the Immersive Settings screen keeps its
  own back stack in Compose state (`SettingsPage` enum), saved with
  `rememberSaveable`. Pushed pages animate in place.
- Library is one route (`library`); rows open album, artist, playlist, folder,
  show, local playlist, downloads, local files, Live Radio, Liked, episodes.

### Preferences and state

- No DataStore, no Room, no Hilt.
- Persistence is Android `SharedPreferences` (`settings_prefs`) behind small
  singleton objects and top-level functions in
  `base/app/src/main/java/com/music/spotui/data/preferences/`:
  `AppearancePref.kt`, `SettingsPref.kt`, `LookPref.kt`, `ThemePref.kt`,
  `WallpaperPref.kt`, `DownloadPref.kt`, `QualityPref.kt`, ... .
- Many preferences are Compose state (`mutableStateOf`), so screens redraw on
  change. Others are plain getters.
- Manual construction through `com.music.spotui.di.Graph`, `di.*`
  singletons (SongPlayer, LocalPlayer, NativeAudio, VolumePlayback,
  YtmRuntime, AccountSync, ...).
- Account: `:api-spotify` (Web Player bridge) or `:api-ytmusic` (Android
  web app). Library data: `data/api/Api`, `ui/repository/LibraryRepository`,
  `ui/viewmodel/LibraryViewModel`, `data/local/LibraryOrder`,
  `data/local/LibraryChips`, `data/local/LocalPlaylists`.

### Toolchain limit found

This machine has **no JDK and no Android SDK**:

```
$ echo "$ANDROID_HOME"   -> (empty)
$ java -version          -> java: command not found
```

So no Gradle build, test, lint or APK is possible here until a JDK 17+ and
the Android SDK (platform 37, build-tools 37.0.0) are installed. Every change
from Phase 4 must be compiled before it is trusted. This does not change the
migration design, but it blocks Phase 5 verification on this machine.

## 3. ArchiveTune architecture (relevant parts)

- Language and UI: Kotlin, Jetpack Compose.
- Versions: AGP 9.5.2, Kotlin 2.4.21, Compose 1.14.0-alpha01,
  Material3 1.6.0-alpha01 (Material 3 **Expressive**), graphics-shapes 1.1.0,
  Haze 2.1.0, Coil 3, Room 2.8.5, Hilt 2.60.1, DataStore 1.3.0,
  navigation-compose 2.10.2.
- Account: InnerTube / YouTube Music (own `innertube` layer).
- Library: Room database (`LocalDatabase`, `TagEntity`, playlists, songs,
  albums, artists) plus YT Music library sync.
- Preferences: AndroidX DataStore through `rememberPreference(key)`,
  `rememberEnumPreference(key)`, with keys in `constants/PreferenceKeys.kt`.
- Settings hub: `ui/screens/settings/SettingsScreen.kt` (408 lines) builds a
  `SettingsContent` model (`SettingsModels.kt`): a profile slot, an update
  banner, a permission banner, a "highlights" grid of four tiles, and grouped
  `SegmentedListItem` rows. Groups and routes come from
  `SettingsDataBuilders.kt` (326 lines). Rows, cards, glyphs, reveal motion
  and dimensions live in `SettingsComponents.kt` (913 lines) and
  `SettingsDimensions.kt` (48 lines).
- Settings screens: 39 Kotlin files, about 40k lines, routes registered in
  `ui/screens/NavigationBuilder.kt` (`settings/*`).
- Library: `ui/screens/library/`, 14 files, about 7.9k lines. The hub is
  `LibraryScreen.kt` (509 lines): a `HorizontalPager` over seven filters, a
  `ToggleButton` tab row, an optional playlist-tag filter row, and the
  screens `LibraryMixScreen`, `LibraryPlaylistsScreen`,
  `LibrarySpotifyPlaylistsScreen`, `LibraryPodcastsScreen`,
  `LibrarySongsScreen`, `LibraryArtistsScreen`, `LibraryAlbumsScreen`.
- Shared library components: `LibraryExpressiveComponents.kt` (752 lines:
  hero artwork, mosaic, stat rows, sort menu, view-mode toggle),
  `LibraryMediaListCard.kt`, `LibraryEmptyState.kt`,
  `LibraryRefreshFeedback.kt`, `PlaylistTagFilterState.kt`.

## 4. Gap summary that drives the whole migration

| Area | ArchiveTune | SUNAA | Consequence |
|---|---|---|---|
| Compose Material3 | 1.6.0-alpha01 Expressive | 1.5.0-beta02 | Expressive APIs (`SegmentedListItem`, `ListItemDefaults.segmentedShapes`, `ToggleButton`, `shapes()` buttons, `titleSmallEmphasized`) must be checked per API on 1.5.0-beta02, or the pinned version must be raised. |
| Shape library | `androidx.graphics:graphics-shapes` 1.1.0 | not a dependency | `RoundedPolygon`, `MaterialShapes`, `toShape()` need the dependency or a local replacement. |
| Preferences | DataStore + `rememberPreference` | SharedPreferences + pref objects | Port needs a `rememberPreference`-compatible bridge over SUNAA prefs, or the screens must read/write the SUNAA pref objects. Read/write every control against the real SUNAA key. |
| Account model | InnerTube / YTM | Spotify Web Player + YTM | Profile card and account screens map to SUNAA's `ProfileCache` / `AccountModel` / `YtmRuntime`. |
| Library store | Room + YTM sync | Spotify/YTM API + local order/chips | Library screens must read SUNAA's `LibraryViewModel` / `Api` models through adapters. No second library. |
| Settings routes | `settings/*` string routes | one `settings` route + internal pages, plus SUNAA routes | The transplanted hub can keep its own internal stack; sub-screens that SUNAA lacks need new pages inside Immersive Settings or new routes. |
| Icons/strings | `R.drawable.*` vector set, large string set | Material icons + SUNAA strings | Transplant drawables or map to `Icons.Rounded.*`; transplant only the strings the screens use, with the GPL notice kept. |
| Theme | ArchiveTune `MaterialTheme` + motion scheme | `Immersive` tokens | ArchiveTune code reads `MaterialTheme.colorScheme` and `motionScheme`. Immersive Settings/Library must be wrapped in a MaterialTheme that matches Revra's Immersive tokens, or the reads must be redirected. |

## 5. Scope boundary

- In scope: Immersive Settings and Immersive Library only.
- Out of scope and untouchable: every Classic screen, Classic navigation,
  Classic settings and Classic library. Shared code (preferences, repositories,
  models) may be used, but its Classic behaviour must stay the same. New
  integration code must be Immersive-only (new package
  `ui/immersive/archivetune/` or similar).
