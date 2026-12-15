// SUNAA desktop detail screens (Windows/Linux/macOS). GPL-3.0. Based on Myspoti.
// These screens sit over the same shared :api surface the Android app uses: catalog
// (album/artist/track), playlists, podcasts, users and extras (lyrics/canvas/credits/radio).
package com.iamyuvraj0.sunaa.desktop

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.myspoti.api.Album
import app.myspoti.api.Artist
import app.myspoti.api.ArtistPage
import app.myspoti.api.Audiobook
import app.myspoti.api.Episode
import app.myspoti.api.Lyrics
import app.myspoti.api.Playlist
import app.myspoti.api.Show
import app.myspoti.api.TimeRange
import app.myspoti.api.TopContent
import app.myspoti.api.Track
import app.myspoti.api.TrackExtras
import app.myspoti.api.Uri
import app.myspoti.api.UserProfile
import app.myspoti.api.best
import app.myspoti.spotify.SpotifyApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

/** Where the desktop window is: a tab, or a detail page opened on top of it. */
sealed interface DesktopRoute {
    data object Home : DesktopRoute
    data object Search : DesktopRoute
    data object Library : DesktopRoute
    data object Liked : DesktopRoute
    data object Recents : DesktopRoute
    data object Profile : DesktopRoute
    data class TrackList(val uri: Uri, val title: String, val subtitle: String? = null) : DesktopRoute
    data class AlbumDetail(val uri: Uri) : DesktopRoute
    data class ArtistDetail(val uri: Uri) : DesktopRoute
    data class ShowDetail(val uri: Uri) : DesktopRoute
    data class AudiobookDetail(val uri: Uri) : DesktopRoute
    data class UserDetail(val uri: Uri) : DesktopRoute
    data class LyricsDetail(val trackUri: Uri, val title: String, val artist: String) : DesktopRoute
}

internal fun kindOf(uri: Uri): String = when {
    uri.startsWith("spotify:album:") -> "Album"
    uri.startsWith("spotify:artist:") -> "Artist"
    uri.startsWith("spotify:playlist:") -> "Playlist"
    uri.startsWith("spotify:show:") -> "Podcast"
    uri.startsWith("spotify:audiobook:") -> "Audiobook"
    uri.startsWith("spotify:user:") -> "Profile"
    uri.startsWith("spotify:track:") -> "Song"
    else -> "Open"
}

/** A playable context opened from a card/row: the right detail screen for its kind. */
fun routeFor(uri: Uri, title: String): DesktopRoute = when {
    uri.startsWith("spotify:album:") -> DesktopRoute.AlbumDetail(uri)
    uri.startsWith("spotify:artist:") -> DesktopRoute.ArtistDetail(uri)
    uri.startsWith("spotify:show:") -> DesktopRoute.ShowDetail(uri)
    uri.startsWith("spotify:audiobook:") -> DesktopRoute.AudiobookDetail(uri)
    uri.startsWith("spotify:user:") -> DesktopRoute.UserDetail(uri)
    else -> DesktopRoute.TrackList(uri, title)
}

@Composable
internal fun BackHead(title: String, subtitle: String?, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Back", color = TextSecondary) }
            Spacer(Modifier.weight(1f))
            actions()
        }
        Text(title, color = TextPrimary, fontSize = 26.sp)
        subtitle?.let { Text(it, color = TextSecondary, fontSize = 14.sp) }
    }
}

@Composable
internal fun DesktopImage(url: String?, modifier: Modifier = Modifier) {
    var bitmap by remember(url) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(url) {
        if (url.isNullOrBlank()) return@LaunchedEffect
        bitmap = withContext(Dispatchers.IO) {
            runCatching { org.jetbrains.skia.Image.makeFromEncoded(URL(url).openStream().use { it.readBytes() }).toComposeImageBitmap() }.getOrNull()
        }
    }
    val bmp = bitmap
    if (bmp != null) Image(bmp, null, modifier, contentScale = ContentScale.Crop)
    else Box(modifier.background(Panel2))
}

