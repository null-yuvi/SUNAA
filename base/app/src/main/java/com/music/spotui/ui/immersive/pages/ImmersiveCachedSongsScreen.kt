package com.music.spotui.ui.immersive.pages

import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import app.myspoti.engine.R
import com.music.spotui.data.AppStorage
import com.music.spotui.di.SongPlayer
import com.music.spotui.ui.immersive.Immersive
import com.music.spotui.ui.immersive.components.ImmersiveListRow
import com.music.spotui.ui.immersive.components.ImmersiveMessageState
import com.music.spotui.ui.immersive.shell.ImmersiveTopBar
import com.music.spotui.ui.immersive.shell.immersiveTopContentPadding
import com.music.spotui.ui.look.CachedSong
import com.music.spotui.ui.look.CachedSongsData
import com.music.spotui.ui.look.loadCachedSongs
import kotlinx.coroutines.launch

/**
 * "Cached" in the Immersive look: the songs the media cache holds (streamed while playing),
 * the cache's size choices and a clear button (AppStorage). Downloads are never cleared here.
 */
@Composable
fun ImmersiveCachedSongsScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf<CachedSongsData?>(null) }
    var refresh by remember { mutableStateOf(0) }
    var clearing by remember { mutableStateOf(false) }
    LaunchedEffect(refresh) { data = loadCachedSongs() }
    val listState = rememberLazyListState()
    val title = stringResource(R.string.at_library_cached)

    Box(Modifier.fillMaxSize().background(Immersive.PageFill)) {
        Column(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = immersiveTopContentPadding() + 8.dp, bottom = Immersive.BottomChrome),
                modifier = Modifier.fillMaxSize(),
            ) {
                val loaded = data
                when {
                    loaded == null -> item(key = "loading") {
                        Box(Modifier.fillMaxSize().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Immersive.Accent)
                        }
                    }
                    else -> {
                        item(key = "header") {
                            Column(Modifier.fillMaxWidth().padding(horizontal = Immersive.Gutter, vertical = 8.dp)) {
                                Text(
                                    stringResource(R.string.at_library_cached_subtitle, Formatter.formatShortFileSize(context, loaded.totalBytes)),
                                    style = Immersive.Subhead,
                                    color = Immersive.TextSecondary,
                                )
                                Text(
                                    stringResource(R.string.settings_storage_clear_cache),
                                    style = Immersive.Headline,
                                    color = if (clearing) Immersive.TextSecondary else Immersive.Accent,
                                    modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp)
                                        .clickable(enabled = !clearing) {
                                            clearing = true
                                            scope.launch {
                                                AppStorage.clearMediaCache(context)
                                                clearing = false
                                                refresh++
                                                android.widget.Toast.makeText(context, context.getString(R.string.settings_storage_cleared), android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                )
                            }
                        }
                        if (loaded.songs.isEmpty()) {
                            item(key = "empty") {
                                ImmersiveMessageState(stringResource(R.string.at_library_cached_empty))
                            }
                        } else {
                            items(loaded.songs, key = { it.playUrl }) { song: CachedSong ->
                                ImmersiveListRow(
                                    title = song.title,
                                    subtitle = Formatter.formatShortFileSize(context, song.bytes) + " • " + song.artist,
                                    imageUrl = song.cover,
                                    round = false,
                                    onClick = { SongPlayer.playSong(song.playUrl, context = context, songs = loaded.songs.map { it.toSong() }) },
                                )
                            }
                        }
                    }
                }
            }
        }
        ImmersiveTopBar(title, listState, onBack = { navController.popBackStack() })
    }
}
