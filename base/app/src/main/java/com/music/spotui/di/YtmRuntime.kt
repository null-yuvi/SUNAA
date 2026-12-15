package com.music.spotui.di
import app.myspoti.host.android.AppLog

import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.myspoti.api.account.AccountProviders
import app.myspoti.catalog.ApiProvider
import app.myspoti.host.android.HiddenPageHost
import app.myspoti.host.android.MyspotiRuntime
import app.myspoti.ytmusic.Ytm
import app.myspoti.ytmusic.YtmAccount
import com.music.spotui.data.preferences.AccountProviderPref
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * YouTube Music as the account provider ([AccountProviderPref]): its hidden page (the official web
 * app, in a WebView profile of its own), the session the user signs in to in a WebView of Google's
 * own sign-in ([HiddenPageHost.signInView]), and what reads it: the listen sync
 * ([AccountSync]), the library and the metadata provider first in the catalog while signed in. Nothing
 * is made (no WebView) until YouTube Music is chosen as the account or enabled as an audio source. Main thread.
 */
object YtmRuntime {
    private const val PROFILE = "ytmusic"
    @Volatile private var made = false

    val host: HiddenPageHost by lazy {
        made = true
        HiddenPageHost(Graph.app, PROFILE, Ytm.ORIGIN, Ytm.SESSION_URLS,
            if (MyspotiRuntime.isStarted) MyspotiRuntime.host.userAgent else null,
            documentStartScript = app.myspoti.ytmusic.YtmAdBlock.SCRIPT)
    }

    val account: YtmAccount by lazy {
        YtmAccount(
            host, host, MyspotiRuntime.apiHttp, MyspotiRuntime.scope,
            language = { Locale.getDefault().language.ifBlank { "en" } },
            country = { Locale.getDefault().country.takeIf { it.length == 2 } ?: "US" },
        ).also { a -> a.bridge.logger = { line -> AppLog.d("ytmusic $line") } }
    }

    /** The catalog's provider on the user's session (first in the chain while signed in). */
    val metadata: ApiProvider by lazy { ApiProvider(Ytm.PROVIDER, account.metadata, account.metadata) }

    /** Signed in, as the session's cookies said last (for the screens). */
    var signedIn by mutableStateOf(false)
        private set

    /**
     * The sign-in WebView came back signed out (or the user signed out in Settings) while the flag
     * above still said signed in. That dialog read the cookies itself, so it is newer news than a
     * slow fresh read: [refreshSession] waits for it (it clears this), and the download gate reads
     * it before trusting a fresh read.
     */
    var knownSignedOut by mutableStateOf(false)
        private set

    val chosen: Boolean get() = AccountProviderPref.id == AccountProviders.YTMUSIC

    val available: Boolean get() = chosen || com.music.spotui.data.preferences.YtmAudioSourcePref.on

    suspend fun refreshSession(): Boolean {
        // A known signed-out from the dialog stands until a download gate asks it to re-read.
        // Only clear it when the cookies agree, so a slow read never resurrects a signed-out session.
        val ok = account.refreshSignIn()
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) {
            signedIn = ok
            if (ok) knownSignedOut = false
        }
        return ok
    }

    /**
     * [refreshSession] for callers that cannot suspend (the download gate): the cookie header is
     * read on the main thread either way, so this queues that read and returns its word, bounded.
     * The flag is still updated, so screens see the same answer.
     */
    fun refreshSessionBlocking(): Boolean {
        val latch = java.util.concurrent.CountDownLatch(1)
        val result = java.util.concurrent.atomic.AtomicBoolean(false)
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main.immediate).launch {
                result.set(runCatching { refreshSession() }.getOrDefault(false))
                latch.countDown()
            }
        }
        latch.await(3, java.util.concurrent.TimeUnit.SECONDS)
        return result.get()
    }

    /** Refresh either role's session. Only the main YTM account starts listen sync automatically;
     * source playback opens the page on demand and never changes the main account.
     */
    fun startIfChosen() {
        watchSyncSetting()
        if (!available) { if (made && !YtmWebPlayback.active) host.unload(); return }
        window?.get()?.let(host::attach)
        MyspotiRuntime.scope.launch {
            val ok = runCatching { refreshSession() }.getOrDefault(false)
            signedIn = ok
            val sync = chosen && com.music.spotui.data.preferences.ConnectMirrorPref.on
            AppLog.d("ytmusic: ${if (ok) "signed in" else "not signed in"}, listen sync ${if (sync) "on" else "off"}")
            if (ok && sync && !YtmWebPlayback.active && !com.music.spotui.data.DataSaver.active) runCatching { account.open() }
            else if (!sync && !YtmWebPlayback.active && made) host.unload()
            if (chosen) AccountSync.listen.refresh()
        }
    }

    private var watchingSync = false

    /** The listen sync turned on or off in the settings: the page is opened or freed with it. */
    private fun watchSyncSetting() {
        if (watchingSync) return
        watchingSync = true
        MyspotiRuntime.scope.launch {
            androidx.compose.runtime.snapshotFlow { com.music.spotui.data.preferences.ConnectMirrorPref.on }
                .drop(1).collect { if (chosen) startIfChosen() }
        }
    }

    /** The sign-in WebView came back to YouTube Music ([ok]: an account is signed in). Main thread. */
    fun signInFinished(ok: Boolean) {
        // Runs on the main thread (the dialog's WebView callback): set the flags now.
        com.music.spotui.ui.screens.ContextViewModel.clearCache()
        AppLog.d("ytmusic: sign-in ${if (ok) "done" else "left signed out"}")
        signedIn = ok
        knownSignedOut = !ok
        host.flush()
        startIfChosen()
    }

    /** Signs out of YouTube Music on this phone: the sync stops, the session's cookies are deleted. */
    fun signOut() {
        knownSignedOut = true
        YtmWebPlayback.stop()
        com.music.spotui.ui.screens.ContextViewModel.clearCache()
        if (chosen) AccountSync.listen.stop("signed out of YouTube Music")
        com.music.spotui.extensions.ExtensionAudio.forgetAll()
        MyspotiRuntime.scope.launch {
            runCatching { account.signOut() }
            signedIn = false
            if (com.music.spotui.extensions.Extensions.sessionSource.value == com.music.spotui.extensions.BuiltinAudioSources.YTM)
                com.music.spotui.extensions.Extensions.setSessionSource(null)
            host.unload()
            if (chosen) AccountSync.listen.refresh()
        }
    }

    /** The page kept in the activity's window, hidden (see [HiddenPageHost.attach]); only once it exists. */
    fun attach(container: ViewGroup) {
        window = java.lang.ref.WeakReference(container)
        if (available) host.attach(container)
    }

    fun detach(container: ViewGroup) {
        if (window?.get() === container) window = null
        if (made) host.detach(container)
    }

    /** The activity's root the page is kept in, while there is one. */
    private var window: java.lang.ref.WeakReference<ViewGroup>? = null
}
