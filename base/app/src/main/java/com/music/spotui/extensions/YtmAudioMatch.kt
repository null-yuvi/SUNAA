package com.music.spotui.extensions

import app.myspoti.api.Track
import app.myspoti.catalog.Match
import app.myspoti.extensions.TrackInfo

/** Only song-catalog results enter this gate, never arbitrary YouTube videos. */
internal object YtmAudioMatch {

    /**
     * The catalogue copy of [wanted], or null.
     *
     * [lenient] is for downloads: the sure match is taken when there is one, else the closest
     * song by title and artist. YouTube Music often holds a remaster, a compilation copy or a
     * clip a few seconds longer than Spotify's, which the sure match refuses; a download of the
     * same song is still wanted then.
     */
    fun choose(wanted: TrackInfo, candidates: List<Track>, lenient: Boolean = false): Track? {
        val sure = candidates.asSequence()
            .filter { it.playable && it.durationMs > 0 && wanted.durationMs > 0 }
            .filter { Match.artistFit(wanted.artist, it.artists.map { artist -> artist.name }) >= 0.85 }
            .map { it to Match.score(wanted.title, wanted.artist, wanted.durationMs, it) }
            .filter { it.second >= Match.SURE }
            .maxByOrNull { it.second }?.first
        if (sure != null || !lenient) return sure
        val title = Match.title(wanted.title)
        return candidates.asSequence()
            .filter { it.playable && it.durationMs > 0 }
            .filter { Match.artistFit(wanted.artist, it.artists.map { artist -> artist.name }) >= 0.5 }
            .map { it to Match.similar(title, Match.title(it.name)) }
            .filter { it.second >= 0.5 }
            .maxByOrNull { it.second }?.first
    }
}
