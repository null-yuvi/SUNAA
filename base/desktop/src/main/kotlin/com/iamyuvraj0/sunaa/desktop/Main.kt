// SUNAA desktop entry point (Windows/Linux/macOS). GPL-3.0. Based on Myspoti
// (https://github.com/kota-zo/myspoti); see the repository LICENSE and THIRD_PARTY_NOTICES.md.
// New desktop-only code: it reuses the shared :api / :api-spotify / :host-cdp parts as they
// are and changes nothing in the Android app.
package com.iamyuvraj0.sunaa.desktop

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.myspoti.api.Album
import app.myspoti.api.Artist
import app.myspoti.api.HomeFeed
import app.myspoti.api.MediaCard
import app.myspoti.api.NowPlaying
import app.myspoti.api.Playlist
import app.myspoti.api.LibraryFilter
import app.myspoti.api.LibraryItem
import app.myspoti.api.LibrarySort
import app.myspoti.api.Repeat
import app.myspoti.api.SearchResults
import app.myspoti.api.TimeRange
import app.myspoti.api.Track
import app.myspoti.api.best
import app.myspoti.spotify.SpotifyApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

internal val Bg = Color(0xFF121212)
internal val Panel = Color(0xFF1A1A1A)
internal val Panel2 = Color(0xFF232323)
internal val Accent = Color(0xFF1ED760)
internal val TextPrimary = Color(0xFFFFFFFF)
internal val TextSecondary = Color(0xFFB3B3B3)
internal val sunaaScheme = darkColorScheme(primary = Accent, background = Bg, surface = Panel)

internal enum class Tab { HOME, SEARCH, LIBRARY }

fun main() = application {
    val session = remember { DesktopSession() }
    LaunchedEffect(Unit) { session.start() }
    val stage by session.stage.collectAsState()
    val error by session.error.collectAsState()
    val api by session.api.collectAsState()

    MaterialTheme(colorScheme = sunaaScheme) {
        Window(
            onCloseRequest = {
                session.close()
                exitApplication()
            },
            title = "SUNAA",
            state = rememberWindowState(width = 1280.dp, height = 860.dp),
        ) {
            Box(Modifier.fillMaxSize().background(Bg)) {
                when {
                    stage == SessionStage.FAILED -> ErrorScreen(error ?: "Unknown error") { session.retry() }
                    stage == SessionStage.READY && api != null -> AppRoot(api!!)
                    else -> SplashScreen(note = when (stage) {
                        SessionStage.STARTING_CHROME -> "Starting Chrome…"
                        SessionStage.WAITING_SIGN_IN -> "Waiting for the Web Player…\nSign in inside the Chrome window that opened."
                        SessionStage.CONNECTING -> "Connecting…"
                        else -> "Loading…"
                    })
                }
            }
        }
    }
}

@Composable
private fun SplashScreen(note: String) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("SUNAA", color = TextPrimary, fontSize = 28.sp)
        Spacer(Modifier.height(12.dp))
        Text(note, color = TextSecondary, fontSize = 14.sp)
    }
}

@Composable
private fun ErrorScreen(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("SUNAA could not start", color = TextPrimary, fontSize = 20.sp)
        Spacer(Modifier.height(12.dp))
        Text(message, color = TextSecondary, fontSize = 14.sp)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRetry) { Text("Try again") }
    }
}

