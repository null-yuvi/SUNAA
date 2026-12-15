# Phase 2 — Complete ArchiveTune Settings inventory

Source root: `app/src/main/kotlin/moe/rukamori/archivetune/`
Hub: `ui/screens/settings/SettingsScreen.kt`
Routes: `ui/screens/NavigationBuilder.kt` (`settings/*`)
Preference keys: `constants/PreferenceKeys.kt` and the `*Key` constants used in each
screen (table column "Keys").
Strings: extracted from every settings file (`R.string.*`), so every label and
dialog named here exists in the source.

Classification used below:

- **A — supported by SUNAA**: the same setting exists and works. Port the
  ArchiveTune rows and connect them to SUNAA's object/function.
- **B — partial**: SUNAA has a related feature, but not every control or
  option. Port the ArchiveTune UI and recreate the missing choices on SUNAA.
- **C — missing**: SUNAA has no equivalent. Recreate the feature (Scenario B)
  before the transplanted control can be real. A placeholder is not allowed.

## 1. Hub (`SettingsScreen.kt` + `SettingsDataBuilders.kt`)

Layout, top to bottom:

1. `LargeFlexibleTopAppBar`, title "Settings", back button (long press: back to
   main).
2. Profile slot: loading skeleton, profile card (name, email/handle, banner,
   avatar, "Manage") or hidden when signed out.
3. Update banner (`hasUpdate`) with dismiss.
4. Permission banner (audio/storage + notifications) with "Allow".
5. Section header "Essentials" and a 2-column highlights grid:
   Appearance, Playback, Lyrics, Stats (each with a rounded-polygon glyph).
6. Group "Player & content": Canvas, Content, Media notification, Behavior.
7. Group "Integration": Android Auto, Integration, Modules, AI integration,
   Internet.
8. Group "Storage": Storage, Backup & restore.
9. Group "About": Developer options, Default links (Android 12+), Updates,
   About.
10. Account group (only when signed out).
11. Motion: staged reveal on scroll, segmented `ListItem`s, pressed icon shape
    and chevron shift.

Hub routes: `settings/account`, `stats`, `settings/appearance`,
`settings/player`, `settings/modules`, `settings/canvas`, `settings/lyrics`,
`settings/content`, `settings/media_notification`, `settings/privacy`,
`settings/integration`, `settings/android_auto`,
`settings/ai_integration`, `settings/internet`, `settings/storage`,
`settings/backup_restore`, `settings/misc`, `settings/update`, `settings/about`.

SUNAA mapping: the hub is a **new implementation** in SUNAA (SUNAA's
Immersive root is a plain grouped list). Category targets must be SUNAA's real
pages: Accounts, Sources, Playback, Transitions, Library, Downloads, Lyrics,
Display, Data, Storage, App. Missing targets from the hub list need new pages
(see table §3). This is Scenario A for the hub shell (keep ArchiveTune UI,
replace links), Scenario B for missing screens.

## 2. Settings screens — inventory and mapping

### 2.1 AccountSettings.kt → `settings/account`

- Saved accounts list (add, switch, remove), current account card.
- Login: normal and token/advanced login, `UseLoginForBrowse`, visitor data,
  account name/email/channel handle.
- Sync: `YtmSyncKey`, `ForceSyncOnAccountSwitchKey`, data sync id, selected YTM
  playlists.
- Sign out dialog, unsaved-account dialog, hidden playlists entry.
- Keys: `AccountChannelHandleKey`, `AccountEmailKey`, `AccountNameKey`,
  `AccountSessionIndexKey`, `DataSyncIdKey`, `ForceSyncOnAccountSwitchKey`,
  `InnerTubeCookieKey`, `SavedAccountsKey`, `SelectedYtmPlaylistsKey`,
  `UseLoginForBrowse`, `VisitorDataKey`, `YtmSyncKey`.
- SUNAA: **B**. SUNAA has Accounts (`AccountsPage`), Spotify/YTM sign-in,
  and account switching. The multi-account list, token login, per-account sync
  and hidden-playlists screen do not exist in the Immersive page.
  Portrait the ArchiveTune screen; adapt actions to
  `AccountProviderPref` / account sign-in flow.

### 2.2 AppearanceSettings.kt → `settings/appearance`

- Theme colours: dynamic theme, custom palette (`PalettePickerScreen`), theme
  creator (`ThemeStudioComponents`).
- Dark theme: follow system / on / off.
- Pure black.
- Blur: `DisableBlurKey`, `BlurRadiusKey`, `BackdropEnabledKey`,
  `BackdropBlurAmountKey`; glass performance warning.
