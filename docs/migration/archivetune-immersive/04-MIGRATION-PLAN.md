# Phase 3 — Migration plan

## 1. Principles applied to every file

- Transplant the ArchiveTune file first, keep its structure and names, then
  change imports, data sources and navigation only.
- Keep the ArchiveTune GPL header **and** add an adaptation note:

  ```kotlin
  /*
   * ArchiveTune (2026)
   * © Rukamori — github.com/rukamori
   * GPL-3.0 License | Contributors: see git history
   * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
   *
   * Transplanted into SUNAA from commit 2973fbb, file <path>.
   * Adapted for SUNAA: <one line>.
   */
  ```

- Immersive-only integration package. Classic imports nothing from it.
- No new library backend. SUNAA's `LibraryViewModel`, `Api`, `LibraryOrder`,
  `OfflineStore` stay the only source of library data.
- Missing feature = implement it or leave the row out and record the omission.
  Never a disabled-looking control that changes nothing.

## 2. New package layout (destination)

```
base/app/src/main/java/com/music/spotui/ui/immersive/archivetune/
  Attribution.kt                 (licence + origin commit constants, docs pointer)
  theme/ArchiveTuneTheme.kt      (MaterialTheme wrapper over Immersive tokens)
  settings/
    SettingsHubScreen.kt         (<- settings/SettingsScreen.kt)
    SettingsModels.kt            (<- SettingsModels.kt)
    SettingsDataBuilders.kt      (<- SettingsDataBuilders.kt, mapped to SUNAA)
    SettingsComponents.kt        (<- SettingsComponents.kt)
    SettingsDimensions.kt        (<- SettingsDimensions.kt)
    SettingsReveal.kt            (<- reveal helpers from SettingsComponents)
    pages/…Screen.kt             (one per transplanted settings page)
    bridge/SUNAASettings.kt     (preference + navigation adapters)
  library/
    LibraryScreen.kt             (<- library/LibraryScreen.kt)
    LibraryExpressiveComponents.kt
    LibraryMediaListCard.kt
    LibraryEmptyState.kt
    LibraryRefreshFeedback.kt
    LibraryMixScreen.kt
    LibraryPlaylistsScreen.kt
    LibrarySpotifyPlaylistsScreen.kt
    LibraryPodcastsScreen.kt
    LibrarySongsScreen.kt
    LibraryArtistsScreen.kt
    LibraryAlbumsScreen.kt
    bridge/LibraryAdapter.kt     (LibraryEntry/ArtistsModel -> page models)
```

`ImmersiveSettingsScreen.kt` and `ImmersiveLibraryScreen.kt` become thin entry
points that call the transplanted screens, then lose their old bodies after the
dependency check.

Resources:

- Copy only the ArchiveTune vector drawables the screens reference
  (`account`, `stats`, `palette`, `music_note`, `extension`, `motion_photos_on`,
  `lyrics`, `language`, `notifications`, `swipe`, `auto_awesome`,
  `directions_car`, `ai`, `wifi_proxy`, `storage`, `backup`, `experiment`,
  `link`, `update`, `info`, `navigate_next`, `security`, `arrow_back`,
  `graphic_eq`, tab icons, and the icons used inside each page).
  Name them `at_<name>.xml` to avoid clashing with SUNAA drawables.
- Transplant only the `R.string` keys the screens use, into
  `res/values/strings_archivetune.xml`, with a comment naming the origin.
  Keep SUNAA translations out; untranslated keys fall back to English.

## 3. Dependency and API adaptations

