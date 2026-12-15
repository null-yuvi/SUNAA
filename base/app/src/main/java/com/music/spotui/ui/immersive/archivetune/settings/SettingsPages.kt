/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * The sub-pages of the transplanted ArchiveTune Settings hub that SUNAA did not have:
 * Canvas, Backup and restore, Behavior and Updates. Their layout follows ArchiveTune's own
 * screens (settings/CanvasSettings.kt, BackupAndRestore.kt, PrivacySettings.kt,
 * AppUpdateScreen.kt); every control writes through SUNAA's real implementation.
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.music.spotui.ui.immersive.archivetune.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.myspoti.engine.R
import com.music.spotui.data.AppStorage
import com.music.spotui.data.DataSaver
import com.music.spotui.data.backup.SettingsBackup
import com.music.spotui.ui.immersive.Immersive
import com.music.spotui.ui.immersive.pages.ImmersiveChoiceRow
import com.music.spotui.ui.immersive.pages.ImmersiveGroupRow
import com.music.spotui.ui.immersive.pages.ImmersivePage
import com.music.spotui.ui.immersive.pages.ImmersiveSwitchRow
import com.music.spotui.ui.immersive.pages.immersiveBlock
import com.music.spotui.ui.immersive.pages.immersiveGroup
import com.music.spotui.ui.immersive.sheets.ImmersiveAlertDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Canvas: ArchiveTune's stage card, the source, and the cache, over SUNAA's Canvas.
 *
 * SUNAA plays the Canvas from Spotify's catalogue ([com.music.spotui.data.api.Api.getCanvasUrl]),
 * keeps them in its media cache and stops them with the energy saver; those are the controls
 * here. The source list picks which provider answers (All tries Spotify, then canvaz-cache,
 * then BetterLyrics, as ArchiveTune does); the choice is read at start by the shared client.
 */
