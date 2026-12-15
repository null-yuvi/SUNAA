/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * ArchiveTune's library shell (commit 2973fbb, ui/screens/library/LibraryScreen.kt): the pager
 * over the tabs with the toggle pills under the bar. The seven tabs show SUNAA's own data
 * through LibraryViewModel, its rows, sheets and routes; nothing here invents a store.
 */

@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.music.spotui.ui.immersive.archivetune.library

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import app.myspoti.engine.R
import com.music.spotui.data.api.Api
import com.music.spotui.data.api.ProfileCache
import com.music.spotui.data.api.Response
import com.music.spotui.data.entity.AccountModel
import com.music.spotui.data.entity.ArtistsModel
import com.music.spotui.data.entity.LibraryEntry
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.data.local.LibraryOrder
import com.music.spotui.data.preferences.isLibraryGridView
import com.music.spotui.data.preferences.setLibraryGridView
import com.music.spotui.di.Graph
import com.music.spotui.di.SongPlayer
import com.music.spotui.ui.components.windowSize
import com.music.spotui.ui.immersive.Immersive
import com.music.spotui.ui.immersive.components.ImmersiveCover
import com.music.spotui.ui.immersive.components.ImmersiveListRow
import com.music.spotui.ui.immersive.components.ImmersiveMessageState
import com.music.spotui.ui.immersive.components.ImmersiveSearchField
import com.music.spotui.ui.immersive.components.SectionHeader
import com.music.spotui.ui.immersive.components.immersiveClickable
import com.music.spotui.ui.immersive.screens.ImmersiveAccountSheet
import com.music.spotui.ui.immersive.screens.ImmersiveLibrarySortSheet
import com.music.spotui.ui.immersive.screens.LibraryList
import com.music.spotui.ui.immersive.screens.libraryEntries
import com.music.spotui.ui.immersive.screens.libraryOrderLabel
import com.music.spotui.ui.immersive.screens.openLibraryEntry
import com.music.spotui.ui.immersive.shell.ImmersiveBarAction
import com.music.spotui.ui.immersive.shell.ImmersiveTopBar
import com.music.spotui.ui.immersive.shell.immersiveTopContentPadding
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.navigation.TabReselect
import com.music.spotui.ui.navigation.artistRoute
import com.music.spotui.ui.screens.LibraryCreateSheet
import com.music.spotui.ui.screens.LibraryItemSheet
import com.music.spotui.ui.viewmodel.LibraryViewModel
import com.music.spotui.ui.look.LibraryQuickAccessBento
import com.music.spotui.ui.look.rememberLikedCount
import com.music.spotui.ui.look.rememberMediaCacheBytes
import com.music.spotui.data.offline.OfflineStore
import kotlinx.coroutines.launch

/** ArchiveTune's tabs, in its order: Library, Playlists, Podcasts, Spotify, Songs, Artists, Albums. */
private enum class LibraryTab(@param:StringRes val label: Int) {
    LIBRARY(R.string.at_library_tab_library),
    PLAYLISTS(R.string.library_chip_playlists),
    PODCASTS(R.string.library_chip_podcasts),
    SPOTIFY(R.string.at_library_tab_spotify),
    SONGS(R.string.at_library_tab_songs),
    ARTISTS(R.string.library_chip_artists),
    ALBUMS(R.string.library_chip_albums),
}

/**
 * ArchiveTune's Library over SUNAA's data: a pager whose tabs are the pills under the bar.
 * Every tab opens the app's own screens and keeps its sheets, sorting, view mode and refresh.
 */