- Custom font (`CustomFontNameKey`, `CustomFontUriKey`), font preference
  (default / system / custom).
- App icon (`IconScreen`), AOD customisation (`AodCustomizedScreen`).
- Lyrics animations (`LyricsAnimationSettings`).
- Player style/background/buttons/slider, navigation bar style, mini player
  background, thumbnails, library chips arrangement, playlist tags arrangement.
- Artwork colour extraction / crop thumbnail to square / swipe thumbnail /
  hide player thumbnail.
- Keys: `BackdropBlurAmountKey`, `BackdropEnabledKey`, `BlurRadiusKey`,
  `CustomFontNameKey`, `CustomFontUriKey`, `DisableBlurKey`, `PureBlackKey`.
- SUNAA: **B**. SUNAA has Display (look, theme, wallpaper, accent, font
  system switch, rotation), `ThemeSettings.kt`, `WallpaperSettings.kt`,
  `AppearancePref`, `LiquidGlassPref`, cover sizing. Missing: custom palette
  picker, app icon, AOD customisation, player background styles, navigation
  bar styles, thumbnail options, library chip arrangement.

### 2.3 PlayerSettings.kt → `settings/player`

- Playback behaviours; queue (`persistent_queue`, `persistent_queue_desc`),
  `permanent_shuffle`, preload next song (+ warning), seek seconds addup,
  skip silence, play video as official audio, SponsorBlock group and API/categories.
- Keys: loaded through other helpers (no `rememberPreference` in the file);
  uses `constants/PreferenceKeys.kt` values.
- SUNAA: **A/B**. SUNAA has Playback (autoplay, YTM playlist autoplay,
  music during calls, app shuffle, transitions/AutoMix, equalizer, native
  audio, keep playing, headset skip), queue, SponsorBlock. Missing: preload
  next song, permanent shuffle, persistent queue, seek step, skip silence,
  video-as-audio.

### 2.4 LyricsSettings.kt + LyricsAnimationSettings.kt → `settings/lyrics`

- Providers: LRClib, Kugou, LrcRed, Megalobiz, SimpMusic, Unison, YouLyPlus,
  BetterLyrics (Portato), Binimum, Paxsenix (Apple Music, Spotify, Musixmatch),
  API keys, provider stats and recent requests.
- Display: mode (Enhanced/V2), text size, line spacing, line blur, click to
  change line, auto-scroll, global sync offset and its mode, romanisation
  (Chinese, Hindi, Japanese, Korean, other), animation style (V2 only), bounce,
  fill width, glow, LRC bounce.
- Cache clear.
- Keys: `LyricsClickKey`, `LyricsGlobalSyncOffsetKey`, `LyricsLineBlurKey`,
  `LyricsLineSpacingKey`, `LyricsModeKey`, `LyricsRomanize*Key`,
  `LyricsScrollKey`, `LyricsSyncOffsetModeKey`, `LyricsTextSizeKey`,
  `LyricsV2*Key`.
- SUNAA: **B**. SUNAA has lyrics sources (Spotify/LRCLIB/NetEase/Genius),
  word sync, blur, translation, romanisation, keep-awake, preview lines.
  Missing: provider enable list, per-source API keys, sync offset, text size,
  line spacing, animation styles.

### 2.5 ContentSettings.kt → `settings/content`

- App language (system / language picker), content language and country.
- Hide explicit, hide video, hide YouTube.
- Quick picks (count, "you might like" source, playlist suggestion source,
  last song listened).
- Keys: `key` plus locale use-cases.
- SUNAA: **A/B**. SUNAA has language (69 languages), explicit content
  filtering in the account, data saver. Missing: content language/country,
  quick picks settings, hide video.

### 2.6 MediaNotificationSettings.kt → `settings/media_notification`

- Notification health (permission, channel blocked, app blocked).
- Importance, channel, app notifications.
- Button list: like, add to library, download, radio, repeat, shuffle, close,
  sleep timer; add/reorder/remove buttons, max buttons, position.
- Dismiss behaviour.
- Keys: several `media_notification_*` keys.
- SUNAA: **C/B**. SUNAA has a media session + notification
  (`host-android`), but no configurable buttons screen. Recreate with SUNAA's
  notification actions and Media3 session.

### 2.7 PrivacySettings.kt (hub "Behavior") → `settings/privacy`

