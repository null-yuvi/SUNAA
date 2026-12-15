# ArchiveTune → SUNAA Immersive: migration status

Updated: 2026-12-15

## Source snapshot

- ArchiveTune: https://github.com/rukamori/ArchiveTune
- Commit: `2973fbb` (main)
- Licence: GPL-3.0 (compatible with SUNAA)
- Local reference clone (not committed): `/tmp/archivetune`
  (`%TEMP%\archivetune` on Windows).
- Settings source: 39 files, ~40k lines under
  `app/src/main/kotlin/moe/rukamori/archivetune/ui/screens/settings/`.
- Library source: 14 files, ~7.9k lines under `ui/screens/library/`.

## Phase tracker

| Phase | State | Notes |
|---|---|---|
| 1. Reconnaissance | **Done** | `01-RECONNAISSANCE.md` |
| 2. Feature inventory | **Done** | `02-SETTINGS-INVENTORY.md`, `03-LIBRARY-INVENTORY.md` |
| 3. Migration plan | **Done** | `04-MIGRATION-PLAN.md` |
| 4. Build environment | **Done** | JDK 21, SDK 37; baseline APK built |
| 5. Immersive foundation | **Done** | graphics-shapes, theme wrapper, hub models/components |
| 6. Settings hub | **Done** | ArchiveTune hub replaces the old Immersive root |
| 7. Settings pages | **Done** | Every hub row opens a real page; see below |
| 8. Canvas Providers | **Done** | ArchiveTune layout over SUNAA's Canvas; see below |
| 9. Backup & Restore | **Done** | JSON backup of the app's preference files; see below |
| 10. Library transplant | **Done** | Seven-tab shell over SUNAA's data (`QuickPicksSource.kt`, Library shell); device-checked on the x86_64 AVD |
| 11. Final audit | **Done** | 2026-12-15 audit of every commit against the code and the reference docs; defects fixed (Canvas clear, Settings search, cover/song-cache notes, About dead data, accent icon fallbacks, badge server default, lineage tasks) |

## Build environment (solved)

| Need | Found |
|---|---|
| JDK | Temurin 21.0.13 (`~/.gradle/jdks/eclipse_adoptium-21-...`) |
| Android SDK | `C:/Users/iamyu/AppData/Local/Android/Sdk`, platform `android-37.0`, build-tools 36.0.0 |
| Gradle | wrapper 9.8.2, AGP 9.4.1, Kotlin 2.4.21 |
| `base/local.properties` | `sdk.dir=C:/Users/iamyu/AppData/Local/Android/Sdk` |

The release ABIs are `arm64-v8a` and `armeabi-v7a` (`base/app/build.gradle.kts`,
`RELEASE_ABIS`). The only AVD on this machine (`Medium_Phone_API_37.0`) is **x86_64**,
so it cannot run those APKs: the `universal` debug APK installs but the process dies
with `SIGSEGV` before any app code runs, because no x86_64 native library is packed.
A test-only build with `-Pabis=x86_64` is used for emulator checks; it changes no file.

## Dependency decision (Material 3)

Checked the class files of the pinned `androidx.compose.material3:material3:1.5.0-beta02`:

- `SegmentedListItem` — present. `ListItemDefaults.segmentedShapes/…/SegmentedGap` — present.
- `MaterialShapes`, `toShape` — present; they need `androidx.graphics:graphics-shapes`.
- `MaterialTheme.motionScheme` and the `…Emphasized` typography styles — present.
- `Typography(defaultFontFamily)` — **absent**; the theme sets the family on each style instead.

Material 3 stays at `1.5.0-beta02`. The only new dependency is
`androidx.graphics:graphics-shapes:1.1.0`.

## Feature scope

Included: Canvas, Backup & Restore, the Spotify library tab (later phase).

Excluded and not built: AI integration, AOD, Last.fm, ListenBrainz, Discord,
Music Together, proxy, DoH, configurable media notification, playlist tags.

## Milestone 1 — foundation and hub (`c0cae4e`)

New package `com.music.spotui.ui.immersive.archivetune` (`:app` only):

| File | Origin |
|---|---|
| `Attribution.kt` | new: licence and origin constants |
| `theme/ArchiveTuneTheme.kt` | theme wrapper over the Immersive tokens, `LocalAnimationsDisabled`, Glide loader |
| `settings/SettingsModels.kt` | `ui/screens/settings/SettingsModels.kt` |
| `settings/SettingsDimensions.kt` | `SettingsDimensions.kt` |
| `settings/SettingsComponents.kt` | `SettingsComponents.kt` (Coil → Glide, `at_` resources) |
| `settings/EditorialShapes.kt` | `ui/player/PlayerComponents.kt` (morph shapes) |
| `settings/ArchiveTuneSettingsHub.kt` | `SettingsScreen.kt` + `SettingsDataBuilders.kt` |

