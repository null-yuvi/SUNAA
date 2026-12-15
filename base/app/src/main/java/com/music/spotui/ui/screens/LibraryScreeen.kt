package com.music.spotui.ui.screens

import com.music.spotui.ui.components.cappedPageWidth
import com.music.spotui.ui.theme.tone
import com.music.spotui.ui.theme.AppText
import com.music.spotui.ui.theme.AppMuted
import com.music.spotui.ui.theme.AppAccent

import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import com.music.spotui.ui.components.SearchClearButton
import com.music.spotui.ui.components.pressable
import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.music.spotui.data.api.Api
import com.music.spotui.data.api.LibraryEdits
import com.music.spotui.data.api.Response
import com.music.spotui.data.entity.AccountModel
import app.myspoti.engine.R
import com.music.spotui.data.entity.LibraryEntry
import com.music.spotui.data.local.LibraryOrder
import com.music.spotui.data.preferences.isLibraryGridView
import com.music.spotui.data.preferences.setLibraryGridView
import com.music.spotui.ui.components.Snackbar
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.navigation.albumRoute
import com.music.spotui.ui.navigation.artistRoute
import com.music.spotui.ui.navigation.playlistRoute
import com.music.spotui.ui.navigation.folderRoute
import com.music.spotui.ui.navigation.localPlaylistRoute
import com.music.spotui.ui.navigation.showRoute
import com.music.spotui.ui.theme.AppBackground
import com.music.spotui.ui.theme.AppPalette
import com.music.spotui.ui.viewmodel.LibraryViewModel
import com.music.spotui.ui.components.bottomBarsSpace
import com.music.spotui.ui.components.windowSize
import kotlinx.coroutines.launch

/*
 * SUNAA — Library, Classic look, in the ArchiveTune shell.
 *
 * Adapted from ArchiveTune (2026), © Rukamori — github.com/rukamori, GPL-3.0:
 * ui/screens/library/LibraryScreen.kt (the pager over tabs with the toggle pills,
 * commit 2973fbb) and LibraryMixScreen.kt `LibraryQuickAccessBento`. The tabs show
 * SUNAA's own data through LibraryViewModel; rows, grid, drag-to-reorder, sheets and
 * routes are SUNAA's. The old single-list LibraryScreen body is replaced; its row
 * and grid helpers below stay as they are.
 */
