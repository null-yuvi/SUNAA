package com.music.spotui.ui.screens

import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import app.myspoti.engine.R
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.music.spotui.data.AppStorage
import com.music.spotui.di.SongPlayer
import com.music.spotui.ui.components.bottomBarsSpace
import com.music.spotui.ui.components.pressable
import com.music.spotui.ui.look.CachedSong
import com.music.spotui.ui.look.CachedSongsData
import com.music.spotui.ui.look.loadCachedSongs
import com.music.spotui.ui.theme.AppAccent
import com.music.spotui.ui.theme.AppMuted
import com.music.spotui.ui.theme.AppText
import com.music.spotui.ui.theme.PageFill
import com.music.spotui.ui.theme.tone
import kotlinx.coroutines.launch

/**
 * "Cached": the songs the media cache holds (streamed while playing), the cache's size choices
 * and a clear button. Downloads are kept apart and never cleared here (AppStorage).
 */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun CachedSongsScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf<CachedSongsData?>(null) }
    var refresh by remember { mutableStateOf(0) }
    var clearing by remember { mutableStateOf(false) }
    LaunchedEffect(refresh) { data = loadCachedSongs() }

    Column(modifier = Modifier.fillMaxSize().background(PageFill)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(8.dp, 8.dp, 16.dp, 4.dp),
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = AppText)
            }
            Text(
                stringResource(R.string.at_library_cached),
                color = AppText,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        val loaded = data
        when {
            loaded == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppAccent)
            }
            else -> LazyColumn(
                state = rememberLazyListState(),
                contentPadding = PaddingValues(bottom = bottomBarsSpace()),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "header") {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                        Text(
                            stringResource(R.string.at_library_cached_subtitle, Formatter.formatShortFileSize(context, loaded.totalBytes)),
                            color = AppMuted,
                            fontSize = 13.sp,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            stringResource(R.string.settings_storage_clear_cache),
                            color = AppText,
                            fontSize = 16.sp,
                            modifier = Modifier.fillMaxWidth()
                                .clickable(enabled = !clearing) {
                                    clearing = true
                                    scope.launch {
                                        AppStorage.clearMediaCache(context)
                                        clearing = false
                                        refresh++
                                        android.widget.Toast.makeText(context, context.getString(R.string.settings_storage_cleared), android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(vertical = 10.dp),
                        )
                        Text(
                            stringResource(R.string.settings_storage_clear_cache_detail, Formatter.formatShortFileSize(context, loaded.totalBytes)),
                            color = AppMuted,
                            fontSize = 12.sp,
                        )
                    }
                }
                if (loaded.songs.isEmpty()) {
                    item(key = "empty") {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.at_library_cached_empty), color = AppMuted, fontSize = 15.sp)
                        }
                    }
                } else {
                    items(loaded.songs, key = { it.playUrl }) { song: CachedSong ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressable(0.97f) {
                                    SongPlayer.playSong(song.playUrl, context = context, songs = loaded.songs.map { it.toSong() })
                                }
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            GlideImage(
                                model = song.cover,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(6.dp)),
                            )
                            Column(Modifier.weight(1f)) {
                                Text(song.title, color = AppText, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(song.artist, color = AppMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                Formatter.formatShortFileSize(context, song.bytes),
                                color = AppMuted,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}