- Haptics.
- Screenshot disabling.
- Search history: pause, clear.
- Listen history: pause, clear.
- Listening stats reset.
- Keys: `haptics`, `disable_screenshot`, etc.
- SUNAA: **B**. SUNAA has Recents and stats (`Recap`), no behaviour page.
  Haptics and screenshot flag need new prefs; history clear connects to
  SUNAA's local data.

### 2.8 IntegrationScreen.kt → `settings/integration`

- Spotify account/connect, Spotify library reload, show playlists.
- Last.fm (`settings/lastfm`), ListenBrainz, Discord.
- Keys: `ListenBrainzEnabledKey`, `ListenBrainzTokenKey`,
  `ShowSpotifyPlaylistsKey`.
- SUNAA: **B/C**. SUNAA has Spotify account (primary account) and YTM. No
  Last.fm, ListenBrainz or Discord. If the ArchiveTune UI is transplanted, those
  providers must be implemented for real or the rows must be absent (not fake).

### 2.9 ModulesSettings.kt / ModuleDetailsSettings.kt → `settings/modules`

- Installed modules list, enable/disable, order (up/down), remove.
- Add module by URL, catalog add/edit, install review, diagnostics, updates,
  module metadata, configuration values, password show/hide.
- SUNAA: **B**. SUNAA has Extensions (installed extensions, registry,
  permissions, updates). This is the natural mapping: ArchiveTune module rows →
  SUNAA extensions; ArchiveTune module details → SUNAA extension detail.
  Reuse `ui/immersive/pages/ImmersiveExtensionsScreen.kt` and
  `ImmersiveExtensionDetail.kt` functionality; do not create a second extension
  store.

### 2.10 CanvasSettings.kt → `settings/canvas`

- Enable Canvas, source (all / Spotify / TIDAL / Apple Music), Wi-Fi only,
  provider health, cache size and clear.
- SUNAA: **B/C**. SUNAA has artwork "canvas" focus/backdrop but no Canvas
  provider feature. MusicVideoPref exists. This needs a real provider or must
  be omitted from the migrated hub list.

### 2.11 StorageSettings.kt → `settings/storage`

- Storage overview (used/free/percent), location (internal/removable), migrate
  cache/downloads, storage limit, smart trimmer, max image/song cache, clear
  image cache, clear song cache, clear downloads, clear canvas cache.
- SUNAA: **A/B**. SUNAA has Storage page, download folder, OfflineStore,
  visible/private downloads, cache. Map each row to a real SUNAA store; add
  the missing ones (max cache, smart trimmer) to SUNAA's download layer.

### 2.12 BackupAndRestore.kt → `settings/backup_restore`

- Backup categories: account, downloads, library, settings.
- Create/restore backup, scheduled backup (daily/weekly/monthly/custom,
  directory, overwrite).
- Import CSV/M3U, export playlist CSV, online import priority.
- Keys: `ImportSourcePriorityKey`.
- SUNAA: **C**. SUNAA has no backup/restore. Recreate over SUNAA's
  SharedPreferences, local playlists and OfflineStore. Do not transplant
  ArchiveTune's Room schema.

### 2.13 AndroidAutoSettings.kt → `settings/android_auto`

- Permissions/health, network mode (metered/offline/unmetered), artwork and
  playback over metered, online recommendations, voice search, local songs,
  primary/secondary action slots (like, radio, repeat, shuffle, none) and
  preview.
- SUNAA: **B**. SUNAA has an Android Auto browse tree in `host-android`.
  Port the ArchiveTune layout and connect to SUNAA's Auto actions; recreate
  the missing slots.

### 2.14 AiIntegrationSettings.kt → `settings/ai_integration`

- Provider (none / OpenAI / Gemini / OpenRouter / custom), model list and
  search, API key, endpoint, custom prompt, request parameters, test API,
  translation settings.
- SUNAA: **C**. No AI integration. Needs a real HTTP client and keys before
  the screen can ship.

### 2.15 InternetSettings.kt → `settings/internet`

- Proxy (type, host, port, auth), test connection, bypass proxy for streams.
- DNS over HTTPS (provider, custom URL, test).
- SUNAA: **C**. SUNAA has no proxy/DNS settings. The Web Player and OkHttp
  stack would need to honour them.

### 2.16 LocalSongSettings.kt

- Scan scope (device / folders), folder picker, audio permission, auto scan,
  scan filters, latest scan, metadata unavailable note.
- SUNAA: **A/B**. SUNAA has Local Files (`LocalFilesScreen`,
  `LocalFilesPref`, MediaStore scan). Port the ArchiveTune scan UI onto
  SUNAA's local files index.

