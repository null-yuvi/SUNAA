/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Quick Picks selection, transplanted from ArchiveTune commit 2973fbb
 * (home/HomeUseCases.kt LoadPersonalizedQuickPicksUseCase, home/HomeRepository.kt
 * loadQuickPickSeeds / loadRelatedSongs / loadRemoteQuickPickSeeds).
 *
 * Adapted to SUNAA's own data: the local history is the on-device ListenHistory,
 * the remote history is the account Recents list, a seed's related songs are the
 * Spotify song radio (Api.getRecommendations) with a track search as the fallback
 * ArchiveTune uses after its radio call, and liked songs (the library) are excluded
 * the way ArchiveTune excludes its library songs. No related-songs cache exists in
 * SUNAA, so that last ArchiveTune fallback is dropped, not faked.
 * An entry is a seed only when it is not a local file and not a podcast episode
 * (ArchiveTune's 11-character YouTube id check becomes SUNAA's 22-character
 * Spotify track id check).
 */

package com.music.spotui.ui.immersive.archivetune.home

import android.content.Context
import com.music.spotui.data.api.Api
import com.music.spotui.data.api.Response
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.data.local.ListenHistory
import com.music.spotui.di.Graph
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Locale

/** One seed song Quick Picks builds its picks from (ArchiveTune's QuickPickSeed). */
data class QuickPickSeed(
    val id: String,
    val title: String,
    val artistNames: List<String>,
    val artistIds: List<String>,
) {
    val primaryArtistKey: String
        get() = artistIds.firstOrNull() ?: artistNames.firstOrNull()?.lowercase(Locale.ROOT) ?: id

    val searchQuery: String
        get() = listOf(title, artistNames.firstOrNull()).filter { !it.isNullOrBlank() }.joinToString(" ")
}

private const val SEED_LIMIT = 6
private const val RELATED_SONG_LIMIT = 30
private const val DEFAULT_RESULT_LIMIT = 20
private const val ROTATION_POOL_MULTIPLIER = 3
private const val SEED_WEIGHT = 100
private const val ARTIST_AFFINITY_SCORE = 80
private const val REMOTE_HISTORY_LOOKUP_MULTIPLIER = 6
private const val SPOTIFY_TRACK_ID_LENGTH = 22
private const val SEEN_PREFS = "sunaa_quick_picks"
private const val SEEN_KEY = "seen_ids"
private const val SEEN_KEEP = 120

/** Whether a Spotify track id can seed and be picked: a real track, never a file or an episode. */
private fun SongsModel.isRecommendationTrack(): Boolean =
    !isEpisode && !isChapter && playable && spotifyTrackId.length == SPOTIFY_TRACK_ID_LENGTH &&
        title.isNotBlank() && singer.isNotBlank()

/** The Spotify track id a listen was recorded under, or null for a file listen. */
private fun ListenHistory.Listen.spotifyTrackId(): String? =
    if (source == ListenHistory.Source.SPOTIFY && key.startsWith("spotify:track:"))
        key.substringAfterLast(':').takeIf { it.length == SPOTIFY_TRACK_ID_LENGTH }
    else null

private fun ListenHistory.Listen.toSeed(): QuickPickSeed? {
    val trackId = spotifyTrackId() ?: return null
    return QuickPickSeed(
        id = trackId,
        title = title,
        artistNames = artists.filter { it.isNotBlank() },
        artistIds = emptyList(),
    )
}

/**
 * The seeds: the phone's most played songs first (ArchiveTune's local database),
 * its recent songs when nothing was ever counted, then the account's remote
 * history ranked by how often each artist appears there.
 */
