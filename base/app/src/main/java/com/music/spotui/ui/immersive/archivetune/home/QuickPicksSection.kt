/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Quick Picks on Home, transplanted from ArchiveTune commit 2973fbb
 * (ui/screens/HomeScreenComponents.kt QuickPicksSection + QuickPickHeroCard).
 *
 * ArchiveTune hero geometry kept: 332/356/380 dp height by width, card width
 * (maxWidth - 48 dp) clamped to 232..440 dp, 10 dp spacing, 16 dp content
 * padding, extra-large corners, the 0 / 0.12 / 0.88 bottom scrim, the caption
 * fading in as the card centres (alpha from the carousel draw info), and the
 * 64 dp play button that morphs from a circle to a cookie shape while its song
 * plays. Playback, the now-playing song and the song menu are SUNAA's own:
 * SongPlayer plays the pick inside the shown list, the Immersive song sheet is
 * the long-press menu.
 */

@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.music.spotui.ui.immersive.archivetune.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.CarouselItemScope
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import androidx.navigation.NavController
import app.myspoti.engine.R
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.di.Graph
import com.music.spotui.di.Haptics
import com.music.spotui.di.SongPlayer
import com.music.spotui.ui.immersive.Immersive
import com.music.spotui.ui.immersive.archivetune.settings.EditorialMorphShape
import com.music.spotui.ui.immersive.components.ImmersiveCover
import com.music.spotui.ui.immersive.components.SectionHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Quick Picks as ArchiveTune draws them: the centered hero carousel, shown only
 * when there are picks (an empty history shows nothing, never a stub).
 * Tapping a card plays its song with the picks as the queue; the song already
 * playing toggles pause instead, as ArchiveTune does.
 */
@Composable
fun QuickPicksSection(
    navController: NavController,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var picks by remember { mutableStateOf<List<SongsModel>>(emptyList()) }
    var loadFailed by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    var menuSong by remember { mutableStateOf<SongsModel?>(null) }

    LaunchedEffect(reload) {
        loadFailed = false
        val result = runCatching {
            withContext(Dispatchers.IO) { loadPersonalizedQuickPicks(context) }
        }.getOrElse { Result.failure(it) }
        if (result.isSuccess) picks = result.getOrDefault(emptyList())
        else loadFailed = true
    }

    val distinctPicks = remember(picks) { picks.distinctBy { it.spotifyTrackId } }
    if (distinctPicks.isEmpty()) {
        if (loadFailed) {
            SectionHeader(stringResource(R.string.at_quick_picks_title))
            QuickPicksRetryRow { reload++ }
        }
        return
    }

    SectionHeader(stringResource(R.string.at_quick_picks_title))
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val heroHeight = when {
            maxWidth >= 840.dp -> 380.dp
            maxWidth >= 600.dp -> 356.dp
            else -> 332.dp
        }
        val heroMaxWidth = (maxWidth - 48.dp).coerceAtLeast(232.dp).coerceAtMost(440.dp)

        HorizontalCenteredHeroCarousel(
            state = rememberCarouselState { distinctPicks.size },
            preferredItemWidth = heroMaxWidth,
            itemSpacing = 10.dp,
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.fillMaxWidth().height(heroHeight),
        ) { index ->
            val song = distinctPicks[index]
            QuickPickHeroCard(
                song = song,
                onClick = { playQuickPick(song, distinctPicks) },
                onLongClick = { menuSong = song },
            )
        }
    }

    menuSong?.let { song ->
        com.music.spotui.ui.immersive.sheets.ImmersiveSongOptionsSheet(
            song = song,
            navController = navController,
            context = context,
            onDismiss = { menuSong = null },
        )
    }
}

/** ArchiveTune's tap: the playing song pauses, any other plays in its shown list. */
private fun playQuickPick(song: SongsModel, queue: List<SongsModel>) {
    val active = SongPlayer.nowPlaying.value.uri.removePrefix("spotify:track:").substringBefore('|')
    val isActive = song.spotifyTrackId.isNotBlank() && song.spotifyTrackId == active
    if (isActive) {
        if (SongPlayer.isPlaying()) SongPlayer.pause() else SongPlayer.play()
    } else {
        SongPlayer.playSong(song.url, contextUri = "spotify:collection:tracks", songs = queue)
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CarouselItemScope.QuickPickHeroCard(
    song: SongsModel,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val nowPlayingUri = SongPlayer.nowPlaying.value.uri
    val isActive = song.spotifyTrackId.isNotBlank() &&
        song.spotifyTrackId == nowPlayingUri.removePrefix("spotify:track:").substringBefore('|')
    val isPlaying = isActive && Graph.currentSongState.playingState.value
    val isActivelyPlaying = isActive && isPlaying

    val morph = remember { Morph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided) }
    val morphProgress by animateFloatAsState(
        targetValue = if (isActivelyPlaying) 1f else 0f,
        label = "quickPickPlayMorph",
    )
    val playLabel = stringResource(if (isActivelyPlaying) R.string.immersive_player_pause else R.string.immersive_player_play)
    // The button carries the page accent; the playing song lifts it lighter, ArchiveTune's
    // primary/tertiary-container pair in Immersive colours.
    val buttonColor = if (isActive) Immersive.Text.copy(alpha = 0.92f) else Immersive.Accent
    val iconColor = if (isActive) Color.Black else Color.White

    Box(
        modifier = Modifier
            .fillMaxSize()
            .maskClip(androidx.compose.material3.MaterialTheme.shapes.extraLarge)
            .focusable()
            .combinedClickable(onClick = onClick, onLongClick = {
                Haptics.confirm()
                onLongClick()
            }),
    ) {
        ImmersiveCover(
            url = song.coverUri,
            modifier = Modifier.fillMaxSize(),
            border = false,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.52f to Color.Black.copy(alpha = 0.12f),
                        1f to Color.Black.copy(alpha = 0.88f),
                    ),
                ),
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, bottom = 16.dp)
                .graphicsLayer {
                    val drawInfo = carouselItemDrawInfo
                    val visibleFraction = if (drawInfo.maxSize > 0f) drawInfo.size / drawInfo.maxSize else 1f
                    alpha = ((visibleFraction - 0.6f) / 0.4f).coerceIn(0f, 1f)
                },
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f).padding(bottom = 4.dp),
            ) {
                Text(
                    text = song.title,
                    style = Immersive.Headline.copy(
                        color = Color.White,
                        fontSize = 24.sp,
                        lineHeight = 29.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (song.singer.isNotBlank()) {
                    Text(
                        text = song.singer,
                        style = Immersive.Body,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .background(buttonColor, EditorialMorphShape(morph, morphProgress.coerceIn(0f, 1f)))
                    .clickable(onClickLabel = playLabel, role = Role.Button, onClick = onClick),
            ) {
                Icon(
                    imageVector = if (isActivelyPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = playLabel,
                    tint = iconColor,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

/** The failed load's small way back, shown only when a load actually failed. */
@Composable
private fun QuickPicksRetryRow(onRetry: () -> Unit) {
    val label = stringResource(R.string.at_quick_picks_load_failed)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Immersive.Gutter, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = Immersive.Subhead,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(R.string.home_retry),
            style = Immersive.Subhead.copy(color = Immersive.Accent, fontWeight = FontWeight.Medium),
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onRetry)
                .padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
        )
    }
}