@Composable
fun ArchiveTuneLibraryScreen(navController: NavController) {
    val vm: LibraryViewModel = viewModel()
    val entries by vm.entries.collectAsState()
    val account by vm.account.collectAsState()
    val followedArtists by vm.followedArtists.collectAsState()
    val showsLoad by vm.followedShows.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val refreshing by vm.refreshing.collectAsState()
    LaunchedEffect(com.music.spotui.di.YtmRuntime.chosen) {
        if (!com.music.spotui.di.YtmRuntime.chosen) ProfileCache.ensure(context)
    }

    val podcastsShown = com.music.spotui.data.api.Features.PODCASTS && !com.music.spotui.di.YtmRuntime.chosen
    val tabs = remember(podcastsShown) {
        LibraryTab.entries.filter {
            when (it) {
                LibraryTab.PODCASTS -> podcastsShown
                LibraryTab.SPOTIFY -> !com.music.spotui.di.YtmRuntime.chosen
                else -> true
            }
        }
    }
    val pager = rememberPagerState { tabs.size }
    val current = tabs.getOrElse(pager.currentPage) { LibraryTab.LIBRARY }
    LaunchedEffect(current) { if (current == LibraryTab.PODCASTS) vm.loadFollowedShows() }

    var creating by remember { mutableStateOf(false) }
    var sorting by remember { mutableStateOf(false) }
    var accountOpen by remember { mutableStateOf(false) }
    var itemMenu by remember { mutableStateOf<LibraryEntry?>(null) }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var gridView by remember { mutableStateOf(isLibraryGridView(context)) }

    if (accountOpen) {
        ImmersiveAccountSheet(
            account = (account as? Response.Success)?.data ?: AccountModel(),
            navController = navController,
            onDismiss = { accountOpen = false },
        )
    }
    if (creating) {
        LibraryCreateSheet(navController, onDismiss = { creating = false }, onLibraryChanged = { vm.load() })
    }
    if (sorting) ImmersiveLibrarySortSheet(onDismiss = { sorting = false })
    itemMenu?.let { LibraryItemSheet(it, onDismiss = { itemMenu = null }, onChanged = { vm.load() }) }

    val loading = entries is Response.Loading
    val failed = entries is Response.Error
    val (allEntries, pinned) = libraryEntries(entries)
    val base = (entries as? Response.Success)?.data.orEmpty()
    // The tabs only run their filters when their inputs change.
    val playlists = remember(allEntries, query) {
        allEntries.filter {
            (it.isPlaylist || it.isFolder) && it.spotifyId != Api.HomeCache.LIKED_SONGS_ID &&
                (query.isBlank() || it.name.contains(query, ignoreCase = true))
        }
    }
    val spotify = remember(base, query) {
        base.filter { it.isPlaylist && !it.isFolder && (query.isBlank() || it.name.contains(query, ignoreCase = true)) }
    }
    val albums = remember(allEntries, query) {
        allEntries.filter {
            !it.isPlaylist && !it.isFolder && it.spotifyId != Api.HomeCache.LIKED_SONGS_ID &&
                (query.isBlank() || it.name.contains(query, ignoreCase = true))
        }
    }
    val shows = ((showsLoad as? Response.Success)?.data.orEmpty()).filter {
        query.isBlank() || it.name.contains(query, ignoreCase = true)
    }
    val artists = remember(followedArtists, query) {
        followedArtists.filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
    }

    val title = stringResource(R.string.navigationbar_musicappitems_yourlibrary_title)
    val avatar = (account as? Response.Success)?.data

    Box(Modifier.fillMaxSize().background(Immersive.PageFill)) {
        Column(Modifier.fillMaxSize().padding(top = immersiveTopContentPadding())) {
            // ArchiveTune's tab pills: one selected, the pager follows.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = Immersive.Gutter, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tabs.forEachIndexed { index, tab ->
                    FilterChip(
                        selected = index == pager.currentPage,
                        onClick = { scope.launch { pager.animateScrollToPage(index) } },
                        label = { Text(stringResource(tab.label)) },
                    )
                }
            }
            if (searchActive) {
                ImmersiveSearchField(
                    query = query,
                    onQueryChange = { query = it },
                    onSubmit = {},
                    placeholder = stringResource(R.string.library_search_text_hint),
                    modifier = Modifier.padding(horizontal = Immersive.Gutter, vertical = 4.dp),
                )
            }
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                when (tabs.getOrElse(page) { LibraryTab.LIBRARY }) {
                    LibraryTab.LIBRARY -> LibraryHomeTab(
                        entries = allEntries,
                        loading = loading,
                        failed = failed,
                        artists = artists,
                        query = query,
                        refreshing = refreshing,
                        onRefresh = { vm.refresh() },
                        navController = navController,
                        onSeeAll = { tab -> scope.launch { pager.animateScrollToPage(tabs.indexOf(tab)) } },
                    )

                    LibraryTab.PLAYLISTS -> EntryTab(
                        entries = playlists,
                        loading = loading,
                        failed = failed,
                        onRetry = { vm.load() },
                        refreshing = refreshing,
                        onRefresh = { vm.refresh() },
                        navController = navController,
                        gridView = gridView,
                        onToggleGrid = {
                            gridView = !gridView
                            setLibraryGridView(context, gridView)
                        },
                        onSort = { sorting = true },
                        onMenu = { itemMenu = it },
                        reorderLevel = if (query.isBlank()) LibraryOrder.ROOT else null,
                        pinned = pinned,
                        emptyText = stringResource(R.string.at_library_empty_playlists),
                    )

                    LibraryTab.PODCASTS -> EntryTab(
                        entries = shows,
                        loading = showsLoad is Response.Loading,
                        failed = showsLoad is Response.Error,
                        onRetry = { vm.loadFollowedShows() },
                        refreshing = refreshing,
                        onRefresh = { vm.refresh() },
                        navController = navController,
                        gridView = gridView,
                        onToggleGrid = {
                            gridView = !gridView
                            setLibraryGridView(context, gridView)
                        },
                        onSort = { sorting = true },
                        onMenu = { itemMenu = it },
                        reorderLevel = null,
                        pinned = 0,
                        emptyText = stringResource(R.string.library_podcasts_empty),
                    )

                    LibraryTab.SPOTIFY -> EntryTab(
                        entries = spotify,
                        loading = loading,
                        failed = failed,
                        onRetry = { vm.load() },
                        refreshing = refreshing,
                        onRefresh = { vm.refresh() },
                        navController = navController,
                        gridView = gridView,
                        onToggleGrid = {
                            gridView = !gridView
                            setLibraryGridView(context, gridView)
                        },
                        onSort = { sorting = true },
                        onMenu = { itemMenu = it },
                        reorderLevel = null,
                        pinned = 0,
                        emptyText = stringResource(R.string.at_library_empty_spotify),
                    )

                    LibraryTab.SONGS -> SongsTab(
                        query = query,
                        refreshing = refreshing,
                        onRefresh = { vm.refresh() },
                        active = activePage(pager.currentPage, page, tabs, LibraryTab.SONGS),
                    )

                    LibraryTab.ARTISTS -> ArtistsTab(
                        artists = artists,
                        loading = loading,
                        failed = failed,
                        onRetry = { vm.load() },
                        refreshing = refreshing,
                        onRefresh = { vm.refresh() },
                        emptyText = stringResource(R.string.at_library_empty_artists),
                        navController = navController,
                    )

                    LibraryTab.ALBUMS -> EntryTab(
                        entries = albums,
                        loading = loading,
                        failed = failed,
                        onRetry = { vm.load() },
                        refreshing = refreshing,
                        onRefresh = { vm.refresh() },
                        navController = navController,
                        gridView = gridView,
                        onToggleGrid = {
                            gridView = !gridView
                            setLibraryGridView(context, gridView)
                        },
                        onSort = { sorting = true },
                        onMenu = { itemMenu = it },
                        reorderLevel = if (query.isBlank()) LibraryOrder.ROOT else null,
                        pinned = pinned,
                        emptyText = stringResource(R.string.at_library_empty_albums),
                    )
                }
            }
        }

        ImmersiveTopBar(title, collapse = { 1f }) {
            ImmersiveBarAction(
                Icons.Rounded.Add,
                stringResource(R.string.create_playlist_content_description),
                onClick = { creating = true },
            )
            ImmersiveBarAction(
                Icons.Rounded.Search,
                stringResource(R.string.library_search_text_hint),
                onClick = {
                    searchActive = !searchActive
                    if (!searchActive) query = ""
                },
                tint = if (searchActive) Immersive.Accent else Immersive.Text,
            )
            Box(
                Modifier
                    .size(44.dp)
                    .immersiveClickable(onClick = {
                        if (com.music.spotui.di.YtmRuntime.chosen) navController.navigate(Routes.Settings.route) else accountOpen = true
                    }),
                contentAlignment = Alignment.Center,
            ) {
                AvatarDisc(
                    url = avatar?.imageUrl,
                    initial = avatar?.name?.trim()?.firstOrNull()?.uppercase() ?: "•",
                    contentDescription = stringResource(R.string.account_title),
                )
            }
        }
    }

    // Re-tap on the Library tab: back to the first tab and its top.
    LaunchedEffect(Unit) {
        TabReselect.library.collect { pager.animateScrollToPage(0) }
    }
}

