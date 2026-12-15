package com.music.spotui.ui.immersive.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import app.myspoti.engine.R
import com.music.spotui.di.SongPlayer
import com.music.spotui.ui.immersive.Immersive
import com.music.spotui.ui.immersive.components.ImmersiveListRow
import com.music.spotui.ui.immersive.components.ImmersiveMessageState
import com.music.spotui.ui.immersive.shell.ImmersiveTopBar
import com.music.spotui.ui.immersive.shell.immersiveTopContentPadding
import com.music.spotui.ui.look.TopSong
import com.music.spotui.ui.look.loadTopSongs

/** "My Top 50" in the Immersive look: the most-played songs of this phone. */
@Composable
fun ImmersiveTopSongsScreen(navController: NavController) {
    var songs by remember { mutableStateOf<List<TopSong>?>(null) }
    LaunchedEffect(Unit) { songs = loadTopSongs() }
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val title = stringResource(R.string.at_library_top)

    Box(Modifier.fillMaxSize().background(Immersive.PageFill)) {
        Column(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = immersiveTopContentPadding() + 8.dp, bottom = Immersive.BottomChrome),
                modifier = Modifier.fillMaxSize(),
            ) {
                val list = songs
                when {
                    list == null -> item(key = "loading") {
                        Box(Modifier.fillMaxSize().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Immersive.Accent)
                        }
                    }
                    list.isEmpty() -> item(key = "empty") {
                        ImmersiveMessageState(stringResource(R.string.at_library_top_empty))
                    }
                    else -> itemsIndexed(list, key = { _, s -> "${s.title}|${s.artist}" }) { index, song ->
                        ImmersiveListRow(
                            title = "${index + 1}. ${song.title}",
                            subtitle = stringResource(R.string.at_library_top_plays, song.plays) + " • " + song.artist,
                            imageUrl = song.cover,
                            round = false,
                            onClick = { SongPlayer.playSong(song.playUrl, context = context, songs = list.map { it.toSong() }) },
                        )
                    }
                }
            }
        }
        ImmersiveTopBar(title, listState, onBack = { navController.popBackStack() })
    }
}