/** A track row: plays the row in its context; like/radio/lyrics/queue via the small buttons. */
@Composable
internal fun TrackRowFull(
    track: Track,
    contextUri: Uri,
    index: Int,
    liked: Boolean,
    onToggleLike: (Boolean) -> Unit,
    onOpenLyrics: () -> Unit,
    onPlay: (Int) -> Unit,
    onQueue: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onPlay(index) }.padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DesktopImage(track.album?.images?.best(200)?.url, Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(track.name, color = TextPrimary, fontSize = 15.sp, maxLines = 1)
            Text(track.artists.joinToString(", ") { it.name }, color = TextSecondary, fontSize = 12.sp, maxLines = 1)
        }
        TextButton(onClick = { onToggleLike(!liked) }) {
            Text(if (liked) "♥ Liked" else "♡ Like", color = if (liked) Accent else TextSecondary, fontSize = 12.sp)
        }
        TextButton(onClick = onOpenLyrics) { Text("Lyrics", color = TextSecondary, fontSize = 12.sp) }
        TextButton(onClick = onQueue) { Text("+ Queue", color = TextSecondary, fontSize = 12.sp) }
        Text(formatMs(track.durationMs), color = TextSecondary, fontSize = 12.sp)
    }
}

@Composable
internal fun AlbumScreen(api: SpotifyApi, uri: Uri, onBack: () -> Unit, onOpenLyrics: (Track) -> Unit) {
    val scope = rememberCoroutineScope()
    var album by remember(uri) { mutableStateOf<Album?>(null) }
    var tracks by remember(uri) { mutableStateOf<List<Track>?>(null) }
    var error by remember(uri) { mutableStateOf<String?>(null) }
    var liked by remember(uri) { mutableStateOf<Set<Uri>>(emptySet()) }
    var saved by remember(uri) { mutableStateOf(false) }
    LaunchedEffect(uri) {
        runCatching {
            album = api.catalog.album(uri)
            val page = api.catalog.albumTracks(uri, limit = 200)
            tracks = page.items
            saved = runCatching { api.library.contains(listOf(uri)).firstOrNull() == true }.getOrDefault(false)
            val got = runCatching { api.library.contains(page.items.map { it.uri }) }.getOrNull()
            if (got != null) liked = page.items.filterIndexed { i, _ -> got.getOrNull(i) == true }.map { it.uri }.toSet()
        }.onFailure { error = it.message ?: "Could not load this album" }
    }
    val a = album
    when {
        error != null -> MessageBox(error!!)
        a == null || tracks == null -> MessageBox("Loading…")
        else -> LazyColumn(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            item {
                BackHead(a.name, "${a.type} · ${a.releaseDate ?: ""} · ${a.artists.joinToString(", ") { it.name }}", onBack) {
                    TextButton(onClick = {
                        scope.launch {
                            saved = !saved
                            runCatching { if (saved) api.library.add(listOf(uri)) else api.library.remove(listOf(uri)) }
                        }
                    }) { Text(if (saved) "Saved ✓" else "Save album", color = if (saved) Accent else TextSecondary) }
                    TextButton(onClick = { scope.launch { runCatching { api.player.play(uri) } } }) { Text("Play", color = Accent) }
                }
                DesktopImage(a.images.best(600)?.url, Modifier.size(220.dp).clip(RoundedCornerShape(12.dp)))
                Spacer(Modifier.height(16.dp))
                a.label?.let { Text(it, color = TextSecondary, fontSize = 12.sp) }
            }
            items(tracks!!) { track ->
                val index = tracks!!.indexOf(track)
                TrackRowFull(track, uri, index, track.uri in liked,
                    onToggleLike = { on ->
                        liked = if (on) liked + track.uri else liked - track.uri
                        scope.launch { runCatching { if (on) api.library.add(listOf(track.uri)) else api.library.remove(listOf(track.uri)) } }
                    },
                    onOpenLyrics = { onOpenLyrics(track) },
                    onPlay = { i -> scope.launch { runCatching { api.player.play(uri, index = i) } } },
                    onQueue = { scope.launch { runCatching { api.player.addToQueue(listOf(track.uri)) } } },
                )
            }
        }
    }
}