@OptIn(ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LibraryScreen(navController: NavController) {
    val libraryViewModel: LibraryViewModel = viewModel()
    val entries by libraryViewModel.entries.collectAsState()
    val account by libraryViewModel.account.collectAsState()
    val followedArtists by libraryViewModel.followedArtists.collectAsState()
    val showsLoad by libraryViewModel.followedShows.collectAsState()
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val refreshing by libraryViewModel.refreshing.collectAsState()
    androidx.compose.runtime.LaunchedEffect(com.music.spotui.di.YtmRuntime.chosen) {
        if (!com.music.spotui.di.YtmRuntime.chosen) com.music.spotui.data.api.ProfileCache.ensure(context)
    }
    // The first lists of the library load in the background, ready before a tap.
    androidx.compose.runtime.LaunchedEffect((entries as? Response.Success)?.data?.take(8)?.map { it.spotifyId }) {
        val top = (entries as? Response.Success)?.data.orEmpty().take(8).mapNotNull { e ->
            when {
                e.isFolder || LibraryEdits.isPending(e.spotifyId) || e.spotifyId.startsWith(LOCAL_PLAYLIST_PREFIX) -> null
                e.spotifyId in setOf(Api.HomeCache.LOCAL_FILES_ID, Api.HomeCache.DOWNLOADS_ID, Api.HomeCache.EPISODES_ID) -> null
                e.spotifyId == Api.HomeCache.LIKED_SONGS_ID -> "liked" to ""
                e.isPlaylist -> "playlist" to e.spotifyId
                else -> "album" to e.spotifyId
            }
        }
        if (top.isNotEmpty()) ContextViewModel.prefetchSoon(top)
    }

    val podcastsShown = com.music.spotui.data.api.Features.PODCASTS && !com.music.spotui.di.YtmRuntime.chosen
    // ArchiveTune's tabs, in its order; Podcasts only with the feature, Spotify only off YouTube Music.
    val tabs = remember(podcastsShown) {
        listOf(
            ClassicLibraryTab.LIBRARY,
            ClassicLibraryTab.PLAYLISTS,
            if (podcastsShown) ClassicLibraryTab.PODCASTS else null,
            if (!com.music.spotui.di.YtmRuntime.chosen) ClassicLibraryTab.SPOTIFY else null,
            ClassicLibraryTab.SONGS,
            ClassicLibraryTab.ARTISTS,
            ClassicLibraryTab.ALBUMS,
        ).filterNotNull()
    }
    val pager = androidx.compose.foundation.pager.rememberPagerState { tabs.size }
    val current = tabs.getOrElse(pager.currentPage) { ClassicLibraryTab.LIBRARY }
    androidx.compose.runtime.LaunchedEffect(current) { if (current == ClassicLibraryTab.PODCASTS) libraryViewModel.loadFollowedShows() }

    var creating by remember { mutableStateOf(false) }
    var sorting by remember { mutableStateOf(false) }
    var showAccount by remember { mutableStateOf(false) }
    var itemMenu by remember { mutableStateOf<LibraryEntry?>(null) }
    var searchActive by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var gridView by remember { mutableStateOf(isLibraryGridView(context)) }

    if (showAccount) {
        AccountSheet(
            account = (account as? Response.Success)?.data ?: AccountModel(),
            navController = navController,
            onDismiss = { showAccount = false },
        )
    }
    if (creating) LibraryCreateSheet(navController, onDismiss = { creating = false }, onLibraryChanged = { libraryViewModel.load() })
    if (sorting) LibrarySortSheet(onDismiss = { sorting = false })
    itemMenu?.let { LibraryItemSheet(it, onDismiss = { itemMenu = null }, onChanged = { libraryViewModel.load() }) }

    val loading = entries is Response.Loading
    val failed = entries is Response.Error
    val domain = (entries as? Response.Success)?.data ?: emptyList()
    val allEntries = remember(domain, query) { classicAllEntries(domain, query, context) }
    val (allWithPins, rootPinned) = allEntries
    val artists = remember(followedArtists, query) {
        LibraryOrder.arrangeArtists(followedArtists, LibraryOrder.sort)
            .filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
    }
    val playlists = remember(allWithPins, query) {
        allWithPins.filter { (it.isPlaylist || it.isFolder) && it.spotifyId != Api.HomeCache.LIKED_SONGS_ID && (query.isBlank() || it.name.contains(query, true)) }
    }
    val albums = remember(allWithPins, query) {
        allWithPins.filter { !it.isPlaylist && !it.isFolder && it.spotifyId != Api.HomeCache.LIKED_SONGS_ID && (query.isBlank() || it.name.contains(query, true)) }
    }
    val spotify = remember(domain, query) {
        domain.filter { it.isPlaylist && !it.isFolder && (query.isBlank() || it.name.contains(query, true)) }
    }
    val shows = ((showsLoad as? Response.Success)?.data.orEmpty()).filter {
        query.isBlank() || it.name.contains(query, true)
    }
    val likedCount = com.music.spotui.ui.look.rememberLikedCount()
    val cachedBytes = com.music.spotui.ui.look.rememberMediaCacheBytes()
    val downloadedCount = com.music.spotui.data.offline.OfflineStore.tracks.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(com.music.spotui.ui.theme.PageFill)
            .statusBarsPadding()
    ) {
        // Header: title + create, search and account avatar, as before.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(16.dp, 12.dp, 16.dp, 8.dp)
        ) {
            Text(
                text = stringResource(R.string.navigationbar_musicappitems_yourlibrary_title),
                fontWeight = FontWeight.Bold,
                color = AppText,
                fontSize = 22.sp,
                modifier = Modifier.weight(1f).clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { com.music.spotui.ui.navigation.TabReselect.emit(Routes.Library.route) },
            )
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = stringResource(R.string.create_playlist_content_description),
                tint = AppText,
                modifier = Modifier.pressable(0.96f) { creating = true }.padding(end = 14.dp).size(22.dp),
            )
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = stringResource(R.string.library_search_text_hint),
                tint = if (searchActive) Color(AppPalette.toArgb()) else AppText,
                modifier = Modifier.pressable(0.96f) {
                    searchActive = !searchActive
                    if (!searchActive) query = ""
                }.padding(end = 14.dp).size(22.dp),
            )
            Box(
                modifier = Modifier.size(34.dp).clip(CircleShape).background(tone(0xFF3A3A3A))
                    .clickable { if (com.music.spotui.di.YtmRuntime.chosen) navController.navigate(Routes.Settings.route) else showAccount = true },
                contentAlignment = Alignment.Center
            ) {
                val avatar = (account as? Response.Success)?.data?.imageUrl.orEmpty()
                if (avatar.isNotBlank()) AccountAvatar(avatar, 34.dp)
                else Icon(Icons.Default.Person, contentDescription = stringResource(R.string.account_title), tint = AppText, modifier = Modifier.size(20.dp))
            }
        }

        // ArchiveTune's tab pills: one selected, the pager follows.
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(16.dp, 0.dp, 16.dp, 6.dp),
        ) {
            tabs.forEachIndexed { index, tab ->
                val on = index == pager.currentPage
                Text(
                    stringResource(tab.label),
                    color = if (on) Color.Black else AppText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(50))
                        .background(if (on) AppAccent else tone(0xFF2A2A2A))
                        .clickable { scope.launch { pager.animateScrollToPage(index) } }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }

        if (searchActive) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(16.dp, 0.dp, 16.dp, 6.dp)
                    .clip(RoundedCornerShape(8.dp)).background(tone(0xFF252525)).padding(horizontal = 12.dp),
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF888888), modifier = Modifier.size(18.dp))
                val searchFocus = remember { FocusRequester() }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = AppText, fontSize = 15.sp),
                    modifier = Modifier.weight(1f).padding(8.dp, 10.dp).focusRequester(searchFocus),
                    decorationBox = { inner ->
                        Box {
                            if (query.isEmpty()) Text(stringResource(R.string.navigationbar_musicappitems_search_title), color = Color(0xFF888888), fontSize = 15.sp)
                            inner()
                        }
                    },
                )
                if (query.isNotEmpty()) SearchClearButton(searchFocus, Color(0xFF888888)) { query = "" }
            }
        }

        androidx.compose.foundation.pager.HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            when (tabs.getOrElse(page) { ClassicLibraryTab.LIBRARY }) {
                ClassicLibraryTab.LIBRARY -> ClassicLibraryHomeTab(
                    entries = allWithPins,
                    loading = loading,
                    failed = failed,
                    artists = artists,
                    query = query,
                    refreshing = refreshing,
                    onRefresh = { libraryViewModel.refresh() },
                    navController = navController,
                    likedCount = likedCount,
                    cachedBytes = cachedBytes,
                    downloadedCount = downloadedCount,
                    onSeeAll = { tab -> scope.launch { pager.animateScrollToPage(tabs.indexOf(tab)) } },
                )
                ClassicLibraryTab.PLAYLISTS -> ClassicEntryTab(
                    entries = playlists, loading = loading, failed = failed,
                    onRetry = { libraryViewModel.load() }, refreshing = refreshing,
                    onRefresh = { libraryViewModel.refresh() }, navController = navController,
                    gridView = gridView,
                    onToggleGrid = { gridView = !gridView; setLibraryGridView(context, gridView) },
                    onSort = { sorting = true }, onMenu = { itemMenu = it },
                    reorderLevel = if (query.isBlank()) LibraryOrder.ROOT else null,
                    pinned = rootPinned,
                    emptyText = stringResource(R.string.at_library_empty_playlists),
                )
                ClassicLibraryTab.PODCASTS -> ClassicEntryTab(
                    entries = shows, loading = showsLoad is Response.Loading, failed = showsLoad is Response.Error,
                    onRetry = { libraryViewModel.loadFollowedShows() }, refreshing = refreshing,
                    onRefresh = { libraryViewModel.refresh() }, navController = navController,
                    gridView = gridView,
                    onToggleGrid = { gridView = !gridView; setLibraryGridView(context, gridView) },
                    onSort = { sorting = true }, onMenu = { itemMenu = it },
                    reorderLevel = null, pinned = 0,
                    emptyText = when {
                        showsLoad is Response.Error -> stringResource(R.string.library_podcasts_error)
                        else -> stringResource(R.string.library_podcasts_empty)
                    },
                )
                ClassicLibraryTab.SPOTIFY -> ClassicEntryTab(
                    entries = spotify, loading = loading, failed = failed,
                    onRetry = { libraryViewModel.load() }, refreshing = refreshing,
                    onRefresh = { libraryViewModel.refresh() }, navController = navController,
                    gridView = gridView,
                    onToggleGrid = { gridView = !gridView; setLibraryGridView(context, gridView) },
                    onSort = { sorting = true }, onMenu = { itemMenu = it },
                    reorderLevel = null, pinned = 0,
                    emptyText = stringResource(R.string.at_library_empty_spotify),
                )
                ClassicLibraryTab.SONGS -> ClassicSongsTab(
                    query = query, refreshing = refreshing,
                    onRefresh = { libraryViewModel.refresh() },
                    active = pager.currentPage == page && tabs.getOrNull(page) == ClassicLibraryTab.SONGS,
                )
                ClassicLibraryTab.ARTISTS -> ClassicArtistsTab(
                    artists = artists, loading = loading, failed = failed,
                    onRetry = { libraryViewModel.load() }, refreshing = refreshing,
                    onRefresh = { libraryViewModel.refresh() },
                    emptyText = stringResource(R.string.at_library_empty_artists),
                    navController = navController,
                )
                ClassicLibraryTab.ALBUMS -> ClassicEntryTab(
                    entries = albums, loading = loading, failed = failed,
                    onRetry = { libraryViewModel.load() }, refreshing = refreshing,
                    onRefresh = { libraryViewModel.refresh() }, navController = navController,
                    gridView = gridView,
                    onToggleGrid = { gridView = !gridView; setLibraryGridView(context, gridView) },
                    onSort = { sorting = true }, onMenu = { itemMenu = it },
                    reorderLevel = if (query.isBlank()) LibraryOrder.ROOT else null,
                    pinned = rootPinned,
                    emptyText = stringResource(R.string.at_library_empty_albums),
                )
            }
        }
    }

    // Re-tap on the Library tab: back to the first tab.
    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.music.spotui.ui.navigation.TabReselect.library.collect { pager.animateScrollToPage(0) }
    }
}

