# Phase 2 — Complete ArchiveTune Library inventory

Source root: `app/src/main/kotlin/moe/rukamori/archivetune/ui/screens/library/`
Entry: `LibraryScreen.kt` (509 lines)
Filters: `constants/LibraryFilter.kt`

## 1. Screen shell (`LibraryScreen.kt`)

- No top app bar inside the file: a `TopAppBarScrollBehavior` is passed in and
  the content translates under the app bar (`AppBarHeight`), with status-bar
  insets.
- Top tonal gradient (primary/secondary containers, 430 dp) unless
  `DisableBlurKey` is set.
- `HorizontalPager` over the ordered filters, one page per filter.
- Tab row: `ToggleButton` pills with icon + label, `labelLargeEmphasized` on
  the selected tab, `selectableGroup` semantics, centred on the current page.
- Optional playlist-tag filter row (`ShowTagsInLibraryKey`): "All" toggle,
  one colour-dot toggle per tag, "Manage tags" button. Order from
  `PlaylistTagOrderKey`; tags from `Database.allTags()`.
- Filter order from `LibraryChipOrderKey` (`DefaultLibraryFilterOrder`:
  Library, Playlists, Podcasts, Spotify, Songs, Artists, Albums).
- `ShowSpotifyPlaylistsKey` hides/shows the Spotify tab.
- Default tab from `ChipSortTypeKey` (`LibraryFilter`); the pager jumps to it.
- Pull-to-refresh with `LibraryRefreshFeedback`.
- Tag management dialog (`TagsManagementDialog`).

## 2. Tabs and their content

### 2.1 LIBRARY — `LibraryMixScreen.kt` (1232 lines)

- Hero / quick-access bento: Liked Songs tile, Local Files, Downloaded,
  recently played shortcut.
- "Recently played" song cards ("see all").
- "Top mixes" section: AI top mixes, loading, no-history, "configure AI",
  refresh; message states.
- "Your albums", "Your artists", "Your playlists" sections with "see all".
- Most-played album spotlight, mix artist avatars.
- Play / shuffle actions, cached/instant playback badges.
- SUNAA: **B**. SUNAA's Immersive Library has pinned rows (Liked Songs,
  Local Files, Live Radio, Downloads, local playlists), all entries and
  followed artists, but no bento, top mixes, recently played cards or
  spotlight. Data exists in SUNAA (`Recap`, `Recent`, `History`); AI mixes
  do not exist (Scenario B, needs a real source).

### 2.2 PLAYLISTS — `LibraryPlaylistsScreen.kt` (880 lines)

- "Your playlists", "YouTube synced" headings, personal label.
- Grid/list toggle, sort menu: A–Z, Z–A, newest/oldest, recently added,
  recently updated, most/least tracks.
- Playlist card: mosaic/gradient cover, track count, downloaded badge,
  pin/order controls, drag reorder (`library_reorder_playlists`), custom order.
- Menu: play, hide playlist, downloaded filter, create playlist.
- Empty state: title + description + create action.
- SUNAA: **A/B**. SUNAA has playlists, local playlists, pinned rows, drag
  reorder (`LibraryOrder`), create/edit sheets, sort. Missing: tag filter,
  mosaic covers, downloaded badge filter, hide playlist (local), custom-order
  reset.

### 2.3 SPOTIFY — `LibrarySpotifyPlaylistsScreen.kt` (266 lines)

- Spotify playlists fetched from the account, loading/empty/error states.
- SUNAA: **A**. Spotify playlists are already in SUNAA's library entries
  (all playlists come from the account). The separate tab is redundant in
  SUNAA; fold it into Playlists or keep it empty-free.
- Decision needed in Phase 3: keep the tab only if it shows something SUNAA's
  Playlists tab does not (for example, Spotify-owned playlists only).

### 2.4 PODCASTS — `LibraryPodcastsScreen.kt` (346 lines)

- "Your podcasts" hero, subscribed shows, episode counts, "no episodes",
  not-logged-in / sync-disabled states, remove from library, retry.
- SUNAA: **A/B**. SUNAA has followed shows
  (`LibraryViewModel.followedShows`, `ShowScreen`) and a Podcasts chip.
  Missing: hero, episode counts, remove-from-library action (follow/unfollow
  exists in SUNAA).

### 2.5 SONGS — `LibrarySongsScreen.kt` (406 lines)

- Filters: All, Liked, Downloaded.
- Stats: total length, listened count.
- Sort: A–Z, Z–A, artist, recently added, newest/oldest, most played.
- Rows: artwork, title, artist, duration, explicit badge, play/queue options.
- "Liked Songs" header, empty/loading states, "search YT Music" action.
- SUNAA: **B**. SUNAA has song lists through Liked Songs / Local Files /
  Downloads / albums / playlists, but no all-songs library tab with these
  stats and filters. SUNAA's YTM library can return liked songs; Spotify's
  liked songs page exists. Recreate the songs aggregation over SUNAA's data.

### 2.6 ARTISTS — `LibraryArtistsScreen.kt` (482 lines)