@Composable
internal fun AppRoot(api: SpotifyApi) {
    var tab by remember { mutableStateOf(Tab.HOME) }
    var route by remember { mutableStateOf<DesktopRoute>(DesktopRoute.Home) }
    var backStack by remember { mutableStateOf<List<DesktopRoute>>(emptyList()) }
    fun open(r: DesktopRoute) {
        backStack = backStack + route
        route = r
        tab = when (r) {
            DesktopRoute.Home -> Tab.HOME
            DesktopRoute.Search -> Tab.SEARCH
            DesktopRoute.Library, DesktopRoute.Liked -> Tab.LIBRARY
            else -> tab
        }
    }
    fun back() {
        val prev = backStack.lastOrNull() ?: DesktopRoute.Home
        backStack = backStack.dropLast(1)
        route = prev
    }
    fun openLyricsFor(track: Track) = open(DesktopRoute.LyricsDetail(track.uri, track.name, track.artists.joinToString(", ") { it.name }))
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.weight(1f).fillMaxWidth()) {
            SideNav(tab, route, { picked ->
                tab = picked
                when (picked) {
                    Tab.HOME -> open(DesktopRoute.Home)
                    Tab.SEARCH -> open(DesktopRoute.Search)
                    Tab.LIBRARY -> open(DesktopRoute.Library)
                }
            }, { r -> open(r) })
            Box(Modifier.weight(1f).fillMaxHeight()) {
                when (val r = route) {
                    DesktopRoute.Home -> HomeScreen(api, onOpen = { open(it) }, onOpenLyrics = { openLyricsFor(it) })
                    DesktopRoute.Search -> SearchScreen(api, onOpen = { open(it) }, onOpenLyrics = { openLyricsFor(it) })
                    DesktopRoute.Library -> LibraryScreen(api, onOpen = { open(it) }, onOpenLyrics = { openLyricsFor(it) }, onOpenLiked = { open(DesktopRoute.Liked) })
                    DesktopRoute.Liked -> LikedScreen(api, back = { back() }, onOpenLyrics = { openLyricsFor(it) })
                    DesktopRoute.Recents -> RecentsScreen(api, back = { back() }, onOpen = { open(it) })
                    DesktopRoute.Profile -> ProfileScreen(api, back = { back() }, onOpen = { open(it) })
                    is DesktopRoute.AlbumDetail -> AlbumScreen(api, r.uri, onBack = { back() }, onOpenLyrics = { openLyricsFor(it) })
                    is DesktopRoute.TrackList -> PlaylistScreen(api, r.uri, r.title, onBack = { back() }, onOpenLyrics = { openLyricsFor(it) }, onOpenTrackList = { u, t -> open(routeFor(u, t)) })
                    is DesktopRoute.ArtistDetail -> ArtistScreen(api, r.uri, onBack = { back() }, onOpen = { open(it) }, onOpenLyrics = { openLyricsFor(it) })
                    is DesktopRoute.ShowDetail -> ShowScreen(api, r.uri, onBack = { back() })
                    is DesktopRoute.AudiobookDetail -> AudiobookScreen(api, r.uri, onBack = { back() })
                    is DesktopRoute.UserDetail -> UserScreen(api, r.uri, onBack = { back() }, onOpen = { open(it) })
                    is DesktopRoute.LyricsDetail -> LyricsScreen(api, r.trackUri, r.title, r.artist, onBack = { back() })
                }
            }
        }
        PlayerBar(api, onOpenLyrics = { t ->
            open(DesktopRoute.LyricsDetail(t.uri, t.name, t.artists.joinToString(", ") { it.name }))
        })
    }
}

@Composable
internal fun SideNav(tab: Tab, route: DesktopRoute, onPick: (Tab) -> Unit, onOpenRoute: (DesktopRoute) -> Unit = {}) {
    Column(
        Modifier.width(220.dp).fillMaxHeight().background(Panel).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("SUNAA", color = Accent, fontSize = 20.sp)
        NavItem("Home", tab == Tab.HOME && route is DesktopRoute.Home) { onPick(Tab.HOME) }
        NavItem("Search", tab == Tab.SEARCH && route is DesktopRoute.Search) { onPick(Tab.SEARCH) }
        NavItem("Your Library", tab == Tab.LIBRARY) { onPick(Tab.LIBRARY) }
        Spacer(Modifier.height(8.dp))
        NavItem("Liked Songs", route is DesktopRoute.Liked) { onOpenRoute(DesktopRoute.Liked) }
        NavItem("Recently played", route is DesktopRoute.Recents) { onOpenRoute(DesktopRoute.Recents) }
        NavItem("My profile", route is DesktopRoute.Profile) { onOpenRoute(DesktopRoute.Profile) }
    }
}

@Composable
private fun NavItem(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .background(if (selected) Panel2 else Color.Transparent)
            .border(0.dp, Color.Transparent, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(label, color = if (selected) TextPrimary else TextSecondary, fontSize = 15.sp)
    }
}

