/*
 * SUNAA (2026)
 * GPL-3.0 License | Contributors: see git history
 *
 * The privacy page, opened from About. Its text is assets/privacy.md, so the page and the file
 * keep one wording. Headings, sub-headings and bullets of the file become text blocks here.
 */

package com.music.spotui.ui.immersive.archivetune.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.myspoti.engine.R
import com.music.spotui.ui.immersive.Immersive
import com.music.spotui.ui.immersive.pages.ImmersivePage

/** One block of the privacy text. */
private class PrivacyBlock(val kind: Kind, val text: String) {
    enum class Kind { H1, H2, H3, BODY, BULLET }
}

/** Reads the small part of Markdown that privacy.md uses: #, ##, ###, "- " and plain lines. */
private object PrivacyMarkdown {
    fun parse(markdown: String): List<PrivacyBlock> = markdown.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { line ->
            when {
                line.startsWith("### ") -> PrivacyBlock(PrivacyBlock.Kind.H3, line.removePrefix("### "))
                line.startsWith("## ") -> PrivacyBlock(PrivacyBlock.Kind.H2, line.removePrefix("## "))
                line.startsWith("# ") -> PrivacyBlock(PrivacyBlock.Kind.H1, line.removePrefix("# "))
                line.startsWith("- ") -> PrivacyBlock(PrivacyBlock.Kind.BULLET, line.removePrefix("- "))
                else -> PrivacyBlock(PrivacyBlock.Kind.BODY, line)
            }
        }.toList()
}

@Composable
internal fun PrivacyPage(back: () -> Unit) {
    val context = LocalContext.current
    val blocks = remember {
        val text = runCatching { context.assets.open("privacy.md").bufferedReader().use { it.readText() } }.getOrDefault("")
        PrivacyMarkdown.parse(text)
    }

    ImmersivePage(
        title = stringResource(R.string.at_privacy),
        subtitle = stringResource(R.string.privacy_subtitle),
        onBack = back,
    ) {
        blocks.forEachIndexed { index, block ->
            item(key = "privacy:$index") { PrivacyLine(block) }
        }
    }
}

@Composable
private fun PrivacyLine(block: PrivacyBlock) {
    when (block.kind) {
        PrivacyBlock.Kind.H1 -> Text(
            text = block.text,
            style = Immersive.Headline,
            color = Immersive.Text,
            modifier = Modifier.fillMaxWidth().padding(start = Immersive.Gutter, end = Immersive.Gutter, top = 18.dp, bottom = 4.dp),
        )
        PrivacyBlock.Kind.H2 -> Text(
            text = block.text,
            style = Immersive.Title,
            color = Immersive.Text,
            modifier = Modifier.fillMaxWidth().padding(start = Immersive.Gutter, end = Immersive.Gutter, top = 16.dp, bottom = 2.dp),
        )
        PrivacyBlock.Kind.H3 -> Text(
            text = block.text,
            style = Immersive.Subhead,
            fontWeight = FontWeight.Bold,
            color = Immersive.Text,
            modifier = Modifier.fillMaxWidth().padding(start = Immersive.Gutter, end = Immersive.Gutter, top = 10.dp),
        )
        PrivacyBlock.Kind.BULLET -> Row(
            modifier = Modifier.fillMaxWidth().padding(start = Immersive.Gutter, end = Immersive.Gutter, top = 3.dp),
        ) {
            Text("•", style = Immersive.Subhead, color = Immersive.TextSecondary)
            Text(
                text = block.text,
                style = Immersive.Subhead,
                color = Immersive.TextSecondary,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        PrivacyBlock.Kind.BODY -> Column(
            modifier = Modifier.fillMaxWidth().padding(start = Immersive.Gutter, end = Immersive.Gutter, top = 5.dp),
        ) {
            Text(block.text, style = Immersive.Subhead, color = Immersive.TextSecondary)
        }
    }
}