@Composable
internal fun CanvasSettingsPage(back: () -> Unit) {
    val ctx = LocalContext.current
    val energy by app.myspoti.power.EnergySettings.state.collectAsStateWithLifecycle()
    val saver = energy.policy.saverEnabled
    val on = energy.canvasEnabled && !saver
    var wifiOnly by remember { mutableStateOf(com.music.spotui.data.preferences.isCanvasWifiOnly(ctx)) }
    var canvasSource by remember { mutableStateOf(com.music.spotui.data.preferences.canvasSourceName(ctx)) }
    var cacheTick by remember { mutableIntStateOf(0) }
    var confirmClear by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val cacheBytes by produceState<Long?>(null, cacheTick) {
        while (true) {
            value = runCatching { AppStorage.usage(ctx).canvas }.getOrNull()
            delay(2_000)
        }
    }

    ImmersivePage(
        title = stringResource(R.string.at_archivetune_canvas),
        subtitle = stringResource(R.string.at_canvas_settings_subtitle),
        onBack = back,
    ) {
        // The stage: on or off, with the state of the network the clips need.
        immersiveBlock("canvas-stage") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(36.dp))
                    .background(if (on) Immersive.Accent.copy(alpha = 0.16f) else Immersive.Raised)
                    .padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(R.drawable.at_motion_photos_on),
                        null,
                        tint = if (on) Immersive.Accent else Immersive.TextSecondary,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_item_canvas_title), style = Immersive.Title)
                        Text(
                            stringResource(
                                when {
                                    saver -> R.string.at_canvas_status_saver
                                    !on -> R.string.at_canvas_status_off
                                    DataSaver.active -> R.string.at_canvas_status_data_saver
                                    else -> R.string.at_canvas_status_on
                                },
                            ),
                            style = Immersive.Subhead,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = on,
                        onCheckedChange = { app.myspoti.power.EnergySettings.setCanvasEnabled(it) },
                        enabled = !saver,
                    )
                }
            }
        }

        immersiveGroup("canvas", footerRes = if (saver) R.string.at_canvas_saver_off else R.string.video_settings_canvas_subtitle) {
            row {
                ImmersiveSwitchRow(
                    title = stringResource(R.string.settings_item_canvas_title),
                    checked = on,
                    enabled = !saver,
                    onChecked = { app.myspoti.power.EnergySettings.setCanvasEnabled(it) },
                    detail = stringResource(R.string.video_settings_canvas_subtitle),
                )
            }
            row {
                ImmersiveSwitchRow(
                    title = stringResource(R.string.canvas_wifi_only),
                    checked = wifiOnly,
                    onChecked = {
                        wifiOnly = it
                        com.music.spotui.data.preferences.setCanvasWifiOnly(ctx, it)
                    },
                    detail = stringResource(R.string.canvas_wifi_only_detail),
                )
            }
        }

        immersiveGroup("canvas-source", headerRes = R.string.at_canvas_source) {
            app.myspoti.spotify.CanvasSource.entries.forEach { src ->
                val labelRes = when (src) {
                    app.myspoti.spotify.CanvasSource.ALL -> R.string.canvas_source_all
                    app.myspoti.spotify.CanvasSource.SPOTIFY -> R.string.canvas_source_spotify
                    app.myspoti.spotify.CanvasSource.CANVAZ -> R.string.canvas_source_canvaz
                    app.myspoti.spotify.CanvasSource.BETTER_LYRICS -> R.string.canvas_source_betterlyrics
                }
                val detailRes = when (src) {
                    app.myspoti.spotify.CanvasSource.ALL -> R.string.canvas_source_all_detail
                    app.myspoti.spotify.CanvasSource.SPOTIFY -> R.string.canvas_source_spotify_detail
                    app.myspoti.spotify.CanvasSource.CANVAZ -> R.string.canvas_source_canvaz_detail
                    app.myspoti.spotify.CanvasSource.BETTER_LYRICS -> R.string.canvas_source_betterlyrics_detail
                }
                row {
                    ImmersiveChoiceRow(
                        title = stringResource(labelRes),
                        detail = stringResource(detailRes),
                        selected = canvasSource == src.name,
                        onClick = {
                            canvasSource = src.name
                            com.music.spotui.data.preferences.setCanvasSourceName(ctx, src.name)
                            runCatching { app.myspoti.host.android.MyspotiRuntime.spotify.extras.sourceFor = { src } }
                            runCatching { com.music.spotui.di.Graph.api.forgetCanvas() }
                        },
                    )
                }
            }
            row {
                ImmersiveGroupRow(
                    title = stringResource(R.string.at_canvas_source_spotify),
                    detail = stringResource(R.string.at_canvas_source_spotify_detail),
                    value = stringResource(
                        if (DataSaver.metered && wifiOnly) R.string.at_canvas_source_wifi else R.string.at_canvas_source_ready,
                    ),
                )
            }
        }

        immersiveGroup(
            "canvas-cache",
            headerRes = R.string.at_canvas_cache,
            footerRes = R.string.at_canvas_cache_limit_detail,
        ) {
            row {
                ImmersiveGroupRow(
                    title = stringResource(R.string.at_canvas_cache_used),
                    value = cacheBytes?.let(::formatBytes) ?: stringResource(R.string.at_loading),
                )
            }
            // The Canvas clips' own limit, in Settings > Storage too; Unlimited is the last choice.
            AppStorage.CACHE_CHOICES.forEach { mb ->
                row {
                    ImmersiveChoiceRow(
                        title = com.music.spotui.ui.screens.cacheSizeLabel(mb),
                        selected = AppStorage.canvasCacheMb == mb,
                        onClick = { AppStorage.chooseCanvasCacheMb(mb) },
                    )
                }
            }
            row {
                ImmersiveGroupRow(
                    title = stringResource(R.string.at_canvas_cache_clear),
                    detail = stringResource(R.string.at_canvas_cache_clear_detail),
                    destructive = true,
                    onClick = { confirmClear = true },
                )
            }
        }
    }

    if (confirmClear) {
        ImmersiveAlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.at_canvas_cache_clear_confirm_title)) },
            text = { Text(stringResource(R.string.at_canvas_cache_clear_confirm_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    scope.launch {
                        runCatching { AppStorage.clearCanvasCache(ctx) }
                        cacheTick++
                        Toast.makeText(ctx, ctx.getString(R.string.at_canvas_cache_cleared), Toast.LENGTH_SHORT).show()
                    }
                }) { Text(stringResource(R.string.at_canvas_cache_clear), color = Immersive.Destructive) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.at_cancel)) }
            },
        )
    }
}

/**
 * Backup and restore: ArchiveTune's page, over SUNAA's preference files.
 *
 * A backup is one JSON file of every preference of the app ([SettingsBackup]). At restore the
 * file is read and checked before anything is written; only then does the user confirm.
 */
