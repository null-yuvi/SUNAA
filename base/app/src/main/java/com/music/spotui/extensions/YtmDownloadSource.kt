package com.music.spotui.extensions

import app.myspoti.api.Track
import app.myspoti.extensions.DownloadFile
import app.myspoti.extensions.TrackInfo
import com.music.spotui.di.YtmRuntime
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.jsonArray

/**
 * The built-in download source: YouTube Music, through the same signed-in session that plays
 * songs. It matches the song in YouTube Music's catalogue (the same sure-match the audio source
 * uses), then asks the player for an audio-only address and offers it as a download file
 * (AAC in MP4, itag 140; Opus is never offered — the download store keeps files only as M4A or
 * MP3, and an Opus-in-WebM file would not open in every player).
 */
object YtmDownloadSource {

    /** Outcome of asking [YtmDownloadSource] for one song. */
    sealed interface Result {
        /** The song is on YouTube Music: its download files, best first. */
        data class Files(val files: List<DownloadFile>) : Result
        /** No sure match in YouTube Music's catalogue (or the player gave no usable address). */
        object NotFound : Result
        /** The session is signed out: downloading needs the YouTube Music sign-in. */
        object SignInNeeded : Result
        /** The session could not answer now (network, a player failure): worth trying again. */
        data class Unavailable(val detail: String? = null) : Result
    }

    private val search: suspend (String) -> List<Track> =
        { YtmRuntime.account.metadata.tracks(it, 0, 20).items }

    suspend fun files(track: TrackInfo): Result {
        if (track.kind != "track" || track.title.isBlank()) return Result.NotFound
        if (!YtmRuntime.refreshSession()) return Result.SignInNeeded
        // The song as the catalogue has it: the sure match first, then the closest title (a
        // remaster, a compilation copy, a clip a few seconds longer). Two searches at most:
        // with the artist, then the title alone when the first found nothing.
        val song = runCatching {
            val withArtist = search(listOfNotNull(track.title, track.artist.takeIf { it.isNotBlank() }).joinToString(" "))
            YtmAudioMatch.choose(track, withArtist, lenient = true)
                ?: YtmAudioMatch.choose(track, search(track.title), lenient = true)
        }.getOrElse { e -> return Result.Unavailable(e.message) } ?: return Result.NotFound
        val videoId = song.uri.takeIf { it.startsWith("ytmusic:track:") }
            ?.removePrefix("ytmusic:track:")?.takeIf(app.myspoti.ytmusic.Ytm::isVideoId) ?: return Result.NotFound
        val answer = runCatching { YtmRuntime.account.api.playerStream(videoId) }
            .getOrElse { e -> return Result.Unavailable(e.message) } ?: return Result.NotFound
        val file = audioFile(answer) ?: return Result.NotFound
        return Result.Files(listOf(file))
    }

    /** The best AAC audio-only format with a plain `url` in a player answer, as a download file. */
    private fun audioFile(player: JsonObject): DownloadFile? {
        val streaming = player["streamingData"] as? JsonObject ?: return null
        val formats = streaming["adaptiveFormats"]?.jsonArray.orEmpty()
        val best = formats.mapNotNull { e -> e as? JsonObject ?: run { return@mapNotNull null } }
            .filter { (it["mimeType"] as? JsonPrimitive)?.contentOrNull?.startsWith("audio/mp4") == true }
            .filter { (it["url"] as? JsonPrimitive)?.contentOrNull?.startsWith("https://") == true }
            .maxByOrNull { (it["bitrate"] as? JsonPrimitive)?.longOrNull ?: 0L } ?: return null
        val url = (best["url"] as? JsonPrimitive)?.contentOrNull ?: return null
        return DownloadFile(
            url = url, manifest = null, headers = emptyMap(), format = "m4a",
            bitDepth = null, sampleRate = null,
            sizeHint = (best["contentLength"] as? JsonPrimitive)?.longOrNull,
            provider = "YouTube Music", isrcMatched = false,
        )
    }
}