@Composable
internal fun PlaylistScreen(
    api: SpotifyApi, uri: Uri, title: String, onBack: () -> Unit,
    onOpenLyrics: (Track) -> Unit, onOpenTrackList: (Uri, String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var playlist by remember(uri) { mutableStateOf<Playlist?>(null) }
    var tracks by remember(uri) { mutableStateOf<List<Track>?>(null) }
    var error by remember(uri) { mutableStateOf<String?>(null) }
    var liked by remember(uri) { mutableStateOf<Set<Uri>>(emptySet()) }
    var saved by remember(uri) { mutableStateOf(false) }
    var newName by remember(uri) { mutableStateOf("") }
    var showRename by remember(uri) { mutableStateOf(false) }

    suspend fun load() {
        playlist = api.playlists.playlist(uri)
        val page = api.playlists.tracks(uri, limit = 200)
        tracks = page.items
        saved = runCatching { api.library.contains(listOf(uri)).firstOrNull() == true }.getOrDefault(false)
        val got = runCatching { api.library.contains(page.items.map { it.uri }) }.getOrNull()
        if (got != null) liked = page.items.filterIndexed { i, _ -> got.getOrNull(i) == true }.map { it.uri }.toSet()
    }
    LaunchedEffect(uri) { runCatching { load() }.onFailure { error = it.message ?: "Could not load this playlist" } }

    val p = playlist
    when {
        error != null -> MessageBox(error!!)
        p == null || tracks == null -> MessageBox("Loading…")
        else -> LazyColumn(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            item {
                BackHead(p.name.ifBlank { title }, "${p.trackCount} songs${p.owner?.let { " · $it" } ?: ""}${p.description?.let { "\n$it" } ?: ""}", onBack) {
                    TextButton(onClick = {
                        scope.launch {
                            saved = !saved
                            runCatching { if (saved) api.library.add(listOf(uri)) else api.library.remove(listOf(uri)) }
                        }
                    }) { Text(if (saved) "In library ✓" else "Add to library", color = if (saved) Accent else TextSecondary) }
                    TextButton(onClick = { scope.launch { runCatching { api.player.play(uri) } } }) { Text("Play", color = Accent) }
                    if (p.editable) TextButton(onClick = { showRename = !showRename }) { Text("Rename", color = TextSecondary) }
                }
                if (showRename) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.foundation.text.BasicTextField(
                            value = newName, onValueChange = { newName = it },
                            textStyle = androidx.compose.ui.text.TextStyle(color = TextPrimary, fontSize = 14.sp),
                            modifier = Modifier.weight(1f).background(Panel2, RoundedCornerShape(8.dp)).padding(10.dp),
                        )
                        TextButton(onClick = {
                            scope.launch {
                                runCatching { api.playlists.rename(uri, newName.trim()); load() }
                                showRename = false
                            }
                        }) { Text("Save", color = Accent) }
                    }
                }
                DesktopImage(p.images.best(600)?.url, Modifier.size(220.dp).clip(RoundedCornerShape(12.dp)))
                Spacer(Modifier.height(16.dp))
            }
            items(tracks!!) { track ->
                val index = tracks!!.indexOf(track)
                Column {
                    TrackRowFull(track, uri, index, track.uri in liked,
                        onToggleLike = { on ->
                            liked = if (on) liked + track.uri else liked - track.uri
                            scope.launch { runCatching { if (on) api.library.add(listOf(track.uri)) else api.library.remove(listOf(track.uri)) } }
                        },
                        onOpenLyrics = { onOpenLyrics(track) },
                        onPlay = { i -> scope.launch { runCatching { api.player.play(uri, index = i) } } },
                        onQueue = { scope.launch { runCatching { api.player.addToQueue(listOf(track.uri)) } } },
                    )
                    if (p.editable && track.uid != null) {
                        TextButton(onClick = {
                            scope.launch { runCatching { api.playlists.removeTracks(uri, listOf(track.uid!!)); load() } }
                        }) { Text("Remove from playlist", color = TextSecondary, fontSize = 11.sp) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ArtistScreen(api: SpotifyApi, uri: Uri, onBack: () -> Unit, onOpen: (DesktopRoute) -> Unit, onOpenLyrics: (Track) -> Unit) {
    val scope = rememberCoroutineScope()
    var page by remember(uri) { mutableStateOf<ArtistPage?>(null) }
    var error by remember(uri) { mutableStateOf<String?>(null) }
    var following by remember(uri) { mutableStateOf(false) }
    LaunchedEffect(uri) {
        runCatching {
            page = api.catalog.artistPage(uri)
            following = runCatching { api.users.isFollowing(listOf(uri)).firstOrNull() == true }.getOrDefault(false)
        }.onFailure { error = it.message ?: "Could not load this artist" }
    }
    val pg = page
    when {
        error != null -> MessageBox(error!!)
        pg == null -> MessageBox("Loading…")
        else -> LazyColumn(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            item {
                BackHead(pg.artist.name, pg.biography ?: "", onBack) {
                    TextButton(onClick = {
                        scope.launch {
                            following = !following
                            runCatching { if (following) api.users.follow(listOf(uri)) else api.users.unfollow(listOf(uri)) }
                        }
                    }) { Text(if (following) "Following ✓" else "Follow", color = if (following) Accent else TextSecondary) }
                    TextButton(onClick = { scope.launch { runCatching { api.player.play(uri) } } }) { Text("Play", color = Accent) }
                }
                DesktopImage(pg.headerImages.best(800)?.url ?: pg.artist.images.best(600)?.url, Modifier.size(220.dp).clip(CircleShape))
                Spacer(Modifier.height(16.dp))
                Text("Popular", color = TextPrimary, fontSize = 18.sp)
            }
            items(pg.topTracks) { tt ->
                TrackRowFull(tt.track, uri, pg.topTracks.indexOf(tt), false,
                    onToggleLike = { on -> scope.launch { runCatching { if (on) api.library.add(listOf(tt.track.uri)) else api.library.remove(listOf(tt.track.uri)) } } },
                    onOpenLyrics = { onOpenLyrics(tt.track) },
                    onPlay = { scope.launch { runCatching { api.player.play(tt.track.uri) } } },
                    onQueue = { scope.launch { runCatching { api.player.addToQueue(listOf(tt.track.uri)) } } },
                )
            }
            if (pg.popularReleases.isNotEmpty()) {
                item { Spacer(Modifier.height(12.dp)); Text("Releases", color = TextPrimary, fontSize = 18.sp) }
                items(pg.popularReleases) { album ->
                    Row(Modifier.fillMaxWidth().clickable { onOpen(DesktopRoute.AlbumDetail(album.uri)) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        DesktopImage(album.images.best(200)?.url, Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)))
                        Spacer(Modifier.width(14.dp))
                        Column { Text(album.name, color = TextPrimary, fontSize = 15.sp); Text("${album.type} · ${album.releaseDate ?: ""}", color = TextSecondary, fontSize = 12.sp) }
                    }
                }
            }
            if (pg.related.isNotEmpty()) {
                item { Spacer(Modifier.height(12.dp)); Text("Fans also like", color = TextPrimary, fontSize = 18.sp) }
                items(pg.related) { artist ->
                    Row(Modifier.fillMaxWidth().clickable { onOpen(DesktopRoute.ArtistDetail(artist.uri)) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        DesktopImage(artist.images.best(200)?.url, Modifier.size(48.dp).clip(CircleShape))
                        Spacer(Modifier.width(14.dp)); Text(artist.name, color = TextPrimary, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ShowScreen(api: SpotifyApi, uri: Uri, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var show by remember(uri) { mutableStateOf<Show?>(null) }
    var episodes by remember(uri) { mutableStateOf<List<Episode>?>(null) }
    var error by remember(uri) { mutableStateOf<String?>(null) }
    var saved by remember(uri) { mutableStateOf(false) }
    LaunchedEffect(uri) {
        runCatching {
            show = api.podcasts.show(uri)
            episodes = api.podcasts.episodes(uri, limit = 100).items
            saved = runCatching { api.library.contains(listOf(uri)).firstOrNull() == true }.getOrDefault(false)
        }.onFailure { error = it.message ?: "Could not load this show" }
    }
    val s = show
    when {
        error != null -> MessageBox(error!!)
        s == null || episodes == null -> MessageBox("Loading…")
        else -> LazyColumn(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            item {
                BackHead(s.name, "${s.publisher}${s.description?.let { "\n$it" } ?: ""}", onBack) {
                    TextButton(onClick = {
                        scope.launch {
                            saved = !saved
                            runCatching { if (saved) api.library.add(listOf(uri)) else api.library.remove(listOf(uri)) }
                        }
                    }) { Text(if (saved) "Saved ✓" else "Save show", color = if (saved) Accent else TextSecondary) }
                    TextButton(onClick = { scope.launch { runCatching { api.player.play(uri) } } }) { Text("Play latest", color = Accent) }
                }
                DesktopImage(s.images.best(600)?.url, Modifier.size(220.dp).clip(RoundedCornerShape(12.dp)))
                Spacer(Modifier.height(16.dp))
            }
            items(episodes!!) { ep ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable {
                    scope.launch { runCatching { api.player.play(ep.uri) } }
                }.padding(10.dp), verticalAlignment = Alignment.Top) {
                    DesktopImage(ep.images.best(200)?.url, Modifier.size(56.dp).clip(RoundedCornerShape(6.dp)))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(ep.name, color = TextPrimary, fontSize = 15.sp, maxLines = 2)
                        Text("${ep.releaseDate ?: ""} · ${formatMs(ep.durationMs)}${if (ep.played) " · Played" else ""}", color = TextSecondary, fontSize = 12.sp)
                        ep.description?.let { Text(it, color = TextSecondary, fontSize = 12.sp, maxLines = 3) }
                    }
                    TextButton(onClick = { scope.launch { runCatching { api.podcasts.setEpisodeSaved(ep.uri, true) } } }) { Text("Save ep.", color = TextSecondary, fontSize = 12.sp) }
                }
            }
        }
    }
}

@Composable
internal fun AudiobookScreen(api: SpotifyApi, uri: Uri, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var book by remember(uri) { mutableStateOf<Audiobook?>(null) }
    var chapters by remember(uri) { mutableStateOf<List<Episode>?>(null) }
    var error by remember(uri) { mutableStateOf<String?>(null) }
    LaunchedEffect(uri) {
        runCatching {
            book = api.podcasts.audiobook(uri)
            chapters = api.podcasts.chapters(uri, limit = 200).items
        }.onFailure { error = it.message ?: "Could not load this audiobook" }
    }
    val b = book
    when {
        error != null -> MessageBox(error!!)
        b == null || chapters == null -> MessageBox("Loading…")
        else -> LazyColumn(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            item {
                BackHead(b.name, "${b.chapterCount} chapters · narrated by ${b.narrators.joinToString(", ")}", onBack) {
                    TextButton(onClick = { scope.launch { runCatching { api.player.play(uri) } } }) { Text("Play", color = Accent) }
                }
                Spacer(Modifier.height(8.dp))
            }
            items(chapters!!) { ch ->
                Row(Modifier.fillMaxWidth().clickable { scope.launch { runCatching { api.player.play(ch.uri) } } }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(ch.name, color = TextPrimary, fontSize = 15.sp, maxLines = 1)
                        Text(formatMs(ch.durationMs), color = TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
internal fun UserScreen(api: SpotifyApi, uri: Uri, onBack: () -> Unit, onOpen: (DesktopRoute) -> Unit) {
    var profile by remember(uri) { mutableStateOf<UserProfile?>(null) }
    var error by remember(uri) { mutableStateOf<String?>(null) }
    LaunchedEffect(uri) {
        runCatching { profile = api.users.profile(uri) }.onFailure { error = it.message ?: "Could not load this profile" }
    }
    val p = profile
    when {
        error != null -> MessageBox(error!!)
        p == null -> MessageBox("Loading…")
        else -> LazyColumn(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            item {
                BackHead(p.name, "${p.followers ?: 0} followers", onBack)
                DesktopImage(p.images.best(300)?.url, Modifier.size(160.dp).clip(CircleShape))
                Spacer(Modifier.height(16.dp))
                if (p.publicPlaylists.isNotEmpty()) Text("Public playlists", color = TextPrimary, fontSize = 18.sp)
            }
            items(p.publicPlaylists) { pl ->
                Row(Modifier.fillMaxWidth().clickable { onOpen(routeFor(pl.uri, pl.name)) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    DesktopImage(pl.images.best(200)?.url, Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)))
                    Spacer(Modifier.width(14.dp)); Text(pl.name, color = TextPrimary, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
internal fun LyricsScreen(api: SpotifyApi, trackUri: Uri, title: String, artist: String, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var lyrics by remember(trackUri) { mutableStateOf<Lyrics?>(null) }
    var error by remember(trackUri) { mutableStateOf<String?>(null) }
    var credits by remember(trackUri) { mutableStateOf<String?>(null) }
    var showCredits by remember(trackUri) { mutableStateOf(false) }
    val state by api.player.state.collectAsState()
    LaunchedEffect(trackUri) {
        runCatching { lyrics = api.extras.lyrics(trackUri) }.onFailure { error = it.message }
        runCatching {
            val c = api.extras.credits(trackUri)
            credits = c.roles.joinToString("\n") { r -> "${r.role}: ${r.artists.joinToString(", ") { it.name }}" }
        }
    }
    // Auto-scroll-ish highlight: current line from the player position.
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state?.isPaused, state?.item?.uri) {
        while (state != null && !state!!.isPaused && state!!.item != null) { nowMs = System.currentTimeMillis(); delay(400) }
    }
    val l = lyrics
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        BackHead(title, artist, onBack) {
            TextButton(onClick = { showCredits = !showCredits }) { Text("Credits", color = TextSecondary) }
        }
        when {
            error != null && l == null -> MessageBox("Could not load lyrics: $error")
            l == null -> MessageBox("Loading lyrics…")
            l.lines.isEmpty() -> MessageBox("No lyrics for this song.")
            else -> {
                val pos = state?.positionAt(nowMs) ?: 0L
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        Text(if (l.synced) "Synced lyrics" else "Lyrics", color = TextSecondary, fontSize = 12.sp)
                        l.provider?.let { Text(it, color = TextSecondary, fontSize = 12.sp) }
                        if (showCredits && credits != null) Text(credits!!, color = TextSecondary, fontSize = 12.sp)
                    }
                    items(l.lines) { line ->
                        val active = l.synced && pos >= line.startMs && (line.endMs?.let { pos < it } ?: true)
                        Text(
                            line.text.ifBlank { "♪" },
                            color = if (active) Accent else TextPrimary,
                            fontSize = if (active) 20.sp else 16.sp,
                            modifier = Modifier.fillMaxWidth().clickable {
                                scope.launch { runCatching { api.player.seek(line.startMs) } }
                            }.padding(vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

// Referenced so the compiler keeps TrackExtras visible to the details above.
@Suppress("unused")
private val extrasTypeHint: TrackExtras? = null