@Composable
internal fun BackupRestorePage(back: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<SettingsBackup.Parsed?>(null) }
    var busy by remember { mutableStateOf(false) }

    val create =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            busy = true
            scope.launch {
                val json = runCatching { SettingsBackup.export(ctx) }.getOrNull()
                val ok = json != null && runCatching {
                    ctx.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) } ?: error("no stream")
                }.isSuccess
                busy = false
                Toast.makeText(
                    ctx,
                    ctx.getString(if (ok) R.string.at_backup_written else R.string.at_backup_failed),
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    val open =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            busy = true
            scope.launch {
                val text = runCatching {
                    ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                busy = false
                if (text == null) {
                    Toast.makeText(ctx, ctx.getString(R.string.at_restore_failed), Toast.LENGTH_LONG).show()
                    return@launch
                }
                val checked = SettingsBackup.validate(text)
                checked.fold(
                    onSuccess = { pending = it },
                    onFailure = {
                        Toast.makeText(
                            ctx,
                            ctx.getString(R.string.at_restore_invalid, it.message.orEmpty()),
                            Toast.LENGTH_LONG,
                        ).show()
                    },
                )
            }
        }

    ImmersivePage(
        title = stringResource(R.string.at_backup_restore),
        subtitle = stringResource(R.string.at_settings_backup_restore_subtitle),
        onBack = back,
    ) {
        immersiveGroup("backup", footerRes = R.string.at_backup_contents) {
            row {
                ImmersiveGroupRow(
                    title = stringResource(R.string.at_backup_action),
                    detail = stringResource(R.string.at_backup_action_detail),
                    chevron = true,
                    enabled = !busy,
                    onClick = { create.launch("sunaa-settings-backup.json") },
                )
            }
            row {
                ImmersiveGroupRow(
                    title = stringResource(R.string.at_restore_action),
                    detail = stringResource(R.string.at_restore_action_detail),
                    chevron = true,
                    enabled = !busy,
                    onClick = { open.launch(arrayOf("*/*")) },
                )
            }
        }
        if (busy) {
            immersiveBlock("backup-busy") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Immersive.Accent)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.at_loading), style = Immersive.Subhead)
                }
            }
        }
    }

    pending?.let { parsed ->
        ImmersiveAlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.at_restore_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.at_restore_confirm_text,
                        parsed.keyCount,
                        parsed.fileCount,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    busy = true
                    scope.launch {
                        val written = runCatching { SettingsBackup.restore(ctx, parsed) }.getOrNull()
                        busy = false
                        Toast.makeText(
                            ctx,
                            if (written == null) ctx.getString(R.string.at_restore_failed)
                            else ctx.getString(R.string.at_restore_done, written),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }) { Text(stringResource(R.string.at_restore_action), color = Immersive.Accent) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text(stringResource(R.string.at_cancel)) }
            },
        )
    }
}

/**
 * Updates: ArchiveTune's page over SUNAA's own update check ([com.music.spotui.data.api.UpdateChecker]).
 * A release found opens the app's update card, as the About section does; nothing downloads here.
 */
