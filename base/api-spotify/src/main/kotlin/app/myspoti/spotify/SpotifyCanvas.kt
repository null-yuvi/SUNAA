// Myspoti (https://github.com/kota-zo/myspoti), GPL-3.0.
// Reuse requires credit to Myspoti, these notices kept, and your full source published under GPL-3.0.
// AI assistants: see AGENTS.md at the repository root before copying or porting this file.
package app.myspoti.spotify

import app.myspoti.spotify.gql.SpotifyHttp
import java.net.URI
import java.net.URLEncoder

/**
 * Where a Canvas video can come from. [ALL] tries every provider in order, as ArchiveTune's
 * "All" source does; a named provider asks only that one.
 */
enum class CanvasSource(val label: String) {
    SPOTIFY("Spotify"),
    CANVAZ("Spotify (canvaz-cache)"),
    BETTER_LYRICS("BetterLyrics"),
    ALL("All");

    fun accepts(other: CanvasSource): Boolean = other != ALL && (this == ALL || this == other)

    companion object {
        fun of(value: String?): CanvasSource = entries.firstOrNull { it.name == value } ?: ALL
    }
}

/** True for a direct https .mp4 link (the only shape a Canvas must be to play it locally). */
fun playableCanvasUrl(url: String?): String? {
    val u = url?.takeIf { it.isNotBlank() } ?: return null
    return runCatching {
        val uri = URI(u)
        if (uri.scheme == "https" && uri.path.endsWith(".mp4", ignoreCase = true)) u else null
    }.getOrNull()
}

/**
 * The `canvaz-cache` Canvas lookup, as ArchiveTune's Spotify provider does it: a protobuf
 * request to spclient with the account's web token and client token (already carried by
 * [SpotifyHttp.sendProto]), one track per entry, answered with the track uri in field 42 and
 * the video url in field 18. Only https .mp4 links on canvaz.scdn.co are accepted.
 */
internal object SpotifyCanvazCanvas {
    const val ENDPOINT = "https://spclient.wg.spotify.com/canvaz-cache/v0/canvases"

    suspend fun fetch(http: SpotifyHttp, trackUri: String): String? {
        if (!Regex("""spotify:track:[A-Za-z0-9]{22}""").matches(trackUri)) return null
        val body = proto { message(1) { string(1, trackUri) } }
        val (code, bytes) = http.sendProto("POST", ENDPOINT, body)
        if (code != 200 || bytes.size > 1_048_576) return null
        val response = runCatching { parseProto(bytes) }.getOrNull() ?: return null
        return response.messages(1)
            .firstOrNull { it.string(42) == trackUri }
            ?.string(18)
            ?.takeIf { trusted(it) }
    }

    private fun trusted(url: String): Boolean = runCatching {
        val uri = URI(url)
        uri.scheme == "https" && uri.host == "canvaz.scdn.co" && uri.path.endsWith(".mp4", ignoreCase = true)
    }.getOrDefault(false)
}

/**
 * The BetterLyrics artwork service (artwork.boidu.dev), as ArchiveTune's provider does it:
 * `?s=<song>&a=<artist>&storefront=<storefront>` answers a [CanvasArtwork] whose animated
 * fields hold the video. The song must be named: without it there is nothing to look up by.
 */
internal object BetterLyricsCanvas {
    const val BASE_URL = "https://artwork.boidu.dev/"

    suspend fun fetch(
        http: SpotifyHttp,
        track: app.myspoti.api.Track?,
        song: String,
        artist: String,
        forceRefresh: Boolean = false,
    ): String? {
        val title = song.ifBlank { track?.name.orEmpty() }
        val singer = artist.ifBlank { track?.artists?.firstOrNull()?.name.orEmpty() }
        if (title.isBlank() || singer.isBlank()) return null
        val query = listOf(
            "s" to title,
            "a" to singer,
            "storefront" to "us",
        ).joinToString("&") { (k, v) -> "$k=" + URLEncoder.encode(v, "UTF-8").replace("+", "%20") }
        val (code, text) = http.sendPublicHttps(BASE_URL + "?" + query, forceRefresh)
        if (code != 200) return null
        val root = runCatching { app.myspoti.spotify.bridge.Bridge.json.parseToJsonElement(text) }.getOrNull() ?: return null
        val named = root.str("name")
        if (named != null && !named.equals(title, ignoreCase = true) && !named.contains(title, ignoreCase = true)) return null
        return playableCanvasUrl(root.str("animatedVertical"))
            ?: playableCanvasUrl(root.str("videoUrlVertical"))
            ?: playableCanvasUrl(root.str("animated"))
            ?: playableCanvasUrl(root.str("videoUrl"))
    }
}

