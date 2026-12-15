// Starts the system Chrome (or Edge/Chromium) with a SUNAA-owned profile and a debug port,
// so the desktop app can drive the Web Player page through :host-cdp without the user
// learning any Chrome flags. The user signs in once inside that Chrome window; the session
// then lives in the profile folder and the app reuses it on later runs.
package com.iamyuvraj0.sunaa.desktop

import java.io.File
import java.net.ServerSocket

/** Where SUNAA keeps its desktop state: %LOCALAPPDATA%\SUNAA on Windows, ~/.local/share/SUNAA elsewhere. */
object DesktopPaths {
    val home: File = run {
        val localAppData = System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() }
        when {
            localAppData != null -> File(localAppData, "SUNAA")
            System.getProperty("os.name").lowercase().contains("win") -> File(System.getProperty("user.home"), "AppData/Local/SUNAA")
            else -> File(System.getProperty("user.home"), ".local/share/SUNAA")
        }.apply { mkdirs() }
    }

    /** The Chrome profile that holds the Spotify sign-in for this install. */
    val chromeProfile: File = File(home, "chrome-profile").apply { mkdirs() }

    /** A stable per-install device id, so Spotify sees one device across launches. */
    val deviceId: String by lazy {
        val file = File(home, "device-id.txt")
        val existing = if (file.isFile) runCatching { file.readText().trim() }.getOrNull() else null
        existing?.takeIf { it.length >= 8 } ?: java.util.UUID.randomUUID().toString()
            .also { runCatching { file.writeText(it) } }
    }
}

private fun freePort(): Int =
    // Bind only to 127.0.0.1, never 0.0.0.0: a wildcard listen socket makes Windows
    // Firewall prompt the user on first launch. Loopback needs no firewall rule.
    ServerSocket(0, 50, java.net.InetAddress.getByName("127.0.0.1")).use { it.localPort }

/**
 * Finds a browser binary: Chrome first, then the Chromium flavours, then Edge.
 * Returns null when none is installed (the UI then tells the user what to install).
 */
fun findBrowser(): String? {
    val os = System.getProperty("os.name").lowercase()
    val candidates = when {
        os.contains("win") -> listOf(
            "C:/Program Files/Google/Chrome/Application/chrome.exe",
            "C:/Program Files (x86)/Google/Chrome/Application/chrome.exe",
            listOf(System.getenv("LOCALAPPDATA"), "Google", "Chrome", "Application", "chrome.exe").joinToString("/") { it.orEmpty() },
            "C:/Program Files/Microsoft/Edge/Application/msedge.exe",
            "C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe",
        )
        os.contains("mac") -> listOf(
            "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
            "/Applications/Microsoft Edge.app/Contents/MacOS/Microsoft Edge",
            "/Applications/Chromium.app/Contents/MacOS/Chromium",
        )
        else -> listOf(
            "/usr/bin/google-chrome", "/usr/bin/google-chrome-stable", "/usr/bin/chromium",
            "/usr/bin/chromium-browser", "/usr/bin/microsoft-edge", "/usr/bin/brave-browser",
        )
    }
    return candidates.firstOrNull { it.isNotBlank() && File(it).exists() }
}

/**
 * Starts the browser with [DesktopPaths.chromeProfile] and a free debug port, already on the
 * Web Player page. Returns the CDP endpoint (`http://127.0.0.1:<port>`).
 */
fun launchBrowser(): String {
    val browser = findBrowser()
        ?: error("No Chrome/Chromium/Edge found. Install Google Chrome, then start SUNAA again.")
    val port = freePort()
    val args = listOf(
        browser,
        "--user-data-dir=${DesktopPaths.chromeProfile.absolutePath}",
        "--remote-debugging-port=$port",
        "--remote-debugging-address=127.0.0.1",
                "--no-first-run",
        "--no-default-browser-check",
        // Newer Chrome refuses the debug port on the default profile dir; ours is dedicated,
        // but the flag is what keeps the endpoint reachable at all on current builds.
        "--remote-allow-origins=*",
        "--window-size=1280,860",
        "https://open.spotify.com/",
    )
    ProcessBuilder(args).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start()
    // Wait until the debugging endpoint answers, so CdpHost.connect finds its tab at once.
    val deadline = System.currentTimeMillis() + 30_000
    while (System.currentTimeMillis() < deadline) {
        try {
            val conn = java.net.URL("http://127.0.0.1:$port/json/version").openConnection() as java.net.HttpURLConnection
            conn.connectTimeout = 1_000
            conn.readTimeout = 1_000
            if (conn.responseCode == 200) return "http://127.0.0.1:$port"
        } catch (_: Exception) {
            Thread.sleep(250)
        }
    }
    error("Chrome started but its debug port did not open. Close any SUNAA Chrome window and try again.")
}