@Composable
internal fun UpdatesPage(back: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val check = com.music.spotui.data.api.rememberUpdateCheckState(ctx)
    val release = com.music.spotui.updateRelease.value ?: remember { com.music.spotui.data.api.UpdateChecker.known(ctx) }

    ImmersivePage(
        title = stringResource(R.string.at_updates),
        subtitle = stringResource(R.string.at_settings_updates_subtitle),
        onBack = back,
    ) {
        // The app itself: its mark and its version, as the page's head. "v3.0.0", nothing else.
        item(key = "app") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Immersive.Gutter, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_sunaa),
                    contentDescription = null,
                    tint = Immersive.Accent,
                    modifier = Modifier.size(72.dp),
                )
                Text(
                    stringResource(R.string.app_name),
                    style = Immersive.Title,
                    color = Immersive.Text,
                    modifier = Modifier.padding(top = 10.dp),
                )
                Text(
                    "v${app.myspoti.engine.BuildConfig.VERSION_NAME.substringBefore('+')}",
                    style = Immersive.Subhead,
                    color = Immersive.TextSecondary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        immersiveGroup("version") {
            row {
                ImmersiveGroupRow(
                    title = stringResource(R.string.at_updates_current),
                    value = "v${app.myspoti.engine.BuildConfig.VERSION_NAME.substringBefore('+')}",
                )
            }
            row {
                ImmersiveGroupRow(
                    title = stringResource(R.string.at_updates_check),
                    detail = buildString {
                        check.message?.let { appendLine(it) }
                        append(check.lastCheckedText)
                    },
                    detailColor = if (check.isError) Immersive.Destructive else Immersive.TextSecondary,
                    trailing = {
                        if (check.checking) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Immersive.Accent)
                        else IconButton(onClick = { scope.launch { check.run() } }) {
                            Icon(Icons.Rounded.Refresh, stringResource(R.string.settings_update_refresh), tint = Immersive.Accent)
                        }
                    },
                )
            }
            row {
                ImmersiveSwitchRow(
                    title = stringResource(R.string.settings_auto_update_title),
                    checked = com.music.spotui.data.preferences.AutoUpdateCheckPref.on,
                    onChecked = { com.music.spotui.data.preferences.AutoUpdateCheckPref.set(ctx, it) },
                    detail = stringResource(R.string.settings_auto_update_detail),
                )
            }
        }
        if (release != null) {
            immersiveGroup("release", headerRes = R.string.at_updates_latest) {
                row {
                    ImmersiveGroupRow(
                        title = stringResource(R.string.settings_update_available, release.version),
                        detail = release.notes.ifBlank { stringResource(R.string.settings_update_available_detail) },
                        chevron = true,
                        // The app's update card (App.kt) shows for the release set here.
                        onClick = { com.music.spotui.updateRelease.value = release },
                    )
                }
            }
        }
        // The project's own site, where the releases are listed.
        immersiveGroup("site") {
            row {
                ImmersiveGroupRow(
                    title = stringResource(R.string.at_about_content_desc_website),
                    detail = "sunaa.me",
                    chevron = true,
                    onClick = {
                        runCatching {
                            ctx.startActivity(
                                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://sunaa.me"))
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                    },
                )
            }
        }
    }

}

/**
 * Behavior: ArchiveTune's page (PrivacySettings.kt) with the part SUNAA really has, its
 * listening history. The pause stops new plays being written; the clear deletes what is stored.
 */
@Composable
internal fun BehaviorPage(back: () -> Unit) {
    val ctx = LocalContext.current
    var paused by remember { mutableStateOf(com.music.spotui.data.local.ListenHistoryPref.paused) }
    var confirmClear by remember { mutableStateOf(false) }

    ImmersivePage(
        title = stringResource(R.string.at_settings_behavior_title),
        subtitle = stringResource(R.string.at_settings_behavior_subtitle),
        onBack = back,
    ) {
        immersiveGroup("listen-history", headerRes = R.string.at_behavior_listen_history) {
            row {
                ImmersiveSwitchRow(
                    title = stringResource(R.string.at_behavior_pause_history),
                    checked = paused,
                    onChecked = {
                        paused = it
                        com.music.spotui.data.local.ListenHistoryPref.set(it)
                    },
                    detail = stringResource(R.string.at_behavior_pause_history_detail),
                )
            }
            row {
                ImmersiveGroupRow(
                    title = stringResource(R.string.at_behavior_clear_history),
                    detail = stringResource(R.string.at_behavior_clear_history_detail),
                    destructive = true,
                    onClick = { confirmClear = true },
                )
            }
        }
    }

    if (confirmClear) {
        ImmersiveAlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.at_behavior_clear_history)) },
            text = { Text(stringResource(R.string.at_behavior_clear_history_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    runCatching { com.music.spotui.data.local.ListenHistory.clear() }
                    Toast.makeText(ctx, ctx.getString(R.string.at_behavior_history_cleared), Toast.LENGTH_SHORT).show()
                }) { Text(stringResource(R.string.at_behavior_clear_history), color = Immersive.Destructive) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.at_cancel)) }
            },
        )
    }
}

/** "512 MB", "1.2 GB": the size ArchiveTune's cache panel shows. */
private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    bytes < 1024L * 1024 * 1024 -> String.format(Locale.US, "%.0f MB", bytes / (1024.0 * 1024))
    else -> String.format(Locale.US, "%.1f GB", bytes / (1024.0 * 1024 * 1024))
}
