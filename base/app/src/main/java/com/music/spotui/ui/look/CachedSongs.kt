/*
 * SUNAA — Cached songs: every song's bytes in the Media3 streaming cache.
 *
 * A song is cached while it plays. The player stores each song by the key the
 * cache was asked with. Music from an extension is keyed `ext:<trackId>`; music
 * the Web Player plays (no extension) gets the default key, which is the
 * song's own spotify uri with any `|…` part dropped, and canvas video is keyed
 * by its own URI. So this page reads all keys, keeps music (never canvas),
 * and shows each song's name and cover from ListenHistory, whose `key` is the
 * spotify uri of the song that was being played.
 */
package com.music.spotui.ui.look

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.data.local.ListenHistory
import com.music.spotui.di.Graph
import com.music.spotui.di.SongPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CachedSong(
    val title: String,
    val artist: String,
    val album: String,
    val cover: String,
    val bytes: Long,
    /** The Spotify track url the song plays from (its cache key's track id). */
    val playUrl: String,
) {
    fun toSong(): SongsModel = SongsModel(
        id = -1,
        title = title,
        album = album,
        singer = artist,
        coverUri = cover,
        url = playUrl,
        spotifyTrackId = playUrl.removePrefix("spotify:track:").substringBefore('|')
            .takeIf { playUrl.startsWith("spotify:track:") }.orEmpty(),
    )
}

data class CachedSongsData(val songs: List<CachedSong>, val totalBytes: Long)

/** The track id a cache key belongs to: `ext:<id>` or `spotify:track:<id>|…`. */
private fun trackIdOfKey(key: String): String? {
    val id = when {
        key.startsWith("ext:") -> key.removePrefix("ext:")
        key.startsWith("spotify:track:") -> key.removePrefix("spotify:track:").substringBefore('|')
        else -> null
    }
    return id?.takeIf { it.isNotBlank() && !it.contains('/') && !it.contains(':') }
}

/**
 * Every song in the streaming cache, biggest first, with the total music bytes.
 * A song with no ListenHistory row (played less than 30 s so far) still shows:
 * its title is its track id until a longer play names it.
 */
@OptIn(UnstableApi::class)
suspend fun loadCachedSongs(): CachedSongsData = withContext(Dispatchers.IO) {
    val context = Graph.app
    val cache = runCatching { SongPlayer.mediaCache(context) }.getOrNull()
    val keys = runCatching { cache?.keys?.toList().orEmpty() }.getOrDefault(emptyList())

    val history = runCatching { ListenHistory.all() }.getOrDefault(emptyList())
    val byTrackId = history.groupBy { listen ->
        listen.key.removePrefix("spotify:track:").substringBefore('|')
            .takeIf { listen.key.startsWith("spotify:track:") }
            ?: listen.key.removePrefix("local:").takeIf { listen.key.startsWith("local:") }
    }

    val songs = keys.mapNotNull { key ->
        val trackId = trackIdOfKey(key) ?: return@mapNotNull null
        val bytes = runCatching {
            cache?.getCachedSpans(key)?.sumOf { it.length } ?: 0L
        }.getOrDefault(0L)
        if (bytes <= 0L) return@mapNotNull null
        val listen = byTrackId[trackId]?.maxByOrNull { it.atMs }
        CachedSong(
            title = listen?.title?.takeIf { it.isNotBlank() } ?: trackId,
            artist = listen?.artist.orEmpty(),
            album = listen?.album.orEmpty(),
            cover = listen?.cover.orEmpty(),
            bytes = bytes,
            playUrl = "spotify:track:$trackId",
        )
    }.sortedByDescending { it.bytes }
    // One row per song (an ext: and a spotify: key can both hold the same song).
    val byId = LinkedHashMap<String, CachedSong>()
    for (song in songs) {
        val id = song.playUrl.removePrefix("spotify:track:")
        val before = byId[id]
        if (before == null) byId[id] = song else byId[id] = before.copy(bytes = before.bytes + song.bytes)
    }
    val merged = byId.values.sortedByDescending { it.bytes }.toList()
    CachedSongsData(songs = merged, totalBytes = merged.sumOf { it.bytes })
}
