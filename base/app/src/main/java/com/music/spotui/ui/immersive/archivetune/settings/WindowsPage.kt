/*
 * SUNAA (2026)
 * GPL-3.0 License | Contributors: see git history
 *
 * The "SUNAA for Windows" page, opened from the About links. It explains the Windows
 * install in a few steps and links straight to the GitHub release files, so tapping a
 * download button starts the download at once.
 */

package com.music.spotui.ui.immersive.archivetune.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.myspoti.engine.BuildConfig
import app.myspoti.engine.R
import com.music.spotui.ui.immersive.Immersive
import com.music.spotui.ui.immersive.pages.ImmersivePage
import com.music.spotui.ui.immersive.pages.immersiveBlock

internal const val WINDOWS_MSI_URL = "https://github.com/null-yuvi/SUNAA/releases/latest/download/SUNAA-3.0.0.msi"
internal const val WINDOWS_EXE_URL = "https://github.com/null-yuvi/SUNAA/releases/latest/download/SUNAA-3.0.0.exe"

@Composable
internal fun WindowsPage(back: () -> Unit) {
    val context = LocalContext.current
    fun download(url: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
    val version = BuildConfig.VERSION_NAME.substringBefore('+')

    ImmersivePage(
        title = stringResource(R.string.at_about_windows),
        subtitle = stringResource(R.string.at_about_windows_subtitle),
        onBack = back,
    ) {
        immersiveBlock("windows-intro") {
            Text(
                stringResource(R.string.at_windows_intro),
                style = Immersive.Subhead,
                color = Immersive.TextSecondary,
            )
        }
        immersiveBlock("windows-requires") {
            Column {
                WindowsHeading(stringResource(R.string.at_windows_requires))
                WindowsBullet(stringResource(R.string.at_windows_req_os))
                WindowsBullet(
                    stringResource(R.string.at_windows_req_browser, "%LOCALAPPDATA%\\SUNAA\\chrome-profile"),
                )
                WindowsBullet(stringResource(R.string.at_windows_req_account))
            }
        }
        immersiveBlock("windows-steps") {
            Column {
                WindowsHeading(stringResource(R.string.at_windows_steps_title))
                WindowsBullet(stringResource(R.string.at_windows_step1))
                WindowsBullet(stringResource(R.string.at_windows_step2))
                WindowsBullet(stringResource(R.string.at_windows_step3))
                WindowsBullet(stringResource(R.string.at_windows_step4))
                WindowsBullet(stringResource(R.string.at_windows_step5))
            }
        }
        immersiveBlock("windows-download") {
            Column {
                WindowsHeading(stringResource(R.string.at_windows_download))
                Button(
                    onClick = { download(WINDOWS_MSI_URL) },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                ) {
                    Text(stringResource(R.string.at_windows_download_msi, "v$version"))
                }
                TextButton(
                    onClick = { download(WINDOWS_EXE_URL) },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                ) {
                    Text(stringResource(R.string.at_windows_download_exe, "v$version"))
                }
                Text(
                    stringResource(R.string.at_windows_download_note),
                    style = Immersive.Caption,
                    color = Immersive.TextTertiary,
                    modifier = Modifier.padding(top = 4.dp),
                )
                TextButton(
                    onClick = { download("https://github.com/null-yuvi/SUNAA/releases/latest") },
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    Text(stringResource(R.string.at_windows_all_releases))
                }
            }
        }
    }
}

@Composable
private fun WindowsHeading(text: String) {
    Text(
        text,
        style = Immersive.Title,
        color = Immersive.Text,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun WindowsBullet(text: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(top = 3.dp)) {
        Text("•", style = Immersive.Subhead, color = Immersive.TextSecondary)
        Text(
            text,
            style = Immersive.Subhead,
            color = Immersive.TextSecondary,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}
