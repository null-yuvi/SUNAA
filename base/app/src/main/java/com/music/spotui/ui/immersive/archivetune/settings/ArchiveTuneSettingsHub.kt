/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Transplanted into SUNAA from commit 2973fbb, files ui/screens/settings/SettingsScreen.kt
 * (the hub's list, profile slot, banners, highlights and reveal) and SettingsDataBuilders.kt.
 * Adapted for SUNAA: the rows open SUNAA's own Settings pages and routes, the profile comes from
 * SUNAA's ProfileCache, the search field of SUNAA's Immersive Settings stays, and the rows of the
 * features SUNAA does not have (AI, proxy, configurable notification...) are not built at all.
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.music.spotui.ui.immersive.archivetune.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.focus.FocusRequester
import app.myspoti.engine.R
import com.music.spotui.data.api.ProfileCache
import com.music.spotui.ui.immersive.Immersive
import com.music.spotui.ui.immersive.archivetune.theme.ArchiveTuneTheme
import com.music.spotui.ui.immersive.components.ImmersiveSearchField
import com.music.spotui.ui.immersive.pages.ImmersiveGroupRow
import com.music.spotui.ui.immersive.pages.ImmersivePage
import com.music.spotui.ui.immersive.pages.SettingsPage
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.screens.SettingsSearch

/**
 * ArchiveTune's Settings hub, on SUNAA's pages and data.
 *
 * The layout is ArchiveTune's: the account card (or its loading row), the update and permission
 * banners, the four "essentials" tiles, then the grouped rows, each group revealed in turn. What
 * each row opens is SUNAA's: a page of this Settings stack ([onOpenPage]) or a route of the app
 * ([onNavigate]).
 */
@Composable
internal fun ArchiveTuneSettingsHub(
    onOpenPage: (SettingsPage) -> Unit,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
) {
    ArchiveTuneTheme {
        val context = LocalContext.current
        val revealState = rememberSettingsRevealState()
        var query by rememberSaveable { mutableStateOf<String?>(null) }
        val focus = remember { FocusRequester() }
        val scope = rememberCoroutineScope()
        BackHandler(enabled = query != null) { query = null }

        // SUNAA keeps the signed-in profile in ProfileCache; its read starts now, and the card
        // shows a loading row until the account answers (as the transplanted slot does).
        LaunchedEffect(Unit) { ProfileCache.ensure(context) }
        val accountName = ProfileCache.name
        val profileSlot: SettingsProfileSlot =
            if (accountName.isNullOrBlank()) {
                SettingsProfileSlot.Loading
            } else {
                SettingsProfileSlot.Profile(
                    SettingsProfileState(
                        accountName = accountName,
                        accountEmail = "",
                        accountHandle = ProfileCache.id.orEmpty(),
                        accountImageUrl = ProfileCache.imageUrl,
                        accountBannerUrl = null,
                    ),
                )
            }

        val content = sunaaSettingsContent(onOpenPage = onOpenPage, onNavigate = onNavigate)

        ImmersivePage(
            title = stringResource(R.string.settings_title),
            onBack = onBack,
            actions = {
                com.music.spotui.ui.immersive.shell.ImmersiveBarAction(
                    Icons.Rounded.Search,
                    stringResource(R.string.settings_search),
                    onClick = { query = if (query == null) "" else null },
                )
            },
        ) {
            query?.let { q ->
                item(key = "search:field", contentType = "search") {
                    ImmersiveSearchField(
                        query = q,
                        onQueryChange = { query = it },
                        onSubmit = {},
                        focusRequester = focus,
                        placeholder = stringResource(R.string.settings_search_hint),
                    )
                    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
                }
                if (q.isNotBlank()) {
                    val hits = SettingsSearch.search(SettingsSearch.immersive, q) { context.getString(it) }
                    if (hits.isEmpty()) {
                        item(key = "search:none") {
                            Text(
                                stringResource(R.string.settings_search_empty),
                                style = Immersive.Subhead,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            )
                        }
                    }
                    itemsIndexed(hits, key = { _, h -> "search:${h.place}:${h.title}" }) { _, h ->
                        ImmersiveGroupRow(
                            stringResource(h.title),
                            detail = if (h.detail != 0) stringResource(h.detail) else null,
                            chevron = true,
                            onClick = { query = null; onOpenPage(SettingsPage.valueOf(h.place)) },
                        )
                    }
                    return@ImmersivePage
                }
            }

            item(key = "profile_slot", contentType = "settings_profile") {
                hubBlock {
                    when (val slot = profileSlot) {
                        SettingsProfileSlot.Loading ->
                            SettingsProfileLoadingRow(Modifier.padding(bottom = SettingsDimensions.SectionSpacing))

                        is SettingsProfileSlot.Profile ->
                            SettingsProfileCard(
                                state = slot.state,
                                revealState = revealState,
                                // The person's own Spotify profile. "Manage account" is the row
                                // that opens the accounts page; the card is not it.
                                onClick = {
                                    val id = ProfileCache.id.orEmpty()
                                    if (id.isNotBlank()) {
                                        onNavigate(com.music.spotui.ui.navigation.profileRoute(id, accountName.orEmpty()))
                                    } else {
                                        onOpenPage(SettingsPage.Accounts)
                                    }
                                },
                                coverScrollOffset = { 0f },
                                modifier = Modifier.padding(bottom = SettingsDimensions.SectionSpacing),
                            )

                        SettingsProfileSlot.Hidden -> Spacer(Modifier.fillMaxWidth())
                    }
                }
            }

            item(key = "highlights_header", contentType = "settings_section_header") {
                hubBlock {
                    SettingsSectionHeader(
                        title = stringResource(R.string.at_settings_section_essentials),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            item(key = "highlights", contentType = "settings_highlights") {
                hubBlock {
                    SettingsHighlightGrid(
                        highlights = content.highlights,
                        revealState = revealState,
                        revealOrderStart = 0,
                    )
                }
            }

            content.groups.forEachIndexed { groupIndex, group ->
                item(key = "header_${group.key}", contentType = "settings_section_header") {
                    hubBlock {
                        SettingsSectionHeader(
                            title = group.title,
                            modifier = Modifier.padding(top = SettingsDimensions.HubBlockSpacing),
                        )
                    }
                }
                itemsIndexed(
                    items = group.items,
                    key = { _, item -> item.key },
                    contentType = { _, _ -> "settings_item" },
                ) { index, settingsItem ->
                    hubBlock {
                        SettingsHubListItem(
                            item = settingsItem,
                            index = index,
                            count = group.items.size,
                            modifier = Modifier.padding(
                                bottom = if (index < group.items.lastIndex) ListItemDefaults.SegmentedGap else 0.dp,
                            ),
                        )
                    }
                }
            }
        }
    }
}

/** ArchiveTune's hub content width and gutters, applied to one item of the page's list. */
@Composable
private fun androidx.compose.foundation.lazy.LazyItemScope.hubBlock(content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Box(
        modifier =
            Modifier
                .widthIn(max = SettingsDimensions.HubContentMaxWidth)
                .fillMaxWidth()
                .padding(horizontal = SettingsDimensions.ScreenHorizontalPadding),
    ) {
        content()
    }
}

/**
 * ArchiveTune's `buildSettingsContent`, with each row wired to SUNAA:
 *
 * - Appearance, Playback, Lyrics, Library, Downloads, Storage, Data and Accounts are pages of
 *   SUNAA's Immersive Settings; Extensions and Recap are routes of the app.
 * - The rows ArchiveTune has for features SUNAA does not ship (AI, proxy and DoH, the
 *   configurable media notification, playlists' tags) are not built: no dead control is shown.
 * - Canvas and Backup & restore join the hub with their own pages.
 */
@Composable
internal fun sunaaSettingsContent(
    onOpenPage: (SettingsPage) -> Unit,
    onNavigate: (String) -> Unit,
): SettingsContent {
    val appearance =
        SettingsItem(
            key = "appearance",
            icon = painterResource(R.drawable.at_palette),
            title = stringResource(R.string.at_appearance),
            subtitle = stringResource(R.string.at_settings_appearance_subtitle),
            accentColor = MaterialTheme.colorScheme.secondary,
            onClick = { onOpenPage(SettingsPage.Display) },
        )
    val playback =
        SettingsItem(
            key = "playback",
            icon = painterResource(R.drawable.at_music_note),
            title = stringResource(R.string.at_settings_playback_title),
            subtitle = stringResource(R.string.at_settings_playback_subtitle),
            accentColor = MaterialTheme.colorScheme.tertiary,
            onClick = { onOpenPage(SettingsPage.Playback) },
        )
    val lyrics =
        SettingsItem(
            key = "lyrics",
            icon = painterResource(R.drawable.at_lyrics),
            title = stringResource(R.string.at_lyrics),
            subtitle = stringResource(R.string.at_settings_lyrics_subtitle),
            accentColor = MaterialTheme.colorScheme.secondary,
            onClick = { onOpenPage(SettingsPage.Lyrics) },
        )
    val stats =
        SettingsItem(
            key = "stats",
            icon = painterResource(R.drawable.at_stats),
            title = stringResource(R.string.at_settings_stats_title),
            subtitle = stringResource(R.string.at_settings_stats_subtitle),
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = { onNavigate(Routes.Recap.route) },
        )
    val account =
        SettingsItem(
            key = "account",
            icon = painterResource(R.drawable.at_account),
            title = stringResource(R.string.at_account),
            subtitle = stringResource(R.string.at_settings_account_subtitle),
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = { onOpenPage(SettingsPage.Accounts) },
        )
    val content =
        SettingsItem(
            key = "content",
            icon = painterResource(R.drawable.at_language),
            title = stringResource(R.string.at_content),
            subtitle = stringResource(R.string.at_settings_content_subtitle),
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = { onOpenPage(SettingsPage.Language) },
        )
    val library =
        SettingsItem(
            key = "library",
            icon = painterResource(R.drawable.at_music_note),
            title = stringResource(R.string.settings_section_library),
            subtitle = null,
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = { onOpenPage(SettingsPage.Library) },
        )
    val sources =
        SettingsItem(
            key = "sources",
            icon = painterResource(R.drawable.at_extension),
            title = stringResource(R.string.settings_sources_tab),
            subtitle = stringResource(R.string.settings_sources_detail),
            accentColor = MaterialTheme.colorScheme.secondary,
            onClick = { onOpenPage(SettingsPage.Sources) },
        )
    val modules =
        SettingsItem(
            key = "modules",
            icon = painterResource(R.drawable.at_extension),
            title = stringResource(R.string.extensions_title),
            subtitle = stringResource(R.string.extensions_row_detail),
            accentColor = MaterialTheme.colorScheme.secondary,
            onClick = { onNavigate(Routes.Extensions.route) },
        )
    val storage =
        SettingsItem(
            key = "storage",
            icon = painterResource(R.drawable.at_storage),
            title = stringResource(R.string.at_storage),
            subtitle = stringResource(R.string.at_settings_storage_subtitle),
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = { onOpenPage(SettingsPage.Storage) },
        )
    val downloads =
        SettingsItem(
            key = "downloads",
            icon = painterResource(R.drawable.at_storage),
            title = stringResource(R.string.settings_section_downloads),
            subtitle = null,
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = { onOpenPage(SettingsPage.Downloads) },
        )
    val data =
        SettingsItem(
            key = "data",
            icon = painterResource(R.drawable.at_wifi_proxy),
            title = stringResource(R.string.settings_section_data),
            subtitle = null,
            accentColor = MaterialTheme.colorScheme.tertiary,
            onClick = { onOpenPage(SettingsPage.Data) },
        )
    val canvas =
        SettingsItem(
            key = "canvas",
            icon = painterResource(R.drawable.at_motion_photos_on),
            title = stringResource(R.string.at_archivetune_canvas),
            subtitle = stringResource(R.string.at_canvas_settings_subtitle),
            accentColor = MaterialTheme.colorScheme.tertiary,
            onClick = { onOpenPage(SettingsPage.Canvas) },
        )
    val behavior =
        SettingsItem(
            key = "behavior",
            icon = painterResource(R.drawable.at_swipe),
            title = stringResource(R.string.at_settings_behavior_title),
            subtitle = stringResource(R.string.at_settings_behavior_subtitle),
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = { onOpenPage(SettingsPage.Behavior) },
        )
    val backup =
        SettingsItem(
            key = "backup_restore",
            icon = painterResource(R.drawable.at_backup),
            title = stringResource(R.string.at_backup_restore),
            subtitle = stringResource(R.string.at_settings_backup_restore_subtitle),
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = { onOpenPage(SettingsPage.Backup) },
        )
    val updates =
        SettingsItem(
            key = "updates",
            icon = painterResource(R.drawable.at_update),
            title = stringResource(R.string.at_updates),
            subtitle = stringResource(R.string.at_settings_updates_subtitle),
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = { onOpenPage(SettingsPage.Updates) },
        )
    val app =
        SettingsItem(
            key = "about",
            icon = painterResource(R.drawable.at_info),
            title = stringResource(R.string.at_about),
            subtitle = stringResource(R.string.at_settings_about_subtitle),
            accentColor = MaterialTheme.colorScheme.secondary,
            onClick = { onOpenPage(SettingsPage.App) },
        )

    return SettingsContent(
        highlights =
            listOf(
                SettingsHighlight(item = appearance, tone = SettingsTone.Primary, glyph = MaterialShapes.Cookie9Sided),
                SettingsHighlight(item = playback, tone = SettingsTone.Tertiary, glyph = MaterialShapes.Clover4Leaf),
                SettingsHighlight(item = lyrics, tone = SettingsTone.Secondary, glyph = MaterialShapes.Sunny),
                SettingsHighlight(item = stats, tone = SettingsTone.Neutral, glyph = MaterialShapes.Puffy),
            ),
        groups =
            listOf(
                SettingsGroup(
                    key = "account",
                    title = stringResource(R.string.at_account),
                    items = listOf(account),
                ),
                SettingsGroup(
                    key = "player_content",
                    title = stringResource(R.string.at_settings_section_player_content),
                    items = listOf(canvas, content, behavior, library, sources),
                ),
                SettingsGroup(
                    key = "integration",
                    title = stringResource(R.string.at_integration),
                    items = listOf(modules),
                ),
                SettingsGroup(
                    key = "storage",
                    title = stringResource(R.string.at_storage),
                    items = listOf(storage, downloads, data, backup),
                ),
                SettingsGroup(
                    key = "about",
                    title = stringResource(R.string.at_about),
                    items = listOf(updates, app),
                ),
            ),
    )
}