/** True when the page being drawn is the selected index of [tab]. */
private fun activePage(current: Int, page: Int, tabs: List<LibraryTab>, tab: LibraryTab): Boolean =
    page == current && tabs.getOrNull(page) == tab

/** The Library tab: the pinned shortcuts, then playlists, albums and followed artists. */
@Composable
private fun LibraryHomeTab(
    entries: List<LibraryEntry>,
    loading: Boolean,
    failed: Boolean,
    artists: List<ArtistsModel>,
    query: String,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    navController: NavController,
    onSeeAll: (LibraryTab) -> Unit,
) {
    val listState = rememberLazyListState()
    val shortcuts = remember(entries) {
        entries.filter {
            it.spotifyId == Api.HomeCache.LIKED_SONGS_ID || it.spotifyId == Api.HomeCache.DOWNLOADS_ID ||
                it.spotifyId == Api.HomeCache.LOCAL_FILES_ID || it.spotifyId == com.music.spotui.radio.RadioFeaturePref.LIBRARY_ENTRY_ID
        }
    }
    val playlists = entries.filter { (it.isPlaylist || it.isFolder) && it !in shortcuts && (query.isBlank() || it.name.contains(query, true)) }
    val albums = entries.filter { !it.isPlaylist && !it.isFolder && (query.isBlank() || it.name.contains(query, true)) }
    val likedCount = rememberLikedCount()
    val cachedBytes = rememberMediaCacheBytes()
    val downloadedCount = OfflineStore.tracks.size
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 8.dp, bottom = Immersive.BottomChrome),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (loading) {
                item(key = "loading") { ImmersiveMessageState(stringResource(R.string.at_loading)) }
                return@LazyColumn
            }
            item(key = "quick-access") {
                LibraryQuickAccessBento(
                    likedCount = likedCount,
                    downloadedCount = downloadedCount,
                    cachedBytes = cachedBytes,
                    onOpenLiked = { navController.navigate(Routes.Liked.route) },
                    onOpenDownloaded = { navController.navigate(Routes.Downloads.route) },
                                        onOpenCached = { navController.navigate(Routes.Cached.route) },
                    onOpenLocal = { navController.navigate(Routes.LocalFiles.route) },
                    onOpenTop = { navController.navigate(Routes.Top.route) },
                    modifier = Modifier.padding(horizontal = Immersive.Gutter, vertical = 4.dp),
                    accent = Immersive.Accent,
                    surface = Immersive.Raised,
                    onSurface = Immersive.Text,
                    muted = Immersive.TextSecondary,
                    likedContainer = Immersive.Raised,
                )
            }
            item(key = "shortcuts") {
                SectionHeader(stringResource(R.string.at_library_quick_access))
                shortcuts.forEach { entry -> ShortcutRow(entry, navController) }
            }
            if (playlists.isNotEmpty()) {
                item(key = "playlists-header") {
                    SectionHeader(
                        stringResource(R.string.library_chip_playlists),
                        onSeeAll = { onSeeAll(LibraryTab.PLAYLISTS) },
                    )
                }
                items(playlists.take(6), key = { "pl:${LibraryOrder.key(it)}" }) { entry ->
                    ShortcutRow(entry, navController)
                }
            }
            if (albums.isNotEmpty()) {
                item(key = "albums-header") {
                    SectionHeader(
                        stringResource(R.string.library_chip_albums),
                        onSeeAll = { onSeeAll(LibraryTab.ALBUMS) },
                    )
                }
                items(albums.take(6), key = { "al:${LibraryOrder.key(it)}" }) { entry ->
                    ShortcutRow(entry, navController)
                }
            }
            if (artists.isNotEmpty()) {
                item(key = "artists-header") {
                    SectionHeader(
                        stringResource(R.string.song_dna_search_chip_followed_artists),
                        onSeeAll = { onSeeAll(LibraryTab.ARTISTS) },
                    )
                }
                items(artists.take(6), key = { "ar:${it.id.ifBlank { it.name }}" }) { artist ->
                    ArtistRow(artist, navController)
                }
            }
            if (failed) {
                item(key = "error") {
                    ImmersiveMessageState(
                        message = stringResource(R.string.library_error),
                        actionLabel = stringResource(R.string.home_retry),
                        onAction = onRefresh,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortcutRow(entry: LibraryEntry, navController: NavController) {
    ImmersiveListRow(
        title = entry.name,
        subtitle = entry.subtitle.ifBlank { null },
        imageUrl = entry.coverUri,
        round = false,
        onClick = { openLibraryEntry(entry, navController) },
    )
}

@Composable
private fun ArtistRow(artist: ArtistsModel, navController: NavController) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .immersiveClickable(onClick = { navController.navigate(artistRoute(artist.name, artist.id)) }, pressedScale = 0.98f)
            .padding(horizontal = Immersive.Gutter, vertical = 4.dp),
    ) {
        ImmersiveCover(artist.coverUri, Modifier.size(52.dp), CircleShape)
        Column(Modifier.padding(start = 14.dp)) {
            Text(artist.name, style = Immersive.Body.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(stringResource(R.string.artist_subtitle), style = Immersive.Subhead, maxLines = 1)
        }
    }
}

/** One entries tab: the shared rows (or a cover grid) with the sort and view controls. */
@Composable
private fun EntryTab(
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
    val listState = rememberLazyListState()
    val controls: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = Immersive.Gutter, vertical = 4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.immersiveClickable(onClick = onSort).padding(vertical = 6.dp),
            ) {
                Icon(Icons.Rounded.SwapVert, null, tint = Immersive.Text, modifier = Modifier.size(18.dp))
                Text(
                    stringResource(libraryOrderLabel(LibraryOrder.sort)),
                    style = Immersive.Subhead.copy(color = Immersive.Text, fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            Icon(
                painterResource(if (gridView) R.drawable.ic_view_list else R.drawable.ic_view_grid),
                contentDescription = stringResource(if (gridView) R.string.list_view else R.string.grid_view),
                tint = Immersive.Text,
                modifier = Modifier.size(32.dp).clip(CircleShape).immersiveClickable(onClick = onToggleGrid).padding(7.dp),
            )
        }
    }
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        if (gridView) {
            CoverGrid(entries, loading, failed, onRetry, navController, controls, emptyText)
        } else {
            LibraryList(
                listState = listState,
                header = controls,
                loading = loading,
                entries = entries,
                artists = emptyList(),
                loadFailed = failed,
                onRetry = onRetry,
                navController = navController,
                reorderLevel = reorderLevel,
                pinned = pinned,
                onMenu = onMenu,
                emptyText = emptyText,
                topPadding = 8.dp,
            )
        }
    }
}

/** The grid the entries tabs use: square covers with a name and a subtitle under them. */
@Composable
private fun CoverGrid(
    entries: List<LibraryEntry>,
    loading: Boolean,
    failed: Boolean,
    onRetry: () -> Unit,
    navController: NavController,
    header: @Composable () -> Unit,
    emptyText: String,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(windowSize().columns(3, 170.dp)),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Immersive.Gutter,
            end = Immersive.Gutter,
            top = 8.dp,
            bottom = Immersive.BottomChrome,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "controls", span = { GridItemSpan(maxLineSpan) }) { header() }
        if (loading) {
            item(key = "loading", span = { GridItemSpan(maxLineSpan) }) {
                ImmersiveMessageState(stringResource(R.string.at_loading))
            }
            return@LazyVerticalGrid
        }
        if (entries.isEmpty() && !failed) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                ImmersiveMessageState(emptyText)
            }
        }
        gridItems(entries, key = { LibraryOrder.key(it) }) { entry ->
            Column(
                modifier = Modifier.immersiveClickable(onClick = { openLibraryEntry(entry, navController) }, pressedScale = 0.98f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ImmersiveCover(entry.coverUri, Modifier.fillMaxWidth().height(150.dp))
                Text(entry.name, style = Immersive.Body.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(entry.subtitle, style = Immersive.Subhead, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (failed) {
            item(key = "error", span = { GridItemSpan(maxLineSpan) }) {
                ImmersiveMessageState(
                    message = stringResource(R.string.library_error),
                    actionLabel = stringResource(R.string.home_retry),
                    onAction = onRetry,
                )
            }
        }
    }
}

/** The Songs tab: the account's liked songs, as a real playable list (ArchiveTune's songs tab). */
@Composable
private fun SongsTab(
    query: String,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    active: Boolean,
) {
    val state by produceState<Pair<List<SongsModel>, Boolean>>(emptyList<SongsModel>() to false, active) {
        if (!active) return@produceState
        Graph.api.getLikedPage().collect { r ->
            if (r is Response.Success) value = r.data.tracks to r.data.complete
        }
    }
    val songs = remember(state.first, query) {
        if (query.isBlank()) state.first else state.first.filter {
            it.title.contains(query, true) || it.singer.contains(query, true)
        }
    }
    val listState = rememberLazyListState()
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 8.dp, bottom = Immersive.BottomChrome),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "stats") {
                SectionHeader(
                    stringResource(R.string.at_library_tab_songs),
                    subtitle = if (state.first.isEmpty()) "" else stringResource(R.string.at_library_songs_count, songs.size),
                )
            }
            if (songs.isEmpty() && state.first.isEmpty() && !state.second) {
                item(key = "loading") { ImmersiveMessageState(stringResource(R.string.at_loading)) }
                return@LazyColumn
            }
            if (songs.isEmpty()) {
                item(key = "empty") { ImmersiveMessageState(stringResource(R.string.at_library_empty_songs)) }
                return@LazyColumn
            }
            item(key = "controls") {
                ImmersiveListRow(
                    title = stringResource(R.string.immersive_shell_play),
                    subtitle = stringResource(R.string.collection_liked_songs_title),
                    imageUrl = null,
                    round = true,
                    onClick = {
                        songs.firstOrNull()?.let {
                            SongPlayer.playSong(it.url, contextUri = "spotify:collection:tracks", songs = songs)
                        }
                    },
                )
            }
            itemsIndexed(songs, key = { _, s -> "song:${s.url}" }) { _, song ->
                ImmersiveListRow(
                    title = song.title,
                    subtitle = song.singer,
                    imageUrl = song.coverUri,
                    round = false,
                    onClick = {
                        SongPlayer.playSong(song.url, contextUri = "spotify:collection:tracks", songs = songs)
                    },
                )
            }
        }
    }
}

