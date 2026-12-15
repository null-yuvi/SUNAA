// SUNAA desktop: Liked Songs, Recently played, My profile and Spotify Connect devices.
// GPL-3.0. Based on Myspoti. Same shared :api surface as Android, desktop-only UI.
package com.iamyuvraj0.sunaa.desktop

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
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.myspoti.api.Device
import app.myspoti.api.HistoryEntry
import app.myspoti.api.MediaKind
import app.myspoti.api.SavedTrack
import app.myspoti.api.TimeRange
import app.myspoti.api.TopContent
import app.myspoti.api.Track
import app.myspoti.api.best
import app.myspoti.spotify.SpotifyApi
import kotlinx.coroutines.launch

@Composable
internal fun LikedScreen(api: SpotifyApi, back: () -> Unit, onOpenLyrics: (Track) -> Unit) {
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<SavedTrack>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    suspend fun load() {
        runCatching {
            val all = mutableListOf<SavedTrack>()
            var offset = 0
            while (true) {
                val page = api.library.likedTracks(offset = offset, limit = 50)
                all += page.items
                val next = page.nextOffset ?: break
                if (next <= offset || all.size >= 500) break
                offset = next
            }
            items = all
        }.onFailure { error = it.message ?: "Could not load Liked Songs" }
    }
    LaunchedEffect(Unit) { load() }
    val list = items
    when {
        error != null -> MessageBox(error!!)
        list == null -> MessageBox("Loading Liked Songs…")
        else -> LazyColumn(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            item {
                BackHead("Liked Songs", "${list.size} songs", back) {
                    TextButton(onClick = { scope.launch { runCatching { api.player.play(list.firstOrNull()?.track?.uri ?: "") } } }) { Text("Play", color = Accent) }
                }
                Spacer(Modifier.height(8.dp))
            }
            items(list) { saved ->
                val track = saved.track
                TrackRowFull(track, track.uri, 0, true,
                    onToggleLike = { on -> scope.launch { runCatching { if (on) api.library.add(listOf(track.uri)) else api.library.remove(listOf(track.uri)) } } },
                    onOpenLyrics = { onOpenLyrics(track) },
                    onPlay = { scope.launch { runCatching { api.player.play(track.uri) } } },
                    onQueue = { scope.launch { runCatching { api.player.addToQueue(listOf(track.uri)) } } },
                )
            }
        }
    }
}

@Composable
internal fun RecentsScreen(api: SpotifyApi, back: () -> Unit, onOpen: (DesktopRoute) -> Unit) {
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<HistoryEntry>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        runCatching { items = api.users.history() }.onFailure { error = it.message ?: "Could not load recents" }
    }
    val list = items
    when {
        error != null -> MessageBox(error!!)
        list == null -> MessageBox("Loading recently played…")
        else -> LazyColumn(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            item { BackHead("Recently played", null, back); Spacer(Modifier.height(8.dp)) }
            items(list) { entry ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable {
                    if (entry.kind == MediaKind.TRACK) scope.launch { runCatching { api.player.play(entry.uri) } }
                    else onOpen(routeFor(entry.uri, entry.name))
                }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    DesktopImage(entry.images.best(200)?.url, Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(entry.name, color = TextPrimary, fontSize = 15.sp, maxLines = 1)
                        Text("${entry.kind.name.lowercase()}", color = TextSecondary, fontSize = 12.sp, maxLines = 1)
                    }
                    entry.playedAtMs?.let { Text(remember(it) { java.text.SimpleDateFormat("d MMM").format(java.util.Date(it)) }, color = TextSecondary, fontSize = 12.sp) }
                }
            }
        }
    }
}

