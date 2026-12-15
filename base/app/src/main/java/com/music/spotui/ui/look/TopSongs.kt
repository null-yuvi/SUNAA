/*
 * SUNAA — "My Top 50": most played songs from the phone's own listen history.
 *
 * ArchiveTune shows a top-mixes section on its library overview; SUNAA counts plays from
 * ListenHistory (30 s counts as a listen, see data/local/ListenHistory.kt) instead of a
 * database. Titles are grouped by title+artist because a Spotify play and a download play
 * carry different keys. Playback only starts for a row that maps back to a real song:
 * a Spotify track id, a downloaded row, or a local file id.
 */
package com.music.spotui.ui.look

import com.music.spotui.data.entity.SongsModel
import com.music.spotui.data.local.ListenHistory
import com.music.spotui.data.offline.OfflineStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class TopSong(
    val title: String,
    val artist: String,
    val album: String,
    val cover: String,
    val plays: Int,
    /** First history key that can be played back, kept exactly as recorded. */
    val playUrl: String,
) {
    fun toSong(): SongsModel = SongsModel(
        id = -1,
        title = title,
        album = album,
        singer = artist,
        coverUri = cover,
        url = playUrl,
        spotifyTrackId = playUrl.removePrefix("spotify:track:").substringBefore('|').takeIf { playUrl.startsWith("spotify:track:") }.orEmpty(),
    )
}

/** The most-played songs, newest play as the tiebreak. Reads the history file off the main thread. */
suspend fun loadTopSongs(limit: Int = 50): List<TopSong> = withContext(Dispatchers.IO) {
    val groups = ListenHistory.all()
        .groupBy { it.title.lowercase() to it.artist.lowercase() }
        .map { (_, listens) ->
            val newest = listens.maxByOrNull { it.atMs } ?: return@map null
            // Prefer a downloaded row (plays offline), else a Spotify key, else the local key.
            val offlineUrl = listens.firstNotNullOfOrNull { listen ->
                OfflineStore.tracks.values.firstOrNull { t ->
                    listen.key.contains(t.trackId) || listen.key == "local:${OfflineStore.localIdOf(t.trackId)}"
                }?.let { OfflineStore.toSong(it).url }
            }
            val playUrl = offlineUrl
                ?: listens.mapNotNull { it.key.takeIf { k -> k.startsWith("spotify:track:") } }.firstOrNull()
                ?: listens.mapNotNull { it.key.takeIf { k -> k.startsWith("local:") } }.firstOrNull()
                ?: newest.key
            TopSong(
                title = newest.title,
                artist = newest.artist,
                album = newest.album,
                cover = newest.cover,
                plays = listens.size,
                playUrl = playUrl,
            )
        }
        .filterNotNull()
    groups.sortedWith(compareByDescending<TopSong> { it.plays }.thenByDescending { it.title.lowercase() })
        .take(limit)
}

/** ArchiveTune-adapted "My Top plays" count label used by the tile subtitle. */
fun topPlaysLabel(plays: Int): String = "$plays plays"