| Need | Action |
|---|---|
| `SegmentedListItem`, `ListItemDefaults.segmentedShapes`, `ToggleButton`, `ButtonDefaults.shapes()`, `title/label*Emphasized` | Present in Material3 1.4+/1.5. Compile against SUNAA's pinned 1.5.0-beta02 first. Raise to 1.6.0-alpha01 only if a symbol is missing, and re-check Classic. |
| `androidx.graphics.shapes` (`MaterialShapes`, `RoundedPolygon`, `toShape`) | Add `androidx.graphics:graphics-shapes:1.1.0` to `:app`. |
| `MaterialTheme.motionScheme` | Present in M3 1.5. If not, replace with SUNAA's `ImmersiveMotion` timings through a small `rememberMotion()` helper, keeping the same durations/springs. |
| `LocalAnimationsDisabled` | Add a CompositionLocal in the wrapper, filled from SUNAA's reduce-motion setting (`rememberReduceMotion()`). |
| `LocalPlayerAwareWindowInsets` | Replace with SUNAA's Insets helpers (`Immersive.BottomChrome`, `immersiveTopContentPadding()`). |
| `rememberPreference` / DataStore | `bridge/SUNAASettings.kt`: typed helpers over SUNAA's pref objects for existing keys; for genuinely new keys, a `rememberArchiveTunePreference(key, default)` over `settings_prefs` with Compose state. Every existing setting must read/write its existing SUNAA key (no parallel copy). |
| `NavController.navigate("settings/…")` | `bridge/SUNAASettings.kt` route map: each ArchiveTune route → a SUNAA `Routes` target or an internal `SettingsPage`. New pages live inside the hub's own back stack. |
| `HomeViewModel.accountName/Image/Banner`, `hasYouTubeLoginCookie` | `bridge/SUNAASettings.kt` reads SUNAA's `ProfileCache` / account provider (`AccountProviderPref`, `Api`), with a loading state while unknown. |
| `Updater`, `BuildConfig.UPDATER_AVAILABLE`, `VERSION_NAME` | SUNAA's `UpdateChecker` / BuildConfig equivalent. |
| Coil `AsyncImage` | SUNAA already uses Coil; keep Coil with the same model URLs. |
| Haze blur | Use SUNAA's existing glass/haze helpers (`shell/ImmersiveHaze.kt`) behind the `disableBlur` preference. |
| Room models (`TagEntity`, `Playlist`, `Song`, `Album`, `Artist`) | `bridge/LibraryAdapter.kt` maps `LibraryEntry`, `ArtistsModel`, `AccountModel`, `Response` to the ArchiveTune screen models. No Room in SUNAA. |

## 4. Settings migration steps

1. Add dependency (graphics-shapes) and the theme wrapper. Compile.
2. Transplant `SettingsModels`, `SettingsDimensions`, `SettingsComponents`,
   reveal helpers; compile in isolation (unused).
3. Transplant the hub screen with `SettingsDataBuilders` mapped to SUNAA:
   - Highlights: Appearance → Display/Themes, Playback → Playback, Lyrics →
     Lyrics, Stats → SUNAA Recap.
   - Player & content: Canvas (new/omit), Content → Language/Data, Media
     notification (new), Behavior (new).
   - Integration: Android Auto (new), Integration (new), Modules → Extensions,
     AI (new/omit), Internet (new/omit).
   - Storage: Storage, Backup & restore (new/omit).
   - About: App/Diagnostics/Updates/About, Default links.
   - Profile card from the signed-in account.
4. Wire the hub root into `ImmersiveSettingsScreen`; keep every old page
   reachable. Search indexes the new hub.
5. Transplant pages in order A → B → C (see `02-SETTINGS-INVENTORY.md` §4).
6. For each C page: implement the feature against SUNAA first, then show the
   transplanted screen. If the feature cannot be implemented in this project
   (for example Last.fm/Discord OAuth), leave the row out and record it in the
   final audit. Do not ship a dead control.
7. Remove the old `SettingsRoot` composition. Keep `SettingsPage` values that
   are still used; delete the ones no longer reachable.

## 5. Library migration steps

1. Transplant `LibraryScreen.kt` shell (pager, pills, gradient, refresh) and
   `LibraryExpressiveComponents`, `LibraryEmptyState`,
   `LibraryRefreshFeedback`; compile unused.