@Composable
private fun HomeScreen(api: SpotifyApi, onOpen: (DesktopRoute) -> Unit, onOpenLyrics: (Track) -> Unit) {
    var feed by remember { mutableStateOf<HomeFeed?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(api) {
        try {
            feed = api.home.feed()
        } catch (e: Exception) {
            loadError = e.message ?: "Could not load Home"
        }
    }
    val scope = rememberCoroutineScope()

    fun playCard(card: MediaCard) {
        scope.launch {
            runCatching {
                when (card.kind.name) {
                    "TRACK" -> api.player.play(card.uri)
                    else -> api.player.play(card.uri)
                }
            }
        }
    }

    fun openCard(card: MediaCard) {
        onOpen(routeFor(card.uri, card.title))
    }

    when {
        loadError != null -> MessageBox(loadError!!)
        feed == null -> MessageBox("Loading Home…")
        else -> {
            val f = feed!!
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
                Text(f.greeting, color = TextPrimary, fontSize = 26.sp)
                f.shelves.forEach { shelf ->
                    if (shelf.title != null) {
                        Spacer(Modifier.height(24.dp))
                        Text(shelf.title!!, color = TextPrimary, fontSize = 20.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        shelf.items.forEach { card -> MediaCardTile(card) { openCard(card) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaCardTile(card: MediaCard, onClick: () -> Unit) {
    Column(
        Modifier.width(150.dp).clip(RoundedCornerShape(10.dp)).background(Panel)
            .clickable { onClick() }.padding(12.dp),
    ) {
        CardImage(card.images.best(300)?.url, Modifier.fillMaxWidth().height(126.dp).clip(RoundedCornerShape(8.dp)))
        Spacer(Modifier.height(8.dp))
        Text(card.title, color = TextPrimary, fontSize = 14.sp, maxLines = 2)
        card.subtitle?.let {
            Spacer(Modifier.height(2.dp))
            Text(it, color = TextSecondary, fontSize = 12.sp, maxLines = 1)
        }
    }
}

@Composable
private fun SearchScreen(api: SpotifyApi, onOpen: (DesktopRoute) -> Unit, onOpenLyrics: (Track) -> Unit) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<SearchResults?>(null) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun runSearch() {
        val q = query.trim()
        if (q.isEmpty()) { results = null; return }
        loading = true
        scope.launch {
            results = runCatching { api.search.all(q, limit = 20) }.getOrNull()
            loading = false
        }
    }

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // A text field whose placeholder shows until the user types. Enter runs the search too.
            var text by remember { mutableStateOf(query) }
            androidx.compose.foundation.layout.Box(
                Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(Panel2)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
            ) {
                if (text.isEmpty()) Text("What do you want to listen to?", color = TextSecondary, fontSize = 15.sp)
                BasicTextField(
                    value = text,
                    onValueChange = { text = it; query = it; if (it.isBlank()) results = null },
                    textStyle = androidx.compose.ui.text.TextStyle(color = TextPrimary, fontSize = 15.sp),
                    cursorBrush = SolidColor(Accent),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { runSearch() }),
                )
            }
            Spacer(Modifier.width(12.dp))
            Button(onClick = { runSearch() }) { Text("Search") }
        }
        Spacer(Modifier.height(16.dp))
        when {
            loading -> MessageBox("Searching…")
            query.isNotBlank() && results == null -> MessageBox("No results, or search failed.")
            results != null -> {
                val r = results!!
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (r.tracks.items.isNotEmpty()) {
                        item { SectionTitle("Songs") }
                        items(r.tracks.items) { track ->
                            TrackRow(track) { scope.launch { runCatching { api.player.play(track.uri) } } }
                        }
                    }
                    if (r.albums.items.isNotEmpty()) {
                        item { SectionTitle("Albums") }
                        items(r.albums.items) { album ->
                            AlbumRow(album) { onOpen(DesktopRoute.AlbumDetail(album.uri)) }
                        }
                    }
                    if (r.playlists.items.isNotEmpty()) {
                        item { SectionTitle("Playlists") }
                        items(r.playlists.items) { playlist ->
                            PlaylistRow(playlist) { onOpen(routeFor(playlist.uri, playlist.name)) }
                        }
                    }
                    if (r.artists.items.isNotEmpty()) {
                        item { SectionTitle("Artists") }
                        items(r.artists.items) { artist ->
                            ArtistRow(artist) { onOpen(DesktopRoute.ArtistDetail(artist.uri)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(text, color = TextPrimary, fontSize = 18.sp, modifier = Modifier.padding(vertical = 10.dp))
}

@Composable
private fun LibraryScreen(api: SpotifyApi, onOpen: (DesktopRoute) -> Unit, onOpenLyrics: (Track) -> Unit, onOpenLiked: () -> Unit) {
    var items by remember { mutableStateOf<List<LibraryItem>?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var filter by remember { mutableStateOf<LibraryFilter>(LibraryFilter.ALL) }
    var newPlaylist by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    suspend fun load() {
        try {
            items = api.library.items(filter = filter, limit = 100).items
            loadError = null
        } catch (e: Exception) {
            loadError = e.message ?: "Could not load your library"
        }
    }
    LaunchedEffect(api, filter) { load() }

    val list = items
    when {
        loadError != null -> MessageBox(loadError!!)
        list == null -> MessageBox("Loading your library…")
        else -> LazyColumn(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            item { Text("Your Library", color = TextPrimary, fontSize = 24.sp); Spacer(Modifier.height(12.dp)) }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LibraryFilter.entries.forEach { f ->
                        val selected = f == filter
                        Box(Modifier.clip(RoundedCornerShape(16.dp)).background(if (selected) Accent else Panel2).clickable {
                            filter = f
                        }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                            Text(f.name.lowercase().replaceFirstChar { it.titlecase() }, color = if (selected) Color.Black else TextPrimary, fontSize = 13.sp)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onOpenLiked) { Text("Liked Songs", color = Accent, fontSize = 15.sp) }
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Panel2).padding(horizontal = 12.dp, vertical = 8.dp)) {
                        if (newPlaylist.isEmpty()) Text("New playlist name", color = TextSecondary, fontSize = 13.sp)
                        BasicTextField(newPlaylist, { newPlaylist = it }, textStyle = androidx.compose.ui.text.TextStyle(color = TextPrimary, fontSize = 13.sp), singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        val name = newPlaylist.trim()
                        if (name.isNotEmpty()) scope.launch {
                            runCatching { api.playlists.create(name); newPlaylist = ""; load() }
                        }
                    }) { Text("Create") }
                }
                Spacer(Modifier.height(12.dp))
            }
            items(list) { item ->
                LibraryRow(item) { onOpen(routeFor(item.uri, item.name)) }
            }
        }
    }
}

@Composable
private fun LibraryRow(item: LibraryItem, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onClick() }.padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CardImage(item.images.best(200)?.url, Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)))
        Spacer(Modifier.width(14.dp))
        Column {
            Text(item.name, color = TextPrimary, fontSize = 15.sp, maxLines = 1)
            Text(item.kind.name.lowercase(), color = TextSecondary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun TrackRow(track: Track, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onClick() }.padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CardImage(track.album?.images?.best(200)?.url, Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(track.name, color = TextPrimary, fontSize = 15.sp, maxLines = 1)
            Text(track.artists.joinToString(", ") { it.name }, color = TextSecondary, fontSize = 12.sp, maxLines = 1)
        }
        Text(formatMs(track.durationMs), color = TextSecondary, fontSize = 12.sp)
    }
}

@Composable
private fun AlbumRow(album: Album, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onClick() }.padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CardImage(album.images.best(200)?.url, Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)))
        Spacer(Modifier.width(14.dp))
        Column {
            Text(album.name, color = TextPrimary, fontSize = 15.sp, maxLines = 1)
            Text(album.artists.joinToString(", ") { it.name }, color = TextSecondary, fontSize = 12.sp, maxLines = 1)
        }
    }
}

@Composable
private fun PlaylistRow(playlist: Playlist, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onClick() }.padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CardImage(playlist.images.best(200)?.url, Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)))
        Spacer(Modifier.width(14.dp))
        Column {
            Text(playlist.name, color = TextPrimary, fontSize = 15.sp, maxLines = 1)
            Text("Playlist", color = TextSecondary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ArtistRow(artist: Artist, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onClick() }.padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CardImage(artist.images.best(200)?.url, Modifier.size(48.dp).clip(CircleShape))
        Spacer(Modifier.width(14.dp))
        Text(artist.name, color = TextPrimary, fontSize = 15.sp, maxLines = 1)
    }
}

@Composable
private fun PlayerBar(api: SpotifyApi, onOpenLyrics: (Track) -> Unit) {
    val state by api.player.state.collectAsState()
    val queue by api.player.queue.collectAsState()
    val scope = rememberCoroutineScope()
    var showQueue by remember { mutableStateOf(false) }
    var showDevices by remember { mutableStateOf(false) }
    var volume by remember { mutableStateOf<Double?>(null) }
    var likedCurrent by remember { mutableStateOf(false) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state?.isPaused, state?.item?.uri) {
        while (state != null && !state!!.isPaused && state!!.item != null) { nowMs = System.currentTimeMillis(); delay(500) }
    }
    LaunchedEffect(state?.item?.uri) {
        val uri = state?.item?.uri
        likedCurrent = if (uri.isNullOrBlank()) false else runCatching { api.library.contains(listOf(uri)).firstOrNull() == true }.getOrDefault(false)
        volume = runCatching { api.player.volume() }.getOrNull()
    }

    Column(Modifier.fillMaxWidth().background(Panel).padding(horizontal = 16.dp, vertical = 10.dp)) {
        val st = state
        Row(verticalAlignment = Alignment.CenterVertically) {
            val item: NowPlaying? = st?.item
            CardImage(item?.imageUrl, Modifier.size(52.dp).clip(RoundedCornerShape(6.dp)))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item?.name ?: "Nothing playing", color = TextPrimary, fontSize = 14.sp, maxLines = 1)
                Text(item?.artists?.joinToString(", ") { it.name } ?: "Pick a song to start", color = TextSecondary, fontSize = 12.sp, maxLines = 1)
            }
            CtrlButton(if (st?.isPaused != false) "▶" else "❚❚") {
                scope.launch {
                    runCatching {
                        if (st == null || st.isPaused) api.player.resume() else api.player.pause()
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            CtrlButton("⏮") { scope.launch { runCatching { api.player.previous() } } }
            Spacer(Modifier.width(8.dp))
            CtrlButton("⏭") { scope.launch { runCatching { api.player.next() } } }
            Spacer(Modifier.width(16.dp))
            // Working shuffle toggle (was a label before).
            TextButtonSmall(if (st?.shuffle == true) "Shuffle on" else "Shuffle") {
                scope.launch { runCatching { api.player.setShuffle(st?.shuffle != true) } }
            }
            val playingItem = item
            if (playingItem != null) {
                TextButtonSmall(if (likedCurrent) "♥" else "♡") {
                    val uri = playingItem.uri
                    likedCurrent = !likedCurrent
                    scope.launch { runCatching { if (likedCurrent) api.library.add(listOf(uri)) else api.library.remove(listOf(uri)) } }
                }
                TextButtonSmall("Lyrics") {
                    onOpenLyrics(Track(playingItem.uri, playingItem.name, playingItem.durationMs, playingItem.artists, album = playingItem.album))
                }
            }
            TextButtonSmall("Queue") { showQueue = !showQueue }
            TextButtonSmall("Devices") { showDevices = !showDevices }
            volume?.let { v ->
                Slider(value = v.toFloat().coerceIn(0f, 1f), onValueChange = { nv ->
                    scope.launch { runCatching { api.player.setVolume(nv.toDouble()) } }
                }, modifier = Modifier.width(120.dp))
            }
        }
        if (showQueue) {
            val q = queue
            Spacer(Modifier.height(6.dp))
            Column(Modifier.fillMaxWidth().heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                Text("Queue", color = TextPrimary, fontSize = 14.sp)
                q?.queued.orEmpty().forEach { np ->
                    Row(Modifier.fillMaxWidth().clickable { scope.launch { runCatching { api.player.skipTo(np) } } }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(np.name, color = TextPrimary, fontSize = 13.sp, maxLines = 1)
                            Text(np.artists.joinToString(", ") { it.name }, color = TextSecondary, fontSize = 11.sp, maxLines = 1)
                        }
                        TextButton(onClick = { scope.launch { runCatching { api.player.skipTo(np) } } }) { Text("Play", color = Accent, fontSize = 12.sp) }
                    }
                }
                q?.nextUp.orEmpty().forEach { np ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(np.name, color = TextSecondary, fontSize = 13.sp, maxLines = 1)
                            Text("Next up · ${np.artists.joinToString(", ") { it.name }}", color = TextSecondary, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
        if (showDevices) {
            DevicesPanel(api) { showDevices = false }
        }
        val current = st?.takeIf { it.item != null }
        if (current != null) {
            val item = current.item!!
            val duration = item.durationMs.coerceAtLeast(1)
            val pos = current.positionAt(nowMs).coerceIn(0, duration)
            var dragging by remember(item.uri) { mutableStateOf<Float?>(null) }
            val shown = dragging ?: (pos.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatMs((shown * duration).toLong()), color = TextSecondary, fontSize = 11.sp)
                Slider(
                    value = shown,
                    onValueChange = { dragging = it.coerceIn(0f, 1f) },
                    onValueChangeFinished = {
                        dragging?.let { frac ->
                            scope.launch { runCatching { api.player.seek((frac * duration).toLong()) } }
                            dragging = null
                        }
                    },
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                )
                Text(formatMs(duration), color = TextSecondary, fontSize = 11.sp)
            }
            Row {
                TextButtonSmall("-10s") { scope.launch { runCatching { api.player.seek((pos - 10_000).coerceAtLeast(0)) } } }
                TextButtonSmall("+10s") { scope.launch { runCatching { api.player.seek((pos + 10_000).coerceAtMost(duration)) } } }
                TextButtonSmall(if (current.repeat == Repeat.TRACK) "Repeat: track" else if (current.repeat == Repeat.CONTEXT) "Repeat: all" else "Repeat: off") {
                    scope.launch {
                        runCatching {
                            api.player.setRepeat(
                                when (current.repeat) {
                                    Repeat.OFF -> Repeat.CONTEXT
                                    Repeat.CONTEXT -> Repeat.TRACK
                                    Repeat.TRACK -> Repeat.OFF
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CtrlButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(Accent).clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.Black, fontSize = 16.sp)
    }
}

@Composable
private fun TextButtonSmall(label: String, onClick: () -> Unit) {
    Box(Modifier.padding(horizontal = 6.dp).clip(RoundedCornerShape(6.dp)).clickable { onClick() }.padding(horizontal = 8.dp, vertical = 4.dp)) {
        Text(label, color = TextSecondary, fontSize = 12.sp)
    }
}

@Composable
internal fun MessageBox(text: String) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, color = TextSecondary, fontSize = 15.sp)
    }
}

@Composable
internal fun CardImage(url: String?, modifier: Modifier = Modifier) {
    var bitmap by remember(url) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(url) {
        if (url.isNullOrBlank()) return@LaunchedEffect
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val bytes = URL(url).openStream().use { it.readBytes() }
                awtBytesToImage(bytes)
            }.getOrNull()
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(bmp, contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
    } else {
        Box(modifier.background(Panel2))
    }
}

// Compose Desktop (Skia): ImageIO gives an AWT image, org.jetbrains.skia.Image.makeFromEncoded
// turns its PNG/JPEG bytes into a bitmap the UI can draw. We keep the encoded bytes path:
// decode once here from the raw URL bytes so no AWT copy is needed.
private fun awtBytesToImage(bytes: ByteArray): ImageBitmap? =
    org.jetbrains.skia.Image.makeFromEncoded(bytes).toComposeImageBitmap()

internal fun formatMs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0) / 1000).toInt()
    val m = totalSec / 60
    val s = totalSec % 60
    return "%d:%02d".format(m, s)
}