/** ArchiveTune's tabs, in its order: Library, Playlists, Podcasts, Spotify, Songs, Artists, Albums. */
private enum class ClassicLibraryTab(@androidx.annotation.StringRes val label: Int) {
    LIBRARY(R.string.at_library_tab_library),
    PLAYLISTS(R.string.library_chip_playlists),
    PODCASTS(R.string.library_chip_podcasts),
    SPOTIFY(R.string.at_library_tab_spotify),
    SONGS(R.string.at_library_tab_songs),
    ARTISTS(R.string.library_chip_artists),
    ALBUMS(R.string.library_chip_albums),
}

/** SUNAA's library entries with its own folders inserted and ordered, as the old screen built them. */
private fun classicAllEntries(
    domain: List<LibraryEntry>,
    query: String,
    context: android.content.Context,
): Pair<List<LibraryEntry>, Int> {
    val localName = context.getString(R.string.local_files_title)
    val downloadsName = context.getString(R.string.collection_downloaded)
    val likedName = context.getString(R.string.collection_liked_songs_title)
    val localSubtitle = context.getString(R.string.assisted_curation_search_playlist) + " • " + context.getString(R.string.local_playlist_subtitle)
    val hasDownloads = com.music.spotui.data.offline.OfflineStore.tracks.isNotEmpty() ||
        com.music.spotui.data.offline.OfflineDownloader.requests.isNotEmpty()
    val radioOn = com.music.spotui.radio.RadioFeaturePref.on
    val radioName = context.getString(R.string.live_radio_title)
    val rootPinned = domain.indexOfFirst { (it.spotifyId == Api.HomeCache.LIKED_SONGS_ID || it.uri == com.music.spotui.data.api.YtmScreens.LIKED_MUSIC_URI) } +
        (if (com.music.spotui.data.preferences.LocalFilesPref.shown) 2 else 1) + (if (radioOn) 1 else 0) + (if (hasDownloads) 1 else 0)
    val list = domain.map {
        if (it.spotifyId == Api.HomeCache.LIKED_SONGS_ID) it.copy(name = likedName, subtitle = "") else it
    }.let { base ->
        val local = LibraryEntry(
            spotifyId = Api.HomeCache.LOCAL_FILES_ID, name = localName, subtitle = "",
            coverUri = "android.resource://${context.packageName}/drawable/local_files_cover", isPlaylist = true,
        )
        val radio = LibraryEntry(
            spotifyId = com.music.spotui.radio.RadioFeaturePref.LIBRARY_ENTRY_ID, name = radioName, subtitle = "",
            coverUri = "android.resource://${context.packageName}/drawable/live_radio_cover", isPlaylist = true,
        )
        val downloads = LibraryEntry(
            spotifyId = Api.HomeCache.DOWNLOADS_ID, name = downloadsName, subtitle = "", coverUri = "", isPlaylist = true,
        )
        val at = base.indexOfFirst { (it.spotifyId == Api.HomeCache.LIKED_SONGS_ID || it.uri == com.music.spotui.data.api.YtmScreens.LIKED_MUSIC_URI) } + 1
        val localLists = com.music.spotui.data.local.LocalPlaylists.list().map { p ->
            LibraryEntry(
                spotifyId = LOCAL_PLAYLIST_PREFIX + p.id, name = p.name,
                subtitle = localSubtitle, coverUri = "", isPlaylist = true,
            )
        }
        base.take(at) + (if (com.music.spotui.data.preferences.LocalFilesPref.shown) listOf(local) else emptyList()) +
            (if (radioOn) listOf(radio) else emptyList()) +
            (if (hasDownloads) listOf(downloads) else emptyList()) + localLists + base.drop(at)
    }.let { arranged ->
        LibraryOrder.version
        LibraryOrder.arrange(arranged, LibraryOrder.sort, LibraryOrder.custom(LibraryOrder.ROOT), rootPinned)
    }
    return arrangedToPair(list, rootPinned)
}

private fun arrangedToPair(list: List<LibraryEntry>, pinned: Int): Pair<List<LibraryEntry>, Int> {
    return list to pinned
}