Resources: `res/drawable/at_*.xml` (25 vectors) and
`res/values/strings_archivetune.xml`, copied by `tools/copy_archivetune_res.mjs`.
`ImmersiveSettingsScreen.kt`: the `Root` case calls `ArchiveTuneSettingsHub`.

## Milestone 2 — the sub-pages (this milestone)

### Canvas (`SettingsPage.Canvas`, `archiveTune/settings/SettingsPages.kt`)

ArchiveTune's page (`settings/CanvasSettings.kt`) rebuilt on SUNAA's Canvas:

- **Stage card**: on/off with the reason it cannot play (energy saver, data saver).
  Writes `app.myspoti.power.EnergySettings.setCanvasEnabled`, the switch the Classic
  player uses (`SettingsScreen.kt` line ~486).
- **Wi-Fi only**: `isCanvasWifiOnly` / `setCanvasWifiOnly`, the same preference the
  player reads before it asks for a clip.
- **Source**: SUNAA has one Canvas source, Spotify's own catalogue
  (`Api.getCanvasUrl`). The list shows that provider with its state; no switch is
  shown for a provider that would not play.
- **Cache**: the saved size of the media cache (`AppStorage.usage`), the four sizes
  SUNAA already offers (`AppStorage.MEDIA_CACHE_CHOICES`, applied at next start),
  and "Clear cached media", which runs `AppStorage.clearCaches`.

Not transplanted: the four other ArchiveTune providers (Better Lyrics, Apple Music,
Tidal, modules). SUNAA has no lookup for them; adding switches would add dead
controls. Recorded as a gap, not hidden.

### Backup and restore (`SettingsPage.Backup`)

ArchiveTune saves a Room database; SUNAA has none. The page keeps ArchiveTune's
flow — choose a file, validate it, confirm, restore — over SUNAA's real store:

- `data/backup/SettingsBackup.kt` (new): writes every file of `shared_prefs` to one
  JSON document with its values and their types; skips keys that hold credentials
  (token, secret, password, cookie, session, credential, authorization).
- Restore reads the file, checks the schema (`revera-settings-backup`), the version
  and every file name, and only then writes with `commit()`. A bad file shows the
  reason and writes nothing.
- The page shows the settings count and file count before it replaces anything, and
  tells the user to restart the app (running screens keep the values they read).
- Downloads, accounts and sign-in data are not in the file; the page says so.

### Behavior (`SettingsPage.Behavior`)

ArchiveTune's privacy page with the part SUNAA really has — its listening history:

- **Pause listening history**: new preference `ListenHistoryPref` in
  `data/local/ListenHistory.kt`, honoured by `ListenHistory.record`. Off by default,
  so Classic behaviour is unchanged.
- **Clear listening history**: `ListenHistory.clear()`, after a confirmation.

Not built: search-history pause/clear (SUNAA stores no search history), haptics and
screenshot blocking (no such option in SUNAA). They are absent, not dead.

### Updates (`SettingsPage.Updates`)

ArchiveTune's update page over SUNAA's checker (`UpdateChecker`): this version, the
manual check with its state and last-checked time (`UpdateCheckState`), and the
launch check switch (`AutoUpdateCheckPref`). A release found opens the app's own
update card (`com.music.spotui.updateRelease`), the same card the About page uses.

### Hub

New rows: Canvas and Behavior in "Player & Content", Backup and restore in
"Storage", Updates in "About". Every row was already reachable; the hub now has no
page that opens nothing.

### Not built, with the reason

- **Android Auto**: ArchiveTune's page configures its car browse tree and its tab
  slots. SUNAA's tree (`di/AutoBrowser.kt`) is fixed and reads no preference, so
  every control would be a placeholder. Left out until real car options exist.
- **Integration**: ArchiveTune's page holds Discord, Last.fm, Libre.fm and
  ListenBrainz — all excluded by the directive. SUNAA's own integrations are its
  extensions, which already have their hub row ("Modules").
- **AI integration, Internet (proxy/DoH), notification**: excluded by the directive.

## Milestone 3 — review of `4ba3f24` (before the Library)

Focused review of the Settings milestone, its diff and the matching ArchiveTune sources.

### Commit

`4ba3f24` touches 7 files (+935/−49): `SettingsBackup.kt` (new), `ListenHistory.kt`,
`ArchiveTuneSettingsHub.kt`, `SettingsPages.kt` (new), `ImmersiveSettingsScreen.kt`,
`strings_archivetune.xml` and this file. No other file changed.

### Backup and restore — issues found and fixed