### 2.17 AboutScreen, ChangelogScreen, UpdateScreen/AppUpdateScreen,
### DebugSettings, LogcatScreen, HiddenPlaylistsScreen

- About: developers, contributors, translations, licences, links.
- Changelog: release list.
- Update: check, download, install, badge.
- Debug: debug logs, nerd stats, codec on player, Discord debug UI.
- Logcat: live log viewer with levels, search, export.
- Hidden playlists: list and unhide.
- SUNAA: **A/B**. SUNAA has About, What's New, update checker, diagnostic
  report, hidden songs (not playlists), stats for nerds. Map:
  hidden playlists → SUNAA's playlist hide (local pref) or the existing
  Hidden Songs pattern; logcat → SUNAA's logbook.

### 2.18 LastFMSettings.kt / ListenBrainzManager.kt / DiscordSettings.kt /
### DiscordExperimental.kt / MusicTogetherScreen.kt

- Last.fm: service (Last.fm/Libre.fm), login, credentials, scrobble config.
- ListenBrainz: token, scrobbling.
- Discord: OAuth token, presence content, images, buttons, debug.
- Music Together: shared listening session.
- SUNAA: **C** for each. These need real backends. They are not part of
  SUNAA's current feature set; the migration must either implement them or
  leave them out of the hub with the omission recorded. A fake row is not
  allowed.

### 2.19 AodCustomizedScreen.kt → `settings/appearance/aod_customized`

- Always-on display: mode, clock style, background style, accent, artwork,
  glow, ambient intensity/brightness, auto dimming, auto lock, auto start on
  screen off, gestures, proximity blackout, pixel shift, shake to unlock,
  touch lock, content visibility (clock, battery, album, artist, controls,
  progress, time labels, lyric ticker, exit button, thumbnail), sizes,
  spacing, preview.
- 34 preference keys (`Aod*Key`, `ThumbnailCornerRadiusKey`).
- SUNAA: **C**. No AOD feature. This is a large new feature (foreground
  service + overlay). It cannot be transplanted as a working screen without it.

### 2.20 IconScreen.kt → `settings/appearance/icon`

- Launcher icon choice, themed icon preview.
- SUNAA: **C**. Needs launcher activity aliases for each icon.

### 2.21 PalettePickerScreen.kt, ThemeStudioComponents.kt,
### CustomizeBackground.kt → appearance sub-pages

- Palette picker, theme creator, player background image with blur,
  brightness, contrast, scale, crop; custom background preview.
- Keys: `PlayerCustomBlurKey`, `PlayerCustomBrightnessKey`,
  `PlayerCustomContrastKey`, `PlayerCustomImageUriKey`.
- SUNAA: **B**. SUNAA has wallpaper + cover colours. The custom player
  background feature does not exist; recreate over the Immersive player backdrop.

### 2.22 SettingsSearch.kt equivalent

- ArchiveTune has no global search in this Settings hub (the new hub is a
  list only). SUNAA's Immersive Settings **does** have search
  (`SettingsSearch.immersive`). Keep SUNAA's search, restyled to the
  ArchiveTune hub, and extend its index for every new screen.

## 3. SUNAA Immersive Settings — current state (what is replaced)

`ImmersiveSettingsScreen.kt` pages:
`Root, Playback, Sources, Lyrics, StreamingWifi, StreamingCell, Crossfade,
Downloads, DownloadQuality, Storage, Data, Display, Look, Rotation, Language,
LyricsLanguage, App, Accounts, Library, Wallpaper, Themes`.

Root groups: music (Accounts, Sources), root (Playback, Transitions, Library,
Downloads, Lyrics), more (Display, Data, Storage, App). Search over the pages.

Every one of these preferences and pages must stay reachable after the
transplant; the ArchiveTune hub groups them under its own labels. Anything the
ArchiveTune hub lists that SUNAA does not have is a Scenario B item above.

## 4. Settings migration order (dependency-aware)

1. Hub shell + models + components + dimensions + drawables/strings.
2. `SettingsPage`/route map: ArchiveTune hub entry → SUNAA page or new page.
3. Screens that are A: Playback (Player), Lyrics, Storage, Content/Language,
   Accounts, Modules/Extensions, Local songs, About/Updates.
4. Screens that are B: Appearance, Media notification, Behavior,
   Android Auto, Backup, Data.
5. Screens that are C: AOD, Icon, AI, Internet proxy/DoH, Last.fm,
   ListenBrainz, Discord, Music Together, Canvas, Spotify connect details.
6. Remove SUNAA's old Immersive settings root **only** after every entry it
   had is reachable from the new one.