private suspend fun loadQuickPickSeeds(): List<QuickPickSeed> {
    val listens = withContext(Dispatchers.IO) { ListenHistory.all() }
    val eligible = listens.mapNotNull { it.toSeed() }

    val mostPlayed = eligible
        .groupBy { it.id }
        .entries
        .sortedByDescending { it.value.size }
        .take(SEED_LIMIT * 3)
        .map { it.value.first() }
    val localCandidates = mostPlayed.ifEmpty {
        listens.asReversed()
            .mapNotNull { it.toSeed() }
            .distinctBy { it.id }
            .take(SEED_LIMIT * 6)
    }
    val localSeeds = localCandidates
        .distinctBy(QuickPickSeed::primaryArtistKey)
        .take(SEED_LIMIT)
    if (localSeeds.size >= SEED_LIMIT) return localSeeds

    val remoteSeeds = loadRemoteQuickPickSeeds(SEED_LIMIT * REMOTE_HISTORY_LOOKUP_MULTIPLIER)
    return (localSeeds + remoteSeeds)
        .distinctBy(QuickPickSeed::id)
        .distinctBy(QuickPickSeed::primaryArtistKey)
        .take(SEED_LIMIT)
}

/** The account's recent plays, most-heard artists first — ArchiveTune's remote history seeds. */
private suspend fun loadRemoteQuickPickSeeds(limit: Int): List<QuickPickSeed> {
    val plays = runCatching {
        app.myspoti.host.android.MyspotiRuntime.api.recents.recentEntries(0, limit).items
    }.getOrElse {
        if (it is CancellationException) throw it
        emptyList()
    }
    val songs = plays
        .filter { it.music && it.item.kind == app.myspoti.api.MediaKind.TRACK }
        .mapNotNull { entry ->
            val item = entry.item
            val id = item.uri.substringAfterLast(':')
            if (id.length != SPOTIFY_TRACK_ID_LENGTH || item.title.isBlank()) null
            else Triple(id, item, item.subtitle.orEmpty())
        }
    val artistFrequency = songs
        .flatMap { (_, _, artist) -> artist.split(", ").map { it.trim().lowercase(Locale.ROOT) } }
        .groupingBy { it }
        .eachCount()
    return songs
        .distinctBy { (id, _, _) -> id }
        .sortedByDescending { (_, _, artist) ->
            artist.split(", ").maxOfOrNull { artistFrequency[it.trim().lowercase(Locale.ROOT)] ?: 0 } ?: 0
        }
        .map { (id, item, artist) ->
            QuickPickSeed(
                id = id,
                title = item.title,
                artistNames = artist.split(", ").map { it.trim() }.filter { it.isNotBlank() },
                artistIds = emptyList(),
            )
        }
        .take(limit)
}

/** Keeps only real, different tracks: playable, named, with an artist, and not the seed itself. */
private fun List<SongsModel>.validRecommendationsFor(seedSongId: String): List<SongsModel> =
    asSequence()
        .filter { it.isRecommendationTrack() && it.spotifyTrackId != seedSongId }
        .distinctBy { it.spotifyTrackId }
        .toList()

/**
 * A seed's related songs: its song radio first (ArchiveTune's next/related call),
 * a search for the seed's title and artist when the radio answers nothing.
 */
private suspend fun loadRelatedSongs(seed: QuickPickSeed): Result<List<SongsModel>> {
    val radioResult = runCatching { Graph.api.getRecommendations(listOf(seed.id)) }
    radioResult.exceptionOrNull()?.let { if (it is CancellationException) throw it }
    val radioSongs = radioResult.getOrDefault(emptyList()).validRecommendationsFor(seed.id)
    if (radioSongs.isNotEmpty()) return Result.success(radioSongs)

    val searched = runCatching {
        Graph.api.searchTracks(seed.searchQuery).first { it is Response.Success || it is Response.Error }
    }.getOrNull()
    val searchedSongs = (searched as? Response.Success)?.data.orEmpty().validRecommendationsFor(seed.id)
    if (searchedSongs.isNotEmpty()) return Result.success(searchedSongs)

    return radioResult.fold(
        onSuccess = { Result.success(emptyList()) },
        onFailure = { Result.failure(it) },
    )
}

/** The liked songs' track ids: the library ArchiveTune excludes from its picks. */
private suspend fun loadLibrarySongIds(): Set<String> =
    runCatching { Api.LikedCache.loadOnce().await().orEmpty() }
        .getOrDefault(emptyList())
        .mapTo(HashSet()) { it.spotifyTrackId }
        .filterTo(HashSet()) { it.isNotBlank() }