@Composable
internal fun ProfileScreen(api: SpotifyApi, back: () -> Unit, onOpen: (DesktopRoute) -> Unit) {
    val scope = rememberCoroutineScope()
    var me by remember { mutableStateOf<app.myspoti.api.Account?>(null) }
    var top by remember { mutableStateOf<TopContent?>(null) }
    var range by remember { mutableStateOf(TimeRange.SHORT_TERM) }
    var history by remember { mutableStateOf<List<HistoryEntry>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        runCatching {
            me = api.users.me()
            top = api.users.top(range, limit = 20)
            history = runCatching { api.users.history() }.getOrDefault(emptyList())
        }.onFailure { error = it.message ?: "Could not load your profile" }
    }
    LaunchedEffect(range) {
        if (me != null) runCatching { top = api.users.top(range, limit = 20) }
    }
    val account = me
    when {
        error != null -> MessageBox(error!!)
        account == null -> MessageBox("Loading your profile…")
        else -> LazyColumn(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            item {
                BackHead(account.name, if (account.premium) "Premium" else "Free plan", back)
                DesktopImage(account.images.best(600)?.url, Modifier.size(160.dp).clip(CircleShape))
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeRange.entries.forEach { r ->
                        Box(Modifier.clip(RoundedCornerShape(16.dp)).background(if (r == range) Accent else Panel2).clickable { range = r }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                            Text(when (r) { TimeRange.SHORT_TERM -> "4 weeks"; TimeRange.MEDIUM_TERM -> "6 months"; TimeRange.LONG_TERM -> "All time" }, color = if (r == range) androidx.compose.ui.graphics.Color.Black else TextPrimary, fontSize = 13.sp)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("Your top tracks", color = TextPrimary, fontSize = 18.sp)
            }
            items(top?.tracks.orEmpty()) { track ->
                TrackRowFull(track, track.uri, 0, false,
                    onToggleLike = { on -> scope.launch { runCatching { if (on) api.library.add(listOf(track.uri)) else api.library.remove(listOf(track.uri)) } } },
                    onOpenLyrics = {},
                    onPlay = { scope.launch { runCatching { api.player.play(track.uri) } } },
                    onQueue = { scope.launch { runCatching { api.player.addToQueue(listOf(track.uri)) } } },
                )
            }
            top?.artists?.takeIf { it.isNotEmpty() }?.let { artists ->
                item { Spacer(Modifier.height(12.dp)); Text("Your top artists", color = TextPrimary, fontSize = 18.sp) }
                items(artists) { artist ->
                    Row(Modifier.fillMaxWidth().clickable { onOpen(DesktopRoute.ArtistDetail(artist.uri)) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        DesktopImage(artist.images.best(200)?.url, Modifier.size(48.dp).clip(CircleShape))
                        Spacer(Modifier.width(14.dp)); Text(artist.name, color = TextPrimary, fontSize = 15.sp)
                    }
                }
            }
            if (history.isNotEmpty()) {
                item { Spacer(Modifier.height(12.dp)); Text("Recently played", color = TextPrimary, fontSize = 18.sp) }
                items(history) { entry ->
                    Row(Modifier.fillMaxWidth().clickable {
                        if (entry.kind == MediaKind.TRACK) scope.launch { runCatching { api.player.play(entry.uri) } } else onOpen(routeFor(entry.uri, entry.name))
                    }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        DesktopImage(entry.images.best(200)?.url, Modifier.size(44.dp).clip(RoundedCornerShape(6.dp)))
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(entry.name, color = TextPrimary, fontSize = 14.sp, maxLines = 1)
                            Text(entry.kind.name.lowercase(), color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DevicesPanel(api: SpotifyApi, onClose: () -> Unit) {
    val devices by api.devices.devices.collectAsState()
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    var volumes by remember { mutableStateOf<Map<String, Float>>(emptyMap()) }
    LaunchedEffect(Unit) {
        runCatching { api.devices.refresh() }.onFailure { error = it.message }
        volumes = devices.mapNotNull { d -> d.volume?.let { d.id to it.toFloat() } }.toMap()
    }
    Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Devices (Spotify Connect)", color = TextPrimary, fontSize = 14.sp)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { scope.launch { runCatching { api.devices.refresh() } } }) { Text("Refresh", color = Accent) }
            TextButton(onClick = onClose) { Text("Close", color = TextSecondary) }
        }
        error?.let { Text(it, color = TextSecondary, fontSize = 12.sp) }
        if (devices.isEmpty()) Text("No devices found. Play something here first, then refresh.", color = TextSecondary, fontSize = 12.sp)
        devices.forEach { device: Device ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${device.name} · ${device.type}${if (device.active) " · playing here" else ""}", color = if (device.active) Accent else TextPrimary, fontSize = 13.sp, maxLines = 1)
                    if (device.local) Text("This app", color = TextSecondary, fontSize = 11.sp)
                }
                if (!device.active) {
                    TextButton(onClick = {
                        scope.launch {
                            runCatching { if (device.local) api.devices.pullHere() else api.devices.transfer(device.id, play = true) }
                                .onFailure { error = it.message }
                        }
                    }) { Text("Play here", color = Accent, fontSize = 12.sp) }
                }
                val vol = volumes[device.id]
                if (vol != null) {
                    Slider(value = vol.coerceIn(0f, 1f), onValueChange = { nv ->
                        volumes = volumes + (device.id to nv)
                        scope.launch { runCatching { api.devices.setVolume(device.id, nv.toDouble()) } }
                    }, modifier = Modifier.width(110.dp))
                }
            }
        }
    }
}