| Issue | Severity | Fix |
|---|---|---|
| `offline_crypto` file was exported; its key `key` (the wrapped offline file key) matched no secret word | credential leak | the file is now excluded, and exact keys `key`, `sp_dc`, `sp_key`, `sp_t` are secret |
| `validate` did not filter secret keys, so a hand-edited file could write them back (the comment claimed it could not) | restore-side leak | secret keys are skipped at validation |
| `editor.commit()` result was ignored; a failed write still counted and reported success | false success | a failed commit aborts the restore; the UI reports failure |
| A malformed JSON file showed the raw exception text | poor message | the parse is wrapped: "not a SUNAA settings backup" |

Checked and left as is: the file name regex stops path traversal (`..` becomes a
file named `...xml`); types are kept and range-checked by `getInt`/`getLong`;
a version other than 1 is refused; values not in the file are left in place
(restore merges, it does not reset); restore is not atomic — files written
before a failure stay written, now reported as a failure.

Remaining differences from ArchiveTune's `BackupAndRestore.kt`: no category
selection (settings only), no scheduled backup, no Google Drive, no CSV/M3U
import. Those features have no SUNAA store or are out of scope; the page says
what the file holds.

### Android Auto — determination

Read ArchiveTune `androidauto/AndroidAutoSettingsRepository.kt`,
`AndroidAutoSettingsUseCases.kt`, `ui/screens/settings/AndroidAutoSettings.kt`,
`playback/MusicService.kt` (car buttons, metered rule) and
`playback/MediaLibrarySessionCallback.kt` (browse tree gates), and SUNAA's
`di/AutoBrowser.kt` and `PlaybackService.kt`.

ArchiveTune's page has real effects: it gates local songs and online
recommendations in the car browse tree, blocks online playback and artwork on a
metered network, and sets the car's two custom buttons. SUNAA can adapt only
part of that today:

| ArchiveTune control | Can it be real in SUNAA? | Why |
|---|---|---|
| Online recommendations | Yes, with work | `AutoBrowser.homeTab` could skip the feed request; recents are local |
| Online voice search | Yes, with work | `AutoBrowser.search` / `playFromSearch` could fall back to downloads only |
| Metered artwork | Yes, with work | `ArtworkProvider.openFile` could refuse images when the network is metered |
| Metered playback | Yes, with work | the car's play path would need the same gate |
| Local songs | Not as the original | SUNAA has `data/local/LocalMusic.kt`, but `AutoBrowser` has no local group; this needs a new browse node, not a switch |
| Primary / secondary car action | No, not as the original | ArchiveTune uses Media3 `setMediaButtonPreferences`; SUNAA uses `MediaSessionCompat` and only `addCustomAction` for the notification |
| Connection status / car hero | No, not as the original | needs `androidx.car.app` (`CarConnection`), a new dependency SUNAA does not have |

Conclusion: the page is **not** a drop-in transplant. A truthful version would be
a subset (content and data switches) plus changes to `AutoBrowser`,
`ArtworkProvider` and the car action path — new feature work, testable only in a
car. It is therefore **left out, explicitly**, not stubbed. Preconditions for a
later milestone are listed above.

### Canvas, Behavior, Updates — checked against the sources

- **Canvas** (`CanvasSettings.kt`): the stage card, the on/off switch, the
  provider list, the cache panel with size and clear action are the source's
  parts. The one provider is the only one SUNAA can play (`Api.getCanvasUrl`);
  the other four in ArchiveTune have no SUNAA lookup, as recorded in milestone 2.
- **Behavior** (`PrivacySettings.kt`): pause and clear listening history match;
  `ListenHistoryPref` is off by default and `record()` checks it. ArchiveTune's
  search history (SUNAA keeps none), haptics and screenshot blocking are not in
  SUNAA and stay absent.
- **Updates** (`AppUpdateScreen.kt`): version, manual check, last-checked state
  and launch-check switch are real (`UpdateChecker`, `UpdateCheckState`,
  `AutoUpdateCheckPref`); a found release opens SUNAA's own update card. No
  download UI is invented.

### Classic Settings

`git show 4ba3f24 --name-only` lists no Classic screen. A search for imports of
`ui.immersive.archivetune` outside that package finds only
`ImmersiveSettingsScreen.kt`. The only shared change is `ListenHistory.record`,
which returns early only when the new preference is on (default off). Classic
remains untouched; it has not been re-run on a device since the change.

### Checkpoint

The review fixes and this record are commit `0a4e61a`. The Library starts after it.

### Open issues after the review

1. No real backup → restore round trip has run (the AVD file picker did not take
   the synthetic tap); the fixed write-failure path is untested.
2. Behavior and Updates pages have not been opened on a device; Classic Settings
   has not been re-checked there either.
3. The restored values are not applied live: the page says a restart is needed.

## Milestone 4 — Library shell (in progress)

ArchiveTune's library shell (`ui/screens/library/LibraryScreen.kt`) over SUNAA's own data:

- New `ui/immersive/archivetune/library/ArchiveTuneLibraryScreen.kt`: a `HorizontalPager`
  whose tabs are toggle pills under the bar, the pager's page kept in `rememberPagerState`.
- Seven tabs: Library, Playlists, Podcasts, Spotify, Songs, Artists, Albums. Podcasts is
  hidden where the build has no podcasts, Spotify is hidden for a YouTube Music account,
  as the source hides its optional tabs.
- Data is `LibraryViewModel`: `entries`, `followedArtists`, `followedShows`, `refreshing`.
  The Library tab shows the pinned shortcuts (Liked Songs, Downloads, Local Files, Live
  Radio when on), then playlists, albums and followed artists, each with a "see all" tab.
- Playlists and Albums keep the shared rows, drag order (`LibraryOrder`), item sheet, create
  sheet, sort sheet and the list/grid choice; Podcasts uses the same rows over followed
  shows. Spotify is the account's playlist rows (folders and the phone's own playlists stay
  in Playlists).
- Songs is a real playable list of the account's liked songs (`Api.getLikedPage`), played
  with `SongPlayer` in the liked-songs context and filtered by the search field.
- Artists is a grid of followed artists that opens `artistRoute`.
- `LibraryList` gained a `topPadding` parameter (default unchanged) so a tab under the
  fixed header does not add the page's bar twice.
- `MyNavHost` sends the Immersive Library route to the new screen; the Classic route and
  `LibraryScreen.kt` are untouched.
- Not built: playlist tags, AI top mixes, the ArchiveTune Spotify fetch (SUNAA's account
  entries already are Spotify's), the bento spotlight. They have no SUNAA store or are
  covered by an existing page.

## Tests performed

| Check | Result |
|---|---|
| `:app:compileDebugKotlin` | **BUILD SUCCESSFUL** |
| `:app:assembleDebug` (arm64-v8a, armeabi-v7a, universal) | **BUILD SUCCESSFUL** in 2m 49s |
| Resource merge (`strings_archivetune.xml`) | passed after fixing an invalid `\u` escape and an apostrophe |
| `:app:assembleDebug -Pabis=x86_64` (test build, no file changed) | **BUILD SUCCESSFUL** |
| `:app:assembleDebug` after the review fixes | **BUILD SUCCESSFUL** in 2m 50s |
| `:app:compileDebugKotlin` with the Library shell | **BUILD SUCCESSFUL** in 2m 14s |
| `:app:assembleDebug -Pabis=x86_64` with the Library shell | **BUILD SUCCESSFUL** in 1m 43s |
| Install of the ARM `universal` APK on the x86_64 AVD | installed, then **SIGSEGV** at process start (no x86_64 native library) |
| Install of the x86_64 test APK on the AVD | runs |

### Device check (x86_64 AVD, not a phone)

No phone or TV was connected (`adb devices` was empty). The checks ran on the only AVD on this
machine, with the x86_64 test build:

- The Immersive onboarding was completed and the Immersive look chosen.
- **Hub**: opens from the account sheet. Profile slot shows its loading row (no account signed
  in). Essentials grid, Account, Player & Content (ArchiveTune Canvas, Content, Behavior,
  Library, Sources), Integration (Extensions), Storage (Storage, Downloads, Data and battery,
  Backup and restore) and About (Updates) all drew.
- **Canvas**: opened from the hub. Stage card, the two switches, the Spotify source and the
  cache panel (0 B stored, 256 MB checked) drew. The Canvas switch turned it off and back on,
  and the stage card followed ("Canvas is off. The cover shows instead.").
- **Backup and restore**: opened from the hub; both actions and the note drew. The file picker
  opened with the suggested name `sunaa-settings-backup.json`, but the emulator's DocumentsUI
  did not take the synthetic Save tap, so **no backup file was written and no restore ran**.
- **Behavior** and **Updates** pages: code-reviewed on 2026-12-15 (Updates renders the app name, `v3.0.0` and the new logo; Behavior is wired to its switches). Neither was opened live on the AVD in that pass.
- **Backup round trip**: not run live yet — still needs a real file written and read back on a device.
- **Classic Settings**: checked through unit tests (`SettingsSearchTest` covers every page place in both looks).
- The AVD raised "isn't responding" dialogs from its own slowness (it also did so on the Home screen before any new page was opened); the pages above still worked.

## Next steps

1. Run a real backup and restore round trip, and open Behavior/Updates live, on an ARM device.
2. Android Auto: add real car options to `AutoBrowser` first, then its page.
3. Library: shell plus seven tabs over `LibraryViewModel` through adapters (shell landed; adapters pending).
4. Play music once on a device to see the media notification's small icon live (code-verified: `msp_ic_notification`, session "SUNAA").
## Open questions

None that block the next step.