2. Write `LibraryAdapter` over `LibraryViewModel`:
   - playlists and folders → playlist page cards (pinned first),
   - liked songs / local files / downloads → mix quick access,
   - followed artists → artist page,
   - albums from entries → album page,
   - followed shows → podcasts page,
   - stats (length, listened) computed from SUNAA's cached lists, or omitted
     where SUNAA has no count.
3. Keep SUNAA's sheets and actions (`LibraryItemSheet`,
   `LibraryCreateSheet`, account sheet, drag reorder, `LocalPlaylists`) by
   passing callbacks from the transplanted cards. Same data, new presentation.
4. Map filters: Library (Mix), Playlists, Podcasts, Songs, Artists, Albums.
   The Spotify tab is folded into Playlists unless it shows something extra.
5. Tags (`PlaylistTagFilterState`) need a tag store in SUNAA. If added, it is
   a new Immersive-only store over local playlists and account playlists.
   Otherwise do not render the tag row.
6. Replace the body of `ImmersiveLibraryScreen` with the transplanted screen;
   delete the old header/row/grid code only after every path (album, artist,
   playlist, folder, show, local playlist, downloads, local files, radio,
   liked, episodes) is opened by the new cards.
7. Verify Classic library is untouched: it imports none of the new package and
   shares only unchanged repositories.

## 6. Classic protection

- New code in `ui/immersive/archivetune/**` only. No edits under
  `ui/screens/SettingsScreen.kt` or `ui/screens/LibraryScreeen.kt`.
- Shared preferences: add new pref objects, never change the meaning or default
  of an existing key used by Classic.
- Shared `LibraryViewModel`, `Api`, `LibraryOrder`: read-only use. Changes need
  a Classic regression check.
- Shared sheets: reuse as-is; if a visual change is needed, add an Immersive
  parameter with the current value as the default.

## 7. Risks

1. **No build toolchain on this machine** (no JDK, no Android SDK). Every step
   must be compiled after JDK 17 + SDK 37 are installed. Blind transplantation
   of ~48k lines is not acceptable.
2. **Material3 API drift** (ArchiveTune 1.6.0-alpha01 vs SUNAA
   1.5.0-beta02). Fix per symbol, not by raising the version blindly (Classic
   uses the same theme).
3. **Theme mismatch**: ArchiveTune reads `MaterialTheme`; SUNAA uses
   `Immersive` tokens. The wrapper must give ArchiveTune a faithful scheme,
   otherwise the transplanted visuals will not match.
4. **Preferences**: a parallel preference key would make a screen look right
   and do nothing. Every row needs a key trace to SUNAA's real store.
5. **Data duplication**: no Room, no second library, no copied playlists.
6. **Scope creep**: ArchiveTune Settings includes features SUNAA does not have
   (AOD, AI, Discord, Last.fm, proxy). They are large projects of their own.
   The audit must list which of them are implemented and which are omitted.

## 8. Verification plan (Phase 5)

1. `cd base && ./gradlew :app:assembleDebug` after each group of files.
2. `./gradlew :app:testDebugUnitTest` for preference adapters and library
   mapping (pure Kotlin).
3. Roborazzi screenshots of Immersive Settings root and each page, Immersive
   Library tabs: record and compare. The project already records Roborazzi
   images in unit tests.
4. Manual on-device: from a clean install, change every setting, kill the app,
   reopen, confirm the value and the effect. Open every Library entry and
   action, confirm it hits SUNAA data.
5. Classic smoke test: open Classic Settings, Classic Library, play a song,
   queue, equalizer; compare with the pre-migration build.
6. `git diff --stat` review: no file outside the plan changed.

## 9. Final audit template (Phase 6)

- Settings screens migrated: (list)
- Settings controls migrated: (count per screen, with key)
- Library tabs/features migrated: (list)
- Newly recreated features: (list)
- SUNAA integration changes: (files)
- Added / modified / removed files
- Build, test, screenshot results
- Classic verification result
- Known limitations (must include every omitted C item)