/** The Artists tab: followed artists as a grid of circles (ArchiveTune's artists tab). */
@Composable
private fun ArtistsTab(
    artists: List<ArtistsModel>,
    loading: Boolean,
    failed: Boolean,
    onRetry: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    emptyText: String,
    navController: NavController,
) {
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        if (loading) {
            ImmersiveMessageState(stringResource(R.string.at_loading))
            return@PullToRefreshBox
        }
        if (failed) {
            ImmersiveMessageState(
                message = stringResource(R.string.library_error),
                actionLabel = stringResource(R.string.home_retry),
                onAction = onRetry,
            )
            return@PullToRefreshBox
        }
        if (artists.isEmpty()) {
            ImmersiveMessageState(emptyText)
            return@PullToRefreshBox
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(windowSize().columns(4, 120.dp)),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Immersive.Gutter,
                end = Immersive.Gutter,
                top = 8.dp,
                bottom = Immersive.BottomChrome,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            gridItems(artists, key = { it.id.ifBlank { it.name } }) { artist ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.immersiveClickable(
                        onClick = { navController.navigate(artistRoute(artist.name, artist.id)) },
                        pressedScale = 0.98f,
                    ),
                ) {
                    ImmersiveCover(artist.coverUri, Modifier.fillMaxWidth().height(110.dp), CircleShape)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        artist.name,
                        style = Immersive.Body.copy(fontWeight = FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** The account avatar: the app's own disc, as the Classic Library's avatar slot. */
@Composable
private fun AvatarDisc(url: String?, initial: String, contentDescription: String) {
    Box(Modifier.size(36.dp).clip(CircleShape), contentAlignment = Alignment.Center) {
        if (url.isNullOrBlank()) {
            Box(Modifier.fillMaxSize().background(Immersive.Raised), contentAlignment = Alignment.Center) {
                Text(initial, style = Immersive.Body.copy(fontWeight = FontWeight.SemiBold))
            }
        } else {
            ImmersiveCover(url, Modifier.fillMaxSize(), CircleShape, contentDescription = contentDescription)
        }
    }
}