/** The Library tab: ArchiveTune's quick-access tiles, then playlists, albums and followed artists. */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun ClassicLibraryHomeTab(
    entries: List<LibraryEntry>,
    loading: Boolean,
    failed: Boolean,
    artists: List<com.music.spotui.data.entity.ArtistsModel>,
    query: String,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    navController: NavController,
    likedCount: Int,
    cachedBytes: Long,
    downloadedCount: Int,
    onSeeAll: (ClassicLibraryTab) -> Unit,
) {
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val shortcuts = remember(entries) {
        entries.filter {
            it.spotifyId == Api.HomeCache.LIKED_SONGS_ID || it.spotifyId == Api.HomeCache.DOWNLOADS_ID ||
                it.spotifyId == Api.HomeCache.LOCAL_FILES_ID || it.spotifyId == com.music.spotui.radio.RadioFeaturePref.LIBRARY_ENTRY_ID
        }
    }
    val playlists = entries.filter { (it.isPlaylist || it.isFolder) && it !in shortcuts && (query.isBlank() || it.name.contains(query, true)) }
    val albums = entries.filter { !it.isPlaylist && !it.isFolder && (query.isBlank() || it.name.contains(query, true)) }
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 8.dp, bottom = com.music.spotui.ui.components.bottomBarsSpace()),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (loading) {
                item(key = "loading") { LibrarySkeleton(PaddingValues(0.dp)) }
                return@LazyColumn
            }
            item(key = "quick-access") {
                com.music.spotui.ui.look.LibraryQuickAccessBento(
                    likedCount = likedCount,
                    downloadedCount = downloadedCount,
                    cachedBytes = cachedBytes,
                    onOpenLiked = { navController.navigate(Routes.Liked.route) },
                    onOpenDownloaded = { navController.navigate(Routes.Downloads.route) },
                    onOpenCached = { navController.navigate(Routes.Cached.route) },
                    onOpenLocal = { navController.navigate(Routes.LocalFiles.route) },
                    onOpenTop = { navController.navigate(Routes.Top.route) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    accent = AppAccent,
                    surface = tone(0xFF262626),
                    onSurface = AppText,
                    muted = AppMuted,
                    likedContainer = tone(0xFF262626),
                )
            }
            if (playlists.isNotEmpty()) {
                item(key = "playlists-header") {
                    ClassicSectionHeader(stringResource(R.string.library_chip_playlists)) { onSeeAll(ClassicLibraryTab.PLAYLISTS) }
                }
                items(playlists.take(6), key = { "pl:${LibraryOrder.key(it)}" }) { entry ->
                    ClassicShortcutRow(entry, navController)
                }
            }
            if (albums.isNotEmpty()) {
                item(key = "albums-header") {
                    ClassicSectionHeader(stringResource(R.string.library_chip_albums)) { onSeeAll(ClassicLibraryTab.ALBUMS) }
                }
                items(albums.take(6), key = { "al:${LibraryOrder.key(it)}" }) { entry ->
                    ClassicShortcutRow(entry, navController)
                }
            }
            if (artists.isNotEmpty()) {
                item(key = "artists-header") {
                    ClassicSectionHeader(stringResource(R.string.song_dna_search_chip_followed_artists)) { onSeeAll(ClassicLibraryTab.ARTISTS) }
                }
                items(artists.take(6), key = { "ar:${it.id.ifBlank { it.name }}" }) { artist ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { navController.navigate(artistRoute(artist.name, artist.id)) }
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                    ) {
                        GlideImage(
                            model = artist.coverUri, contentDescription = null, contentScale = ContentScale.Crop,
                            modifier = Modifier.size(52.dp).clip(CircleShape),
                        )
                        Column(Modifier.padding(start = 14.dp)) {
                            Text(artist.name, color = AppText, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(stringResource(R.string.artist_subtitle), color = AppMuted, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            }
            if (failed) {
                item(key = "error") {
                    Box(Modifier.padding(20.dp)) { Snackbar(showMessage = stringResource(R.string.library_error)) }
                }
            }
        }
    }
}

@Composable
private fun ClassicSectionHeader(title: String, onSeeAll: (() -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Text(title, color = AppText, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (onSeeAll != null) {
            Text(
                stringResource(R.string.see_all),
                color = AppAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onSeeAll() }.padding(6.dp),
            )
        }
    }
}

@Composable
private fun ClassicShortcutRow(entry: LibraryEntry, navController: NavController) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().pressable(0.97f) { openLibraryEntry(entry, navController) }
            .padding(horizontal = 20.dp, vertical = 6.dp),
    ) {
        LibraryEntryCover(entry, Modifier.size(52.dp).clip(RoundedCornerShape(6.dp)))
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(entry.name, color = AppText, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (entry.subtitle.isNotBlank()) Text(entry.subtitle, color = AppMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** One entries tab: SUNAA's rows (or its grid) behind ArchiveTune's tab, with sort and view controls. */
@Composable
private fun ClassicEntryTab(
    entries: List<LibraryEntry>,
    loading: Boolean,
    failed: Boolean,
    onRetry: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    navController: NavController,
    gridView: Boolean,
    onToggleGrid: () -> Unit,
    onSort: () -> Unit,
    onMenu: (LibraryEntry) -> Unit,
    reorderLevel: String?,
    pinned: Int,
    emptyText: String,
) {
    val context = LocalContext.current
    val controls: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.pressable(0.96f) { onSort() }.padding(vertical = 6.dp),
            ) {
                Icon(Icons.Default.SwapVert, contentDescription = null, tint = AppText, modifier = Modifier.size(18.dp))
                Text(
                    stringResource(sortLabel(LibraryOrder.sort)),
                    color = AppText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            Icon(
                painter = painterResource(if (gridView) R.drawable.ic_view_list else R.drawable.ic_view_grid),
                contentDescription = stringResource(if (gridView) R.string.list_view else R.string.grid_view),
                tint = AppText,
                modifier = Modifier.pressable(0.96f) { onToggleGrid() }.size(18.dp),
            )
        }
    }
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        if (loading) {
            LibrarySkeleton(PaddingValues(0.dp))
        } else if (gridView) {
            Column(Modifier.fillMaxSize()) {
                controls()
                LibraryGridScreen(PaddingValues(0.dp), entries, emptyList(), navController,
                    reorderLevel = reorderLevel, pinned = pinned, note = emptyText.takeIf { entries.isEmpty() && !failed }, onRetry = onRetry)
            }
        } else {
            SumUpLibraryScreen(PaddingValues(0.dp), entries, emptyList(), navController,
                reorderLevel = reorderLevel, pinned = pinned,
                onChanged = onRetry, note = emptyText.takeIf { entries.isEmpty() && !failed }, onRetry = onRetry)
        }
        if (failed && entries.isEmpty()) {
            Box(Modifier.padding(20.dp, 40.dp)) { Snackbar(showMessage = stringResource(R.string.library_error)) }
        }
    }
}

/** The Songs tab: the account's liked songs, as a real playable list. */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun ClassicSongsTab(
    query: String,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    active: Boolean,
) {
    val context = LocalContext.current
    val state by androidx.compose.runtime.produceState<Pair<List<com.music.spotui.data.entity.SongsModel>, Boolean>>(
        emptyList<com.music.spotui.data.entity.SongsModel>() to false, active
    ) {
        if (!active) return@produceState
        com.music.spotui.di.Graph.api.getLikedPage().collect { r ->
            if (r is Response.Success) value = r.data.tracks to r.data.complete
        }
    }
    val songs = remember(state.first, query) {
        if (query.isBlank()) state.first else state.first.filter {
            it.title.contains(query, true) || it.singer.contains(query, true)
        }
    }
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        if (songs.isEmpty() && state.first.isEmpty() && !state.second) {
            LibrarySkeleton(PaddingValues(0.dp))
        } else if (songs.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.at_library_empty_songs), color = AppMuted, fontSize = 15.sp)
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = bottomBarsSpace()), modifier = Modifier.fillMaxSize()) {
                item(key = "stats") {
                    ClassicSectionHeader(stringResource(R.string.at_library_tab_songs))
                    Text(
                        stringResource(R.string.at_library_songs_count, songs.size),
                        color = AppMuted, fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
                itemsIndexed(songs, key = { _, s -> "song:${s.url}" }) { _, song ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                            .pressable(0.97f) { com.music.spotui.di.SongPlayer.playSong(song.url, context = context, songs = songs) }
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                    ) {
                        GlideImage(
                            model = song.coverUri, contentDescription = null, contentScale = ContentScale.Crop,
                            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(6.dp)),
                        )
                        Column(Modifier.padding(start = 12.dp).weight(1f)) {
                            Text(song.title, color = AppText, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(song.singer, color = AppMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

/** The Artists tab: followed artists as a grid of circles. */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun ClassicArtistsTab(
    artists: List<com.music.spotui.data.entity.ArtistsModel>,
    loading: Boolean,
    failed: Boolean,
    onRetry: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    emptyText: String,
    navController: NavController,
) {
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            loading -> LibrarySkeleton(PaddingValues(0.dp))
            failed -> Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                Snackbar(showMessage = stringResource(R.string.library_error))
            }
            artists.isEmpty() -> Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                Text(emptyText, color = AppMuted, fontSize = 15.sp)
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(com.music.spotui.ui.components.windowSize().columns(4, 120.dp)),
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, bottomBarsSpace()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(artists, key = { _, a -> "artist:${a.id.ifBlank { a.name }}" }) { _, artist ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.pressable(0.97f) { navController.navigate(artistRoute(artist.name, artist.id)) },
                    ) {
                        GlideImage(
                            model = artist.coverUri, contentDescription = null, contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(CircleShape),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            artist.name, color = AppText, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
@Composable
private fun LibraryChipRow(chosen: com.music.spotui.data.local.LibraryChip, onTap: (com.music.spotui.data.local.LibraryChip) -> Unit) {
    val chips = listOf(
        com.music.spotui.data.local.LibraryChip.PLAYLISTS to R.string.library_chip_playlists,
        com.music.spotui.data.local.LibraryChip.BY_ME to R.string.library_chip_by_me,
        com.music.spotui.data.local.LibraryChip.ARTISTS to R.string.library_chip_artists,
        com.music.spotui.data.local.LibraryChip.ALBUMS to R.string.library_chip_albums,
        com.music.spotui.data.local.LibraryChip.PODCASTS to R.string.library_chip_podcasts,
        com.music.spotui.data.local.LibraryChip.SONGS to R.string.library_chip_songs,
    ).filter { com.music.spotui.data.local.LibraryChips.supported(it.first, com.music.spotui.di.YtmRuntime.chosen, com.music.spotui.data.api.Features.PODCASTS) }
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(androidx.compose.foundation.rememberScrollState())
            .padding(16.dp, 0.dp, 16.dp, 6.dp),
    ) {
        for ((chip, label) in chips) {
            val on = chip == chosen
            Text(
                stringResource(label),
                color = if (on) Color.Black else AppText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (on) com.music.spotui.ui.theme.AppAccent else tone(0xFF2A2A2A))
                    .clickable { onTap(chip) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}

@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun AccountAvatar(url: String, size: androidx.compose.ui.unit.Dp) {
    GlideImage(
        modifier = Modifier.size(size).clip(CircleShape),
        model = url,
        contentScale = ContentScale.Crop,
        contentDescription = ""
    )
}

@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun SumUpLibraryScreen(
    padding: PaddingValues,
    entries: List<LibraryEntry>,
    followedArtists: List<com.music.spotui.data.entity.ArtistsModel>,
    navController: NavController,
    /** The library level whose order a long press then a drag changes; null: no moving. */
    reorderLevel: String? = null,
    /** Entries at the top that never move (Liked Songs, Local Files, Downloaded). */
    pinned: Int = 0,
    /** A pin, move or delete changed the library: load it again. */
    onChanged: () -> Unit = {},
    /** Said under the rows, in place of "Your Library is empty" (a chip with nothing of its own). */
    note: String? = null,
    /** With [note]: it tells a failure, and offers to try again. */
    onRetry: (() -> Unit)? = null,
) {
    var itemMenu by remember { mutableStateOf<LibraryEntry?>(null) }
    itemMenu?.let { LibraryItemSheet(it, onDismiss = { itemMenu = null }, onChanged = onChanged) }
    if (entries.isEmpty() && followedArtists.isEmpty() && note == null) {
        Box(modifier = Modifier.padding(20.dp, 40.dp)) { Snackbar(showMessage = stringResource(R.string.library_empty)) }
        return
    }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // Re-tap on the Library tab (or on the "Bibliothèque" title): animated scroll back to
    // the top of the rows already loaded, exactly like the official app.
    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.music.spotui.ui.navigation.TabReselect.library.collect {
            if (listState.firstVisibleItemIndex != 0 || listState.firstVisibleItemScrollOffset != 0) {
                listState.animateScrollToItem(0)
            }
        }
    }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    // The rows as shown, moved live under the finger; saved when the finger lifts.
    // One state for the screen's life: the drag gestures hold on to it.
    var rows by remember { mutableStateOf(entries.distinctBy { LibraryOrder.key(it) }) }
    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }
    val level by androidx.compose.runtime.rememberUpdatedState(reorderLevel)
    val fixed by androidx.compose.runtime.rememberUpdatedState(pinned)
    androidx.compose.runtime.LaunchedEffect(entries) {
        if (dragKey == null) rows = entries.distinctBy { LibraryOrder.key(it) }
    }

    // Moves the dragged row to the row its centre is over (pinned rows excluded).
    fun follow() {
        val key = dragKey ?: return
        val info = listState.layoutInfo.visibleItemsInfo
        val dragged = info.firstOrNull { it.key == key } ?: return
        val centre = dragged.offset + dragOffset + dragged.size / 2f
        val target = info.firstOrNull { it.key != key && it.key is String && centre.toInt() in it.offset until it.offset + it.size } ?: return
        val from = rows.indexOfFirst { LibraryOrder.key(it) == key }
        val to = rows.indexOfFirst { LibraryOrder.key(it) == target.key }
        if (from < fixed || to < fixed || from < 0 || to < 0) return
        // Keeps the list still when the first visible row is involved.
        if (listState.firstVisibleItemIndex == from || listState.firstVisibleItemIndex == to)
            listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        rows = rows.toMutableList().apply { add(to, removeAt(from)) }
        dragOffset += dragged.offset - target.offset
    }

    fun finish() {
        val at = level
        if (dragKey != null && at != null) LibraryOrder.saveCustom(at, rows.drop(fixed).map { LibraryOrder.key(it) })
        dragKey = null
        dragOffset = 0f
    }

    // Near the top or bottom edge, the list scrolls by itself while a row is dragged.
    androidx.compose.runtime.LaunchedEffect(dragKey) {
        if (dragKey == null) return@LaunchedEffect
        val edge = with(density) { 72.dp.toPx() }
        while (dragKey != null) {
            val info = listState.layoutInfo
            val dragged = info.visibleItemsInfo.firstOrNull { it.key == dragKey }
            if (dragged != null) {
                val top = dragged.offset + dragOffset
                val bottom = top + dragged.size
                val speed = when {
                    bottom > info.viewportEndOffset - edge -> 18f
                    top < info.viewportStartOffset + edge -> -18f
                    else -> 0f
                }
                if (speed != 0f) {
                    val moved = listState.scrollBy(speed)
                    dragOffset += moved
                    follow()
                }
            }
            androidx.compose.runtime.withFrameNanos { }
        }
    }

    Box(Modifier.fillMaxSize().padding(padding)) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 10.dp, bottom = com.music.spotui.ui.components.bottomBarsSpace()),
        modifier = Modifier
            .fillMaxSize()
            // Rows capped at a readable width, centred, on wide windows (they ran 1800 dp long);
            // the grid layout keeps the whole width.
            .cappedPageWidth()
            .background(com.music.spotui.ui.theme.PageFill)
    ) {
        itemsIndexed(rows, key = { _, e -> LibraryOrder.key(e) }) { index, entry ->
            val key = LibraryOrder.key(entry)
            val dragged = dragKey == key
            val movable = reorderLevel != null && index >= pinned
            val hasMenu = entry.uri.isNotBlank() && !LibraryEdits.isPending(entry.spotifyId)
            Row(
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    // Same modifier chain while dragging: changing its shape would rebuild the
                    // gesture detector below and cancel the drag as soon as it starts.
                    .animateItem(fadeInSpec = null, fadeOutSpec = null,
                        placementSpec = if (dragged) null else androidx.compose.animation.core.spring(
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
                            visibilityThreshold = androidx.compose.ui.unit.IntOffset.VisibilityThreshold))
                    .zIndex(if (dragged) 1f else 0f)
                    .graphicsLayer {
                        translationY = if (dragged) dragOffset else 0f
                        if (dragged) { scaleX = 1.03f; scaleY = 1.03f }
                    }
                    .background(if (dragged) tone(0xFF2A2A2A) else Color.Transparent, RoundedCornerShape(8.dp))
                    .pressable(0.96f, onPressHint = { prefetchLibraryEntry(entry) }) { openLibraryEntry(entry, navController) }
                    // Inside the clickable, so a long press that ends without moving opens nothing.
                    .then(if (!movable) Modifier else Modifier.pointerInput(key) {
                        try { detectDragGesturesAfterLongPress(
                            onDragStart = {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                dragKey = key
                                dragOffset = 0f
                            },
                            onDrag = { change, amount -> change.consume(); dragOffset += amount.y; follow() },
                            onDragEnd = { finish() },
                            onDragCancel = { finish() },
                        ) } finally { if (dragKey == key) finish() }
                    })
                    .fillMaxWidth()
                    // The ⋮'s 48 dp touch square reaches 6 dp further than its old 36 dp circle:
                    // the end padding gives them back, the glyph stays 26 dp from the edge.
                    .padding(start = 20.dp, end = if (hasMenu) 14.dp else 20.dp, top = 6.dp, bottom = 6.dp)
            ) {
                LibraryEntryCover(entry, Modifier
                    .size(55.dp)
                    .clip(RoundedCornerShape(if (entry.isPlaylist) 6.dp else 4.dp)),
                )
                Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(text = entry.name, color = AppText, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (entry.pinned) Icon(Icons.Default.PushPin, null, tint = com.music.spotui.ui.theme.AppAccent,
                            modifier = Modifier.padding(end = 4.dp).size(12.dp))
                        Text(text = entry.subtitle, color = AppMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (hasMenu) Icon(Icons.Default.MoreVert, stringResource(R.string.content_description_context_menu),
                    tint = AppMuted, modifier = Modifier.size(com.music.spotui.ui.components.MinTouch).clip(CircleShape).clickable { itemMenu = entry }.padding(12.dp))
            }
        }
        // ── Artists the user follows on Spotify ──
        if (followedArtists.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.song_dna_search_chip_followed_artists),
                    color = AppText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(20.dp, 16.dp, 20.dp, 4.dp),
                )
            }
            items(followedArtists) { artist ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.pressable(0.96f) { navController.navigate(artistRoute(artist.name, artist.id)) }
                        .fillMaxWidth()
                        .padding(20.dp, 6.dp)
                        
                ) {
                    GlideImage(
                        modifier = Modifier
                            .size(55.dp)
                            .clip(CircleShape),
                        model = artist.coverUri,
                        contentScale = ContentScale.Crop,
                        contentDescription = ""
                    )
                    Column(modifier = Modifier.padding(start = 12.dp)) {
                        Text(text = artist.name, color = AppText, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(text = stringResource(R.string.artist_subtitle), color = AppMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        if (note != null) item(key = "library:note") { LibraryNote(note, onRetry) }
    }
    com.music.spotui.ui.components.FastScrollbar(listState, Modifier.align(Alignment.CenterEnd))
    }
}

/** An entry's artwork: Spotify's image, or the drawn cover of the app's own folders. */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun LibraryEntryCover(entry: LibraryEntry, modifier: Modifier) {
    val drawn = when {
        entry.spotifyId == Api.HomeCache.DOWNLOADS_ID -> R.drawable.downloads_cover
        entry.spotifyId == Api.HomeCache.LOCAL_FILES_ID || entry.spotifyId.startsWith(LOCAL_PLAYLIST_PREFIX) -> R.drawable.local_files_cover
        entry.spotifyId == com.music.spotui.radio.RadioFeaturePref.LIBRARY_ENTRY_ID -> R.drawable.live_radio_cover
        entry.isFolder -> R.drawable.folder_cover
        else -> 0
    }
    // Vector drawables are drawn directly (Glide left them blank).
    if (drawn != 0) androidx.compose.foundation.Image(painterResource(drawn), contentDescription = null, modifier = modifier)
    else GlideImage(model = entry.coverUri, contentScale = ContentScale.Crop, contentDescription = "", modifier = modifier)
}

/** Library ids of the phone's own playlists (see LocalPlaylists). */
const val LOCAL_PLAYLIST_PREFIX = "local-playlist:"

private fun prefetchLibraryEntry(entry: LibraryEntry) = when {
    LibraryEdits.isPending(entry.spotifyId) -> Unit
    entry.isFolder || entry.spotifyId.startsWith(LOCAL_PLAYLIST_PREFIX) || entry.spotifyId.startsWith(Api.HomeCache.SHOW_PREFIX) -> Unit
    entry.spotifyId == Api.HomeCache.LOCAL_FILES_ID || entry.spotifyId == Api.HomeCache.DOWNLOADS_ID || entry.spotifyId == Api.HomeCache.EPISODES_ID || entry.spotifyId == Api.HomeCache.NEW_EPISODES_ID -> Unit
    entry.spotifyId == com.music.spotui.radio.RadioFeaturePref.LIBRARY_ENTRY_ID -> Unit
    entry.spotifyId == Api.HomeCache.LIKED_SONGS_ID -> ContextViewModel.prefetch("liked", "")
    entry.isPlaylist -> ContextViewModel.prefetch("playlist", entry.spotifyId)
    else -> ContextViewModel.prefetch("album", entry.spotifyId)
}

private fun openLibraryEntry(entry: LibraryEntry, navController: NavController) {
    // A playlist or folder Spotify is still creating has no page yet.
    if (LibraryEdits.isPending(entry.spotifyId)) return
    if (entry.isFolder) navController.navigate(folderRoute(entry.folderUri, entry.name))
    else if (entry.spotifyId.startsWith(LOCAL_PLAYLIST_PREFIX)) navController.navigate(localPlaylistRoute(entry.spotifyId.removePrefix(LOCAL_PLAYLIST_PREFIX)))
    else if (entry.spotifyId.startsWith(Api.HomeCache.SHOW_PREFIX)) navController.navigate(showRoute(entry.uri.takeIf { it.startsWith("spotify:audiobook:") || it.startsWith("spotify:show:") } ?: entry.spotifyId.removePrefix(Api.HomeCache.SHOW_PREFIX), entry.name))
    else if (entry.spotifyId == Api.HomeCache.DOWNLOADS_ID) navController.navigate(Routes.Downloads.route)
    else if (entry.spotifyId == Api.HomeCache.LOCAL_FILES_ID) navController.navigate(Routes.LocalFiles.route)
    else if (entry.spotifyId == com.music.spotui.radio.RadioFeaturePref.LIBRARY_ENTRY_ID) navController.navigate(Routes.LiveRadio.route)
    else if (entry.spotifyId == Api.HomeCache.LIKED_SONGS_ID) navController.navigate(Routes.Liked.route)
    else if (entry.spotifyId == Api.HomeCache.EPISODES_ID) navController.navigate(Routes.Episodes.route)
    else if (entry.spotifyId == Api.HomeCache.NEW_EPISODES_ID) navController.navigate(Routes.NewEpisodes.route)
    else if (entry.isPlaylist) navController.navigate(playlistRoute(entry.spotifyId, entry.name))
    else navController.navigate(albumRoute(entry.name, entry.artists, entry.spotifyId))
}

/**
 * Grid layout of the same library content: 3 columns of square covers with the
 * title/subtitle underneath, like Spotify's "Grid" library view. Followed
 * artists render as circles under their own full-width header.
 */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun LibraryGridScreen(
    padding: PaddingValues,
    entries: List<LibraryEntry>,
    followedArtists: List<com.music.spotui.data.entity.ArtistsModel>,
    navController: NavController,
    /** The library level whose order a long press then a drag changes; null: no moving. */
    reorderLevel: String? = null,
    /** Entries at the top that never move (Liked Songs, Local Files, Downloaded). */
    pinned: Int = 0,
    /** As in [SumUpLibraryScreen]. */
    note: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    if (entries.isEmpty() && followedArtists.isEmpty() && note == null) {
        Box(modifier = Modifier.padding(20.dp, 40.dp)) { Snackbar(showMessage = stringResource(R.string.library_empty)) }
        return
    }
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    // Same re-tap shortcut as the list view: the grid animates back to its first tile.
    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.music.spotui.ui.navigation.TabReselect.library.collect {
            if (gridState.firstVisibleItemIndex != 0 || gridState.firstVisibleItemScrollOffset != 0) {
                gridState.animateScrollToItem(0)
            }
        }
    }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    // Same as the list view, in two dimensions: the tile follows the finger and takes
    // the place of the tile its centre is over.
    var rows by remember { mutableStateOf(entries.distinctBy { LibraryOrder.key(it) }) }
    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val level by androidx.compose.runtime.rememberUpdatedState(reorderLevel)
    val fixed by androidx.compose.runtime.rememberUpdatedState(pinned)
    androidx.compose.runtime.LaunchedEffect(entries) {
        if (dragKey == null) rows = entries.distinctBy { LibraryOrder.key(it) }
    }

    fun follow() {
        val key = dragKey ?: return
        val info = gridState.layoutInfo.visibleItemsInfo
        val dragged = info.firstOrNull { it.key == key } ?: return
        val cx = dragged.offset.x + dragOffset.x + dragged.size.width / 2f
        val cy = dragged.offset.y + dragOffset.y + dragged.size.height / 2f
        val target = info.firstOrNull {
            it.key != key && it.key is String &&
                cx >= it.offset.x && cx < it.offset.x + it.size.width && cy >= it.offset.y && cy < it.offset.y + it.size.height
        } ?: return
        val from = rows.indexOfFirst { LibraryOrder.key(it) == key }
        val to = rows.indexOfFirst { LibraryOrder.key(it) == target.key }
        if (from < fixed || to < fixed || from < 0 || to < 0) return
        if (gridState.firstVisibleItemIndex == from || gridState.firstVisibleItemIndex == to)
            gridState.requestScrollToItem(gridState.firstVisibleItemIndex, gridState.firstVisibleItemScrollOffset)
        rows = rows.toMutableList().apply { add(to, removeAt(from)) }
        dragOffset += androidx.compose.ui.geometry.Offset(
            (dragged.offset.x - target.offset.x).toFloat(), (dragged.offset.y - target.offset.y).toFloat())
    }

    fun finish() {
        val at = level
        if (dragKey != null && at != null) LibraryOrder.saveCustom(at, rows.drop(fixed).map { LibraryOrder.key(it) })
        dragKey = null
        dragOffset = androidx.compose.ui.geometry.Offset.Zero
    }

    androidx.compose.runtime.LaunchedEffect(dragKey) {
        if (dragKey == null) return@LaunchedEffect
        val edge = with(density) { 72.dp.toPx() }
        while (dragKey != null) {
            val info = gridState.layoutInfo
            val dragged = info.visibleItemsInfo.firstOrNull { it.key == dragKey }
            if (dragged != null) {
                val top = dragged.offset.y + dragOffset.y
                val bottom = top + dragged.size.height
                val speed = when {
                    bottom > info.viewportEndOffset - edge -> 18f
                    top < info.viewportStartOffset + edge -> -18f
                    else -> 0f
                }
                if (speed != 0f) {
                    val moved = gridState.scrollBy(speed)
                    dragOffset += androidx.compose.ui.geometry.Offset(0f, moved)
                    follow()
                }
            }
            androidx.compose.runtime.withFrameNanos { }
        }
    }

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(com.music.spotui.ui.components.windowSize().columns(3, 170.dp)),
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .background(com.music.spotui.ui.theme.PageFill),
        contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, com.music.spotui.ui.components.bottomBarsSpace()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        itemsIndexed(rows, key = { _, e -> LibraryOrder.key(e) }) { index, entry ->
            val key = LibraryOrder.key(entry)
            val dragged = dragKey == key
            val movable = reorderLevel != null && index >= pinned
            Column(
                modifier = Modifier
                    // Same modifier chain while dragging (see the list view).
                    .animateItem(fadeInSpec = null, fadeOutSpec = null,
                        placementSpec = if (dragged) null else androidx.compose.animation.core.spring(
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
                            visibilityThreshold = androidx.compose.ui.unit.IntOffset.VisibilityThreshold))
                    .zIndex(if (dragged) 1f else 0f)
                    .graphicsLayer {
                        translationX = if (dragged) dragOffset.x else 0f
                        translationY = if (dragged) dragOffset.y else 0f
                        if (dragged) { scaleX = 1.06f; scaleY = 1.06f }
                    }
                    .pressable(0.96f, onPressHint = { prefetchLibraryEntry(entry) }) { openLibraryEntry(entry, navController) }
                    .then(if (!movable) Modifier else Modifier.pointerInput(key) {
                        try { detectDragGesturesAfterLongPress(
                            onDragStart = {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                dragKey = key
                                dragOffset = androidx.compose.ui.geometry.Offset.Zero
                            },
                            onDrag = { change, amount -> change.consume(); dragOffset += amount; follow() },
                            onDragEnd = { finish() },
                            onDragCancel = { finish() },
                        ) } finally { if (dragKey == key) finish() }
                    })
            ) {
                LibraryEntryCover(entry, Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(if (entry.isPlaylist) 6.dp else 4.dp)),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = entry.name, color = AppText, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = entry.subtitle, color = AppMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (followedArtists.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(R.string.song_dna_search_chip_followed_artists),
                    color = AppText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            items(followedArtists) { artist ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.pressable(0.96f) { navController.navigate(artistRoute(artist.name, artist.id)) }
                ) {
                    GlideImage(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(CircleShape),
                        model = artist.coverUri,
                        contentScale = ContentScale.Crop,
                        contentDescription = ""
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = artist.name, color = AppText, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    Text(text = stringResource(R.string.artist_subtitle), color = AppMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                }
            }
        }
        if (note != null) item(key = "library:note", span = { GridItemSpan(maxLineSpan) }) { LibraryNote(note, onRetry) }
    }
}

/** A line under the library's rows: why a chip shows nothing, with "Try again" when it failed. */
@Composable
private fun LibraryNote(text: String, onRetry: (() -> Unit)?) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(20.dp, 24.dp),
    ) {
        Text(text = text, color = AppText, fontSize = 15.sp, textAlign = TextAlign.Center)
        if (onRetry != null) androidx.compose.material3.TextButton(onClick = onRetry) {
            Text(stringResource(R.string.home_retry), color = com.music.spotui.ui.theme.AppAccent)
        }
    }
}

@Composable
private fun LibrarySkeleton(padding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .background(com.music.spotui.ui.theme.PageFill)
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        repeat(8) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp, 6.dp)
            ) {
                Box(modifier = Modifier.size(55.dp).clip(RoundedCornerShape(4.dp)).background(tone(0xFF1E1E1E)))
                Column(modifier = Modifier.padding(start = 12.dp)) {
                    Box(modifier = Modifier.height(14.dp).width(160.dp).clip(RoundedCornerShape(3.dp)).background(tone(0xFF1E1E1E)))
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(modifier = Modifier.height(11.dp).width(90.dp).clip(RoundedCornerShape(3.dp)).background(tone(0xFF1E1E1E)))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountSheet(
    account: AccountModel,
    navController: NavController,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    com.music.spotui.ui.components.LookSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tone(0xFF1A1A1A),
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(16.dp, 4.dp, 16.dp, 16.dp)
            ) {
                Box(
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(tone(0xFF3A3A3A)),
                    contentAlignment = Alignment.Center
                ) {
                    if (account.imageUrl.isNotBlank()) AccountAvatar(account.imageUrl, 56.dp)
                    else Icon(Icons.Default.Person, contentDescription = null, tint = AppText, modifier = Modifier.size(30.dp))
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(account.name.ifBlank { stringResource(R.string.spotify_user) }, color = AppText, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (account.email.isNotBlank()) Text(account.email, color = AppMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (account.plan.isNotBlank()) Text(stringResource(R.string.spotify_plan, account.plan), color = AppAccent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
            HorizontalDivider(color = tone(0xFF2A2A2A))

            // Spotify's own account pages (plan, privacy, devices), signed in, in the app.
            val context = androidx.compose.ui.platform.LocalContext.current
            com.music.spotui.data.api.ProfileCache.id?.let { myId ->
                AccountRow(stringResource(R.string.view_profile)) {
                    onDismiss()
                    navController.navigate(com.music.spotui.ui.navigation.profileRoute(myId, account.name))
                }
            }
            AccountRow(stringResource(R.string.settings_title)) {
                onDismiss()
                navController.navigate(com.music.spotui.ui.navigation.Routes.Settings.route)
            }
            AccountRow(stringResource(R.string.account_page_title) + "  \u2197") {
                onDismiss()
                AccountBrowser.open(context, AccountBrowser.ACCOUNT_URL)
            }
            HorizontalDivider(color = tone(0xFF2A2A2A))
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AccountRow(label: String, tint: Color = AppText, onClick: () -> Unit) {
    Text(
        text = label,
        color = tint,
        fontSize = 15.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(20.dp, 16.dp)
    )
}

private fun sortLabel(sort: LibraryOrder.Sort) = when (sort) {
    LibraryOrder.Sort.CUSTOM -> R.string.your_library_sort_order_custom
    LibraryOrder.Sort.RECENTS -> R.string.library_sort_recents
    LibraryOrder.Sort.RECENTLY_ADDED -> R.string.library_sort_recently_added
    LibraryOrder.Sort.ALPHABETICAL -> R.string.your_library_sort_order_alphabetical
    LibraryOrder.Sort.CREATOR -> R.string.your_library_sort_order_creator
}

/** "Sort by": custom order (moved by hand), alphabetical or by creator. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibrarySortSheet(onDismiss: () -> Unit) {
    com.music.spotui.ui.components.LookSheet(onDismissRequest = onDismiss, containerColor = tone(0xFF282828)) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(stringResource(R.string.filter_and_sort_sort_section_title), color = AppText, fontSize = 18.sp,
                fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            for (sort in LibraryOrder.Sort.entries) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { LibraryOrder.choose(sort); onDismiss() }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    val selected = LibraryOrder.sort == sort
                    Text(stringResource(sortLabel(sort)), color = if (selected) com.music.spotui.ui.theme.AppAccent else AppText,
                        fontSize = 16.sp, modifier = Modifier.weight(1f))
                    if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = com.music.spotui.ui.theme.AppAccent, modifier = Modifier.size(20.dp))
                }
            }
            Text(stringResource(R.string.library_reorder_hint), color = AppMuted, fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            Text(stringResource(R.string.library_reorder_reset), color = AppText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth().clickable { LibraryOrder.reset(); onDismiss() }.padding(horizontal = 20.dp, vertical = 14.dp))
        }
    }
}
