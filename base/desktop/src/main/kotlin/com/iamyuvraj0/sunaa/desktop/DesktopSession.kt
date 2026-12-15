// Owns the desktop playback session: launches Chrome, connects the CDP host, builds the
// shared Spotify API (:api-spotify) and keeps the bridge injected after each page load.
// Everything here is desktop-only; no shared module changes.
package com.iamyuvraj0.sunaa.desktop

import app.myspoti.host.cdp.CdpBrowser
import app.myspoti.host.cdp.CdpHost
import app.myspoti.spotify.SpotifyApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date

enum class SessionStage { STARTING_CHROME, WAITING_SIGN_IN, CONNECTING, READY, FAILED }

class DesktopSession(
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val _stage = MutableStateFlow(SessionStage.STARTING_CHROME)
    val stage: StateFlow<SessionStage> = _stage

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _api = MutableStateFlow<SpotifyApi?>(null)
    val api: StateFlow<SpotifyApi?> = _api

    private var host: CdpHost? = null
    private var endpoint: String? = null
    private var loops: List<Job> = emptyList()

    private val logFile: File = File(DesktopPaths.home, "desktop.log")
    private val stamp = SimpleDateFormat("HH:mm:ss.SSS")

    private fun log(line: String) {
        runCatching {
            synchronized(this) {
                logFile.appendText("${stamp.format(Date())} $line\n")
            }
        }
    }

    fun start() {
        scope.launch {
            try {
                _stage.value = SessionStage.STARTING_CHROME
                val ep = withContext(Dispatchers.IO) { launchBrowser() }
                endpoint = ep
                log("chrome up at $ep")

                _stage.value = SessionStage.CONNECTING
                val cdp = CdpHost.connect(ep)
                host = cdp
                val spotify = SpotifyApi(
                    host = cdp,
                    scope = scope,
                    deviceId = DesktopPaths.deviceId,
                )
                _api.value = spotify
                spotify.bridge.logger = { log("bridge: $it") }

                // Two keepers, both desktop-side only:
                // 1) re-inject the bridge promptly after every page load (sign-in redirects,
                //    reloads), as the Android host does from onPageFinished;
                // 2) a poll that re-injects anyway and decides "signed in" — a load event
                //    missed between two injections (no replay on the load flow), a sign-in
                //    that finished in another tab, or a bridge that came up anonymously on
                //    the landing page must never strand the UI on the waiting screen, nor
                //    open the app for an anonymous page. READY only when the page is ready
                //    AND its token belongs to a signed-in user (as MyspotiRuntime does).
                val loadLoop = scope.launch {
                    while (isActive) {
                        try {
                            cdp.awaitLoad()
                            runCatching { spotify.onPageLoaded() }
                                .onFailure { log("load inject failed: ${it.message}") }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            log("load loop: ${e.message}")
                            delay(500)
                        }
                    }
                }
                val pollLoop = scope.launch {
                    var waitedMs = 0L
                    while (isActive && _stage.value != SessionStage.READY) {
                        val readyNow = spotify.ready.value
                        var signed = false
                        if (readyNow) {
                            signed = withTimeoutOrNull(4_000) {
                                runCatching { spotify.isSignedIn() }.getOrDefault(false)
                            } ?: false
                        }
                        if (readyNow && signed) {
                            log("page ready and signed in after ${waitedMs / 1000} s")
                            _stage.value = SessionStage.READY
                            break
                        }
                        if (_stage.value != SessionStage.WAITING_SIGN_IN) _stage.value = SessionStage.WAITING_SIGN_IN
                        // Keep the bridge in the current page; idempotent (a page that already
                        // has it only re-announces when the host is not ready).
                        withTimeoutOrNull(5_000) { runCatching { spotify.onPageLoaded() } }
                        // Signed in (the sp_dc cookie is in the profile) but our page is not
                        // the player yet (still on the sign-in page, or sign-in finished in
                        // another tab): send this page to the player; the load loop and the
                        // next injects then bring the bridge up there.
                        if (!readyNow && cookieSignedIn()) {
                            runCatching {
                                cdp.evaluate("if (location.href.startsWith('https://accounts.spotify.com')) location.href = 'https://open.spotify.com/';")
                            }
                        }
                        if (waitedMs % 10_000L == 0L) {
                            log("poll ${waitedMs / 1000} s: ready=$readyNow signedHint=${spotify.signedInHint()} cookie=${cookieSignedIn()} targets=${targetUrls()}")
                        }
                        delay(POLL_MS)
                        waitedMs += POLL_MS
                    }
                }
                loops = listOf(loadLoop, pollLoop)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log("start failed: ${e.stackTraceToString()}")
                _error.value = e.message ?: e.javaClass.simpleName
                _stage.value = SessionStage.FAILED
            }
        }
    }

    /** True when the SUNAA Chrome profile holds Spotify's session cookie (names only, see [CdpBrowser]). */
    private suspend fun cookieSignedIn(): Boolean {
        val ep = endpoint ?: return false
        return runCatching { CdpBrowser.cookieNames(ep, "spotify.com") }.getOrNull()?.contains("sp_dc") == true
    }

    /** The open tabs' URLs, for the log line: shows which page the browser is actually on. */
    private suspend fun targetUrls(): String = withContext(Dispatchers.IO) {
        val ep = endpoint ?: return@withContext "?"
        runCatching {
            val text = java.net.URL("$ep/json/list").readText()
            Regex("\"url\":\\s*\"([^\"]+)\"").findAll(text).map { it.groupValues[1] }.distinct().joinToString(", ")
        }.getOrDefault("?")
    }

    /** Re-runs the whole start sequence (used by the error screen's Retry button). */
    fun retry() {
        loops.forEach { it.cancel() }
        loops = emptyList()
        _error.value = null
        _stage.value = SessionStage.STARTING_CHROME
        host?.close()
        host = null
        endpoint = null
        _api.value = null
        start()
    }

    fun close() {
        loops.forEach { it.cancel() }
        host?.close()
        scope.cancel()
    }

    private companion object {
        const val POLL_MS = 2_000L
    }
}