/** The picks shown on earlier loads, kept on the phone so each load rotates in unseen songs. */
private object QuickPicksSeen {
    private fun prefs(context: Context) = context.getSharedPreferences(SEEN_PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): Set<String> =
        prefs(context).getStringSet(SEEN_KEY, emptySet()).orEmpty()

    fun add(context: Context, ids: Collection<String>) {
        val merged = (load(context).toList() + ids).takeLast(SEEN_KEEP).toSet()
        prefs(context).edit().putStringSet(SEEN_KEY, merged).apply()
    }
}

private data class QuickPickCandidate(
    val song: SongsModel,
    val firstSeenIndex: Int,
    var sourceCount: Int = 0,
    var score: Int = 0,
)

/**
 * ArchiveTune's personalized Quick Picks, unchanged in its scoring: every candidate
 * gains 100 per still-following seed plus its place in that seed's list, and 80
 * more when one of its artists is a seed artist; songs several seeds agree on rank
 * first. The result is a shuffled slice of the top of that ranking, unseen songs
 * ahead of the ones already shown. Empty history means an empty result here too:
 * nothing is substituted.
 */
suspend fun loadPersonalizedQuickPicks(
    context: Context,
    excludedSongIds: Set<String> = emptySet(),
    limit: Int = DEFAULT_RESULT_LIMIT,
): Result<List<SongsModel>> = runCatching {
    val seeds = loadQuickPickSeeds()
    if (seeds.isEmpty()) return@runCatching emptyList()

    val relatedResults = coroutineScope {
        seeds.map { seed -> async { loadRelatedSongs(seed) } }.awaitAll()
    }
    relatedResults.firstNotNullOfOrNull { it.exceptionOrNull() as? CancellationException }
        ?.let { throw it }
    val successfulResults = relatedResults.mapNotNull { it.getOrNull() }
    if (successfulResults.isEmpty()) {
        relatedResults.firstNotNullOfOrNull { it.exceptionOrNull() }?.let { throw it }
        return@runCatching emptyList()
    }

    val seedSongIds = seeds.mapTo(HashSet(), QuickPickSeed::id)
    val seedArtistIds = seeds.flatMapTo(HashSet(), QuickPickSeed::artistIds)
    val seedArtistNames = seeds.flatMap { it.artistNames }.mapTo(HashSet()) { it.lowercase(Locale.ROOT) }
    val librarySongIds = loadLibrarySongIds()
    val candidates = LinkedHashMap<String, QuickPickCandidate>()
    successfulResults.forEachIndexed { seedIndex, songs ->
        songs.distinctBy { it.spotifyTrackId }.take(RELATED_SONG_LIMIT).forEachIndexed { songIndex, song ->
            val trackId = song.spotifyTrackId
            if (trackId !in seedSongIds && trackId !in librarySongIds) {
                val artistAffinity = if (
                    song.artistIds.any { it in seedArtistIds } ||
                    song.singer.split(", ").any { it.trim().lowercase(Locale.ROOT) in seedArtistNames }
                ) ARTIST_AFFINITY_SCORE else 0
                val seedWeight = (seeds.size - seedIndex) * SEED_WEIGHT
                val positionWeight = RELATED_SONG_LIMIT - songIndex
                val candidate = candidates.getOrPut(trackId) {
                    QuickPickCandidate(song = song, firstSeenIndex = candidates.size)
                }
                candidate.sourceCount += 1
                candidate.score += seedWeight + positionWeight + artistAffinity
            }
        }
    }

    val rankedSongs = candidates.values
        .sortedWith(
            compareByDescending<QuickPickCandidate> { it.sourceCount }
                .thenByDescending { it.score }
                .thenBy { it.firstSeenIndex },
        )
        .map { it.song }
    val excluded = excludedSongIds + QuickPicksSeen.load(context)
    val unseenSongs = rankedSongs.filterNot { it.spotifyTrackId in excluded }
    val previousSongs = rankedSongs.filter { it.spotifyTrackId in excluded }
    val rotationPool = unseenSongs.take(limit * ROTATION_POOL_MULTIPLIER).shuffled()
    (rotationPool + previousSongs.shuffled()).take(limit).also { picks ->
        if (picks.isNotEmpty()) QuickPicksSeen.add(context, picks.map { it.spotifyTrackId })
    }
}
