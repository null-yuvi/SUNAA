/*
 * SUNAA — Library quick-access tiles.
 *
 * Adapted from ArchiveTune (2026), © Rukamori — github.com/rukamori, GPL-3.0:
 * LibraryMixScreen.kt `LibraryQuickAccessBento` / `LikedSongsTile` / `QuickAccessTile`
 * (commit 2973fbb, ui/screens/library/LibraryMixScreen.kt). Wired to SUNAA's own data:
 * the liked count comes from Api.getLikedPage(), the downloaded count from OfflineStore,
 * and Cached shows the real Media3 media cache folder (no fake second library).
 */
package com.music.spotui.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.myspoti.engine.R
import com.music.spotui.data.api.Api
import com.music.spotui.data.api.Response
import com.music.spotui.data.offline.OfflineStore
import com.music.spotui.di.Graph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** ArchiveTune's liked-tile heart, larger than the row size (toShape of MaterialShapes.Heart). */
private val HeartShape = RoundedCornerShape(percent = 100)

/** Reads the liked count once from SUNAA's own liked page (cached screen cache first). */
@Composable
fun rememberLikedCount(): Int {
    var count by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        runCatching {
            Graph.api.getLikedPage().collect { r ->
                if (r is Response.Success) count = r.data.tracks.size
            }
        }
    }
    return count
}

/** Size of SUNAA's Media3 music cache folder (the "cached" songs are what is in it). */
@Composable
fun rememberMediaCacheBytes(): Long {
    val context = LocalContext.current
    var bytes by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        bytes = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "media")
            if (!dir.isDirectory) 0L else dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }
    }
    return bytes
}

/** ArchiveTune's quick-access bento: liked tile, then downloaded/cached, then local/top. */
@Composable
fun LibraryQuickAccessBento(
    likedCount: Int,
    downloadedCount: Int,
    cachedBytes: Long,
    onOpenLiked: () -> Unit,
    onOpenDownloaded: () -> Unit,
    onOpenCached: () -> Unit,
    onOpenLocal: () -> Unit,
    onOpenTop: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color,
    surface: Color,
    onSurface: Color,
    muted: Color,
    likedContainer: Color,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LibraryLikedTile(
                count = likedCount,
                onClick = onOpenLiked,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                accent = accent,
                container = likedContainer,
                onContainer = onSurface,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LibraryQuickTile(
                    title = stringResource(R.string.collection_downloaded),
                    subtitle = if (downloadedCount > 0) stringResource(R.string.at_library_downloaded_subtitle, downloadedCount) else stringResource(R.string.at_library_downloaded_empty),
                    icon = Icons.Rounded.CloudDownload,
                    accent = accent,
                    surface = surface,
                    onSurface = onSurface,
                    muted = muted,
                    onClick = onOpenDownloaded,
                )
                LibraryQuickTile(
                    title = stringResource(R.string.at_library_cached),
                    subtitle = stringResource(R.string.at_library_cached_subtitle, formatBytes(cachedBytes)),
                    icon = Icons.Rounded.History,
                    accent = accent,
                    surface = surface,
                    onSurface = onSurface,
                    muted = muted,
                    onClick = onOpenCached,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LibraryQuickTile(
                title = stringResource(R.string.local_files_title),
                subtitle = stringResource(R.string.at_library_local_subtitle),
                icon = Icons.Rounded.FolderOpen,
                accent = accent,
                surface = surface,
                onSurface = onSurface,
                muted = muted,
                onClick = onOpenLocal,
                modifier = Modifier.weight(1f),
            )
                            LibraryQuickTile(
                    title = stringResource(R.string.at_library_top),
                    subtitle = stringResource(R.string.at_library_top_subtitle),
                    icon = Icons.Rounded.TrendingUp,
                accent = accent,
                surface = surface,
                onSurface = onSurface,
                muted = muted,
                onClick = onOpenTop,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LibraryLikedTile(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color,
    container: Color,
    onContainer: Color,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = if (pressed) 0.97f else 1f
    Box(
        modifier = modifier
            .background(container, RoundedCornerShape(20.dp))
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(interactionSource = interaction, indication = null) { onClick() },
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier.size(52.dp).background(accent, HeartShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Favorite, null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(16.dp))
            Column {
                Text(
                    text = count.toString(),
                    fontSize = 30.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = onContainer,
                )
                Text(
                    text = stringResource(R.string.collection_liked_songs_title),
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = onContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LibraryQuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    surface: Color,
    onSurface: Color,
    muted: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = if (pressed) 0.97f else 1f
    Box(
        modifier = modifier
            .background(surface, RoundedCornerShape(16.dp))
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(interactionSource = interaction, indication = null) { onClick() },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(accent.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes <= 0L -> "0 MB"
    bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
    bytes < 1024L * 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    else -> "%.1f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
}