- All / Library / Subscribed filters.
- Sort: A–Z, Z–A, newest/oldest, recently added, most/least tracks, play time.
- Grid of avatars and list rows, track counts, play action.
- Empty state.
- SUNAA: **A/B**. SUNAA has followed artists and `ArtistScreen`. Missing:
  artist grid, track counts, sort options, play action.

### 2.7 ALBUMS — `LibraryAlbumsScreen.kt` (565 lines)

- Filters: All / Library / Liked / Downloaded.
- Sort: A–Z, Z–A, artist, year (newest/oldest), recently added,
  newest/oldest, most played, track count, duration.
- Grid cards and list rows; album stats (tracks, total length); random album.
- Explicit badge, play action, empty state.
- SUNAA: **A/B**. SUNAA has saved albums in library entries and
  `AlbumByIdScreen`. Missing: album grid with sort/filter, stats, random
  album.

## 3. Shared library components

- `LibraryExpressiveComponents.kt`: `LibraryArtworkMosaic`,
  `LibraryCollectionHero`, `LibraryHeroArtwork`, `LibraryNowPlayingArtwork`,
  `LibrarySectionHeader`, `LibrarySortButton`, `LibrarySortMenuItem`,
  `LibraryStatBlock`, `LibraryStatRow`, `LibraryViewModeToggle`,
  `libraryGridCardShape`, `rememberLibraryPressScale`,
  `libraryDurationText`.
- `LibraryMediaListCard.kt`: media list card used by list layouts.
- `LibraryEmptyState.kt`: empty-state component.
- `LibraryRefreshFeedback.kt`: refresh feedback.
- `PlaylistTagFilterState.kt`: tag selection state.
- `LibraryMixScreen`: top mixes + bento.
- `LocalSongScreen.kt` (1996 lines) is the local-files library, not the
  account library. SUNAA already has `LocalFilesScreen`; out of scope unless
  the local library presentation is explicitly included.

## 4. SUNAA Immersive Library — current state (what is replaced)

`ImmersiveLibraryScreen.kt` (911 lines):

- `ImmersiveTopBar` + `ImmersiveLargeTitle`, Add, Search and avatar actions.
- Sort row, list/grid toggle, optional search field, kind chips
  (`LibraryChip`: Playlists, By me, Artists, Albums, Podcasts, Songs).
- Pinned entries: Liked Songs, Local Files, Live Radio (behind its toggle),
  Downloads, local playlists.
- Rows / grid with cover, name, subtitle, pin mark, long-press drag reorder
  (`LibraryOrder`), pull to refresh, empty/error states, fast scrollbar.
- Followed artists section with artist rows.
- Sheets: account, create playlist, sort, item menu; Account sheet and
  LibraryItemSheet are shared with the Classic look.

SUNAA data that the transplanted library must use:

- `LibraryViewModel.entries` (Response<List<LibraryEntry>>),
  `account`, `followedArtists`, `followedShows`, `refreshing`, `load()`.
- `data/entity/LibraryEntry`, `ArtistsModel`, `AccountModel`.
- `data/local/LibraryOrder`, `LibraryChips`, `LocalPlaylists`.
- `ui/screens/LibraryEntryCover`, `LibraryItemSheet`, `LibraryCreateSheet`.
- `data/api/Api.HomeCache` ids (Liked, Local Files, Downloads, Episodes, ...).
- `radio.RadioFeaturePref`.

## 5. Library classifications (summary)

| ArchiveTune tab/feature | SUNAA today | Class |
|---|---|---|
| Pager + expressive tab pills | kind chips row | A (shell transplant) |
| Tonal gradient header | Immersive chrome | A |
| Tag filter row + manage tags | none | C (new tags feature) |
| Library bento + top mixes | pinned rows only | B/C (AI mixes missing) |
| Recently played cards | `Recents` page | B |
| Playlists grid + sort + reorder | rows/grid + sort + reorder | A/B |
| Spotify playlists tab | part of entries | A (fold in) |
| Podcasts hero + remove | followed shows + Podcasts chip | A/B |
| Songs tab with stats | no all-songs tab | B |
| Artists grid + counts | followed artists rows | B |
| Albums grid + sort + stats | library entries | B |
| Empty/loading/error states | present | A |
| Pull to refresh | present | A |
| Media list cards | Immersive rows | A (visual transplant) |
| LocalSongScreen | `LocalFilesScreen` | out of scope (local library) |

## 6. Library migration order

1. Shell: pager, tab pills, gradient, tag row, sort/view controls, refresh.
2. Model adapter over `LibraryViewModel` → ArchiveTune page shapes.
3. Playlists, Albums, Artists, Songs tabs (A/B).
4. Mix/Library tab (B; AI mixes depend on a real source or stay absent).
5. Podcasts tab (A/B).
6. Tag feature (C) only if SUNAA gets a tag store for playlists; otherwise
   the tag row is absent, not fake.
7. Delete `ImmersiveLibraryScreen`'s old body after every entry it opened is
   reachable and every sheet still works.
