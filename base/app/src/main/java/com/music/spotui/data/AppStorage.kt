package com.music.spotui.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.music.spotui.di.Graph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Settings > Storage: what the app keeps on the phone, its three caches and the downloads. Each
 * kind of space has its own limit, and every limit can be "Unlimited" (0):
 *
 * - the streaming cache ([com.music.spotui.di.SongPlayer.mediaCache]): songs streamed from the
 *   internet, and the AutoMix analyses;
 * - the Canvas cache ([com.music.spotui.di.SongPlayer.canvasCache]): the looping videos;
 * - the cover cache (Glide's disk cache): album and playlist covers;
 * - the Offline Song Cache: the downloads ([com.music.spotui.data.offline.OfflineStore]), the
 *   oldest ones removed when the limit is reached.
 */
object AppStorage {
    private const val PREFS = "myspoti_prefs"
    private const val KEY_MEDIA_MB = "media_cache_mb"
    private const val KEY_SONG_MB = "song_cache_mb"
    private const val KEY_CANVAS_MB = "canvas_cache_mb"
    private const val KEY_COVER_MB = "cover_cache_mb"
    private const val MEDIA_DEFAULT_MB = 256
    private const val CANVAS_DEFAULT_MB = 256
    private const val COVER_DEFAULT_MB = 150

    /** No limit: 0 in a choice, and the value stored. */
    const val UNLIMITED_MB = 0

    /** The size kept for a limit of 0: large enough that nothing is evicted in practice. */
    private const val UNLIMITED_BYTES = 512L * 1024 * 1024 * 1024

    /** The sizes offered for every cache, in MB; 0 is "Unlimited". */
    val CACHE_CHOICES = listOf(64, 256, 512, 1024, 2048, UNLIMITED_MB)

    /** The streaming cache's choices, kept for the places that name them. */
    val MEDIA_CACHE_CHOICES = CACHE_CHOICES

    private fun pref(key: String, def: Int) =
        Graph.app.getSharedPreferences(PREFS, 0).getInt(key, def).takeIf { it >= 0 } ?: def

    private fun save(key: String, mb: Int) {
        Graph.app.getSharedPreferences(PREFS, 0).edit().putInt(key, mb).apply()
    }

    private fun bytesOf(mb: Int): Long = if (mb <= UNLIMITED_MB) UNLIMITED_BYTES else mb * 1024L * 1024

    // ── Streaming cache (songs played from the internet)

    var mediaCacheMb by mutableStateOf(pref(KEY_MEDIA_MB, MEDIA_DEFAULT_MB))
        private set

    /** The size the open cache was given (null before its first use): the cache is sized once, so a change applies at the next start. */
    var mediaCacheMbOpen by mutableStateOf<Int?>(null)
        private set

    fun chooseMediaCacheMb(mb: Int) {
        mediaCacheMb = mb
        save(KEY_MEDIA_MB, mb)
    }

    /** The streaming cache limit was changed while its cache is open: its size applies at the next start. */
    fun mediaCacheRestartNeeded(): Boolean = mediaCacheMbOpen?.let { it != mediaCacheMb } == true

    /** The streaming cache's limit in bytes, read once when the cache is opened. */
    fun mediaCacheLimit(): Long = mediaCacheMb.also { mediaCacheMbOpen = it }.let(::bytesOf)

    // ── Canvas cache (the looping videos)

    var canvasCacheMb by mutableStateOf(pref(KEY_CANVAS_MB, CANVAS_DEFAULT_MB))
        private set

    var canvasCacheMbOpen by mutableStateOf<Int?>(null)
        private set

    fun chooseCanvasCacheMb(mb: Int) {
        canvasCacheMb = mb
        save(KEY_CANVAS_MB, mb)
    }

    fun canvasCacheRestartNeeded(): Boolean = canvasCacheMbOpen?.let { it != canvasCacheMb } == true

    /** The Canvas cache's limit in bytes, read once when its cache is opened. */
    fun canvasCacheLimit(): Long = canvasCacheMb.also { canvasCacheMbOpen = it }.let(::bytesOf)

    // ── Cover art cache (Glide)

    var coverCacheMb by mutableStateOf(pref(KEY_COVER_MB, COVER_DEFAULT_MB))
        private set

    fun chooseCoverCacheMb(mb: Int) {
        coverCacheMb = mb
        save(KEY_COVER_MB, mb)
    }

    /** Glide's disk cache size in bytes (read once, when Glide is set up). */
    fun coverCacheLimit(): Long = bytesOf(coverCacheMb)

    // ── Offline Song Cache (the downloads)

    /** 0 = Unlimited: what the app had before this setting existed, so it stays the default. */
    var songCacheMb by mutableStateOf(pref(KEY_SONG_MB, UNLIMITED_MB))
        private set

    fun chooseSongCacheMb(mb: Int) {
        songCacheMb = mb
        save(KEY_SONG_MB, mb)
        // A smaller limit applies at once, not only after the next download.
        if (!songCacheUnlimited()) {
            app.myspoti.host.android.MyspotiRuntime.scope.launch { runCatching { trimSongCache() } }
        }
    }

    /** True when downloads have no limit (the default). */
    fun songCacheUnlimited(): Boolean = songCacheMb <= UNLIMITED_MB

    /** The Offline Song Cache's limit in bytes; only meaningful when [songCacheUnlimited] is false. */
    fun songCacheLimit(): Long = bytesOf(songCacheMb)

    /**
     * Keeps the downloads under the Offline Song Cache's limit: the oldest songs are removed
     * first. Nothing happens while the setting is Unlimited.
     */
    suspend fun trimSongCache() {
        if (songCacheUnlimited()) return
        val limit = songCacheLimit()
        var total = com.music.spotui.data.offline.OfflineStore.totalBytes()
        if (total <= limit) return
        for (track in com.music.spotui.data.offline.OfflineStore.tracks.values.sortedBy { it.addedAt }) {
            if (total <= limit) break
            total -= track.bytes
            com.music.spotui.data.offline.OfflineStore.remove(track.trackId)
        }
    }

    // ── Session and cleanup

    var clearMediaOnNewSession by mutableStateOf(
        Graph.app.getSharedPreferences(PREFS, 0).getBoolean("clear_media_on_new_session", false))
        private set

    fun chooseClearMediaOnNewSession(on: Boolean) {
        clearMediaOnNewSession = on
        Graph.app.getSharedPreferences(PREFS, 0).edit().putBoolean("clear_media_on_new_session", on).apply()
    }

    /** What each part takes, in bytes. */
    class Usage(val media: Long, val canvas: Long, val automix: Long, val images: Long) {
        val caches get() = media + canvas + automix + images
    }

    suspend fun usage(context: Context): Usage = withContext(Dispatchers.IO) {
        Usage(
            media = size(File(context.cacheDir, "media")),
            canvas = size(File(context.cacheDir, "canvas")),
            automix = runCatching { com.music.spotui.automix.AutoMix.cacheBytes() }.getOrDefault(0L),
            images = size(File(context.cacheDir, com.bumptech.glide.load.engine.cache.DiskCache.Factory.DEFAULT_DISK_CACHE_DIR)),
        )
    }

    /** Empties the four caches; downloads are kept. The covers in memory are dropped too, on the main thread. */
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    suspend fun clearCaches(context: Context) {
        withContext(Dispatchers.IO) {
            // Through the cache itself: it keeps an index of its files (a video playing finishes from its buffer).
            runCatching {
                val media = com.music.spotui.di.SongPlayer.mediaCache(context.applicationContext)
                media.keys.toList().forEach { runCatching { media.removeResource(it) } }
            }
            runCatching {
                val canvas = com.music.spotui.di.SongPlayer.canvasCache(context.applicationContext)
                canvas.keys.toList().forEach { runCatching { canvas.removeResource(it) } }
            }
            runCatching { com.music.spotui.automix.AutoMix.clearCache() }
            runCatching { com.bumptech.glide.Glide.get(context).clearDiskCache() }
        }
        withContext(Dispatchers.Main) { runCatching { com.bumptech.glide.Glide.get(context).clearMemory() } }
    }

    /**
     * Clears only the streaming cache (the Cached page's button). Downloads and local files are
     * never touched. A song playing now keeps playing from its buffer; its cache starts again.
     */
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    suspend fun clearMediaCache(context: Context) {
        withContext(Dispatchers.IO) {
            runCatching {
                val media = com.music.spotui.di.SongPlayer.mediaCache(context.applicationContext)
                media.keys.toList().forEach { key -> runCatching { media.removeResource(key) } }
            }
        }
    }

    /**
     * Clears only the Canvas cache. The Canvas page's button names the Canvas videos, while the
     * streaming songs and the covers each have their own clear in Storage.
     */
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    suspend fun clearCanvasCache(context: Context) {
        withContext(Dispatchers.IO) {
            runCatching {
                val canvas = com.music.spotui.di.SongPlayer.canvasCache(context.applicationContext)
                canvas.keys.toList().forEach { key -> runCatching { canvas.removeResource(key) } }
            }
        }
    }

    private fun size(dir: File): Long = runCatching { dir.walk().filter { it.isFile }.sumOf { it.length() } }.getOrDefault(0L)
}
