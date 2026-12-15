/*
 * Adapted from BitChord (https://github.com/kushagrasinghx/BitChord), GPL-3.0-or-later,
 * sharedUi/src/jvmSharedMain/kotlin/com/music/bitchord/ui/player/PlayerLyrics.kt at edc1e6f.
 * Modified for Myspoti, 2026-10.
 *
 * Changes: LyricsPanel's list, PanelVoice, the gap dots, the loading skeleton and the
 * scroll lead / stagger, fed by Myspoti's LyricsViewModel. Myspoti's lyrics are mostly
 * line-synced, so a line lights whole (BitChord's line-level path) and the word sweep runs
 * only where a line has words. Particles and the player-controls hand-off are left out for now.
 * A line's backing vocals, romanization and translation (the Classic look's, from the same
 * LyricsViewModel) are smaller, dimmer lines under it; the second singer of a duet sits at the end of the row.
 *
 * Scroll animation transplanted from ArchiveTune (2026), GPL-3.0, ui/component/Lyrics.kt at
 * 2973fbbeb805235d159dc7e2f54c04827f8eed49 (performSmoothPageScroll, its driver, the nested-scroll
 * manual flag, the half-viewport padding and the row alpha/blur specs): the current line is
 * centred, a line change uses the no-bounce low-stiffness spring, a seek uses the low-bounce
 * medium-stiffness spring, a jump past 15 lines snaps first, 5 px or less does not move, and
 * after a manual scroll the follow waits LyricsPreviewTime before it resumes. SUNAA changes
 * only what its own player needs: the line index comes from its rows/clock, a tap still seeks,
 * and selecting lines still pauses the follow. Its old lead-line target, top placement and
 * row stagger are removed: they made the scroll stiff.
 */
package com.music.spotui.ui.immersive.lyrics

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.rounded.Abc
import androidx.compose.material.icons.rounded.Translate
import com.music.spotui.ui.components.secondaryClick
import androidx.compose.animation.core.CubicBezierEasing as AccCubicBezierEasing
import androidx.compose.animation.core.tween as accTween
import com.mocharealm.accompanist.lyrics.ui.composable.list.rememberLyricsLazyListState
import com.mocharealm.accompanist.lyrics.ui.composable.lyrics.KaraokeBreathingDotsDefaults
import com.mocharealm.accompanist.lyrics.ui.composable.lyrics.KaraokeLyricsView
import com.mocharealm.accompanist.lyrics.ui.composable.lyrics.LyricsAnchor
import com.mocharealm.accompanist.lyrics.ui.composable.lyrics.LyricsFade
import com.music.spotui.ui.look.toAccompanistLyrics
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlin.time.Duration.Companion.seconds
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import app.myspoti.engine.R
import com.music.spotui.data.entity.LyricLine
import com.music.spotui.data.entity.Lyrics
import com.music.spotui.data.preferences.LyricsRomanizationPref
import com.music.spotui.di.Graph
import com.music.spotui.di.SongPlayer
import com.music.spotui.ui.immersive.Immersive
import com.music.spotui.ui.look.GLOW_ALPHA
import com.music.spotui.ui.look.GLOW_ROOM
import com.music.spotui.ui.look.INACTIVE_SCALE
import com.music.spotui.ui.look.LINE_FALLOFF_ALPHA
import com.music.spotui.ui.look.LINE_FALLOFF_BLUR
import com.music.spotui.ui.look.LYRIC_EASING
import com.music.spotui.ui.look.LYRIC_SETTLE_MS
import com.music.spotui.ui.look.SweptLine
import com.music.spotui.ui.look.SweptLyricLine
import com.music.spotui.ui.look.UNSUNG_ALPHA
import com.music.spotui.ui.look.rememberReduceMotion
import com.music.spotui.ui.look.lastPress
import com.music.spotui.ui.look.tapTime
import com.music.spotui.ui.look.toSwept
import com.music.spotui.ui.viewmodel.LyricsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import com.music.spotui.ui.immersive.components.ImmersiveButton
import com.music.spotui.ui.immersive.components.immersiveClickable
import com.music.spotui.ui.immersive.glass
import com.music.spotui.ui.components.shareLyricLines

/**
 * The lyrics of the playing track, inside the player: big tight type, the playing line crisp
 * and everything else falling out of focus the further it is from it. Blur needs API 31+, so
 * alpha carries the same hierarchy on older devices.
 *
 * Scrolling by hand clears the blur and suspends the auto-follow, so you can read ahead; a
 * moment after you stop it snaps back to the song. Tapping a line seeks to it; holding one that Genius explains opens the note,
 * holding any other (or "Share lyrics" in the song options) picks lines to share as text: taps then
 * select instead of seeking, and the follow waits.
 *
 * The list brings its own side gutter and top margin; [contentPadding] is the extra room the
 * list keeps clear of whatever the player draws over it.
 */
@Composable
fun ImmersiveLyricsPanel(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    onExpand: (() -> Unit)? = null,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val vm: LyricsViewModel = viewModel()
    val song = Graph.currentSongState
    // An AutoMix mix or a crossfade: the words of the song going out until half way, at its own
    // position, as the title and the cover (SongBlend). Switched at the start, the new song's words
    // ran over the old song still heard for the whole mix (reported, worst with long mixes).
    val blend = com.music.spotui.ui.components.rememberSongBlend()
    val hold = blend?.outgoingWords == true
    val title = song.title.value
    val artist = song.singer.value
    // currentTrackId is plain data, not Compose state: a skip whose title and artist are the same
    // (or that reports its id after them) would never re-run this. The playing item's uri is state.
    val playingUri = SongPlayer.nowPlaying.value.uri
    // Loaded as the Classic look does: read again when the lyrics extensions changed (they finish
    // starting after the app: the song not found by then stayed so until the panel was reopened).
    val state = com.music.spotui.ui.screens.rememberLyricsState(vm, title, artist, hold)
    com.music.spotui.ui.screens.KeepScreenOnForLyrics(Graph.currentSongState.playingState.value && state is LyricsViewModel.State.Loaded)
    val liveKey = "$playingUri|${SongPlayer.currentTrackId}|$title|$artist"
    // A plain holder (not state): the key of the words shown before the mix began.
    val heldKey = androidx.compose.runtime.remember { arrayOf(liveKey) }
    if (!hold) heldKey[0] = liveKey
    val trackKey = if (hold) heldKey[0] else liveKey
    DisposableEffect(hold, blend) {
        lyricsPosition = if (hold && blend != null) ({ blend.positionMs().coerceAtLeast(0L) }) else ({ SongPlayer.getCurrentPosition().coerceAtLeast(0L) })
        onDispose { lyricsPosition = { SongPlayer.getCurrentPosition().coerceAtLeast(0L) } }
    }
    val selecting by vm.selecting.collectAsState()
    val picked by vm.picked.collectAsState()
    // Back and closing the panel end the picking before anything else.
    androidx.activity.compose.BackHandler(enabled = selecting) { vm.stopSelecting() }
    DisposableEffect(vm) { onDispose { vm.stopSelecting() } }

    when (val current = state) {
        is LyricsViewModel.State.Loading -> LyricsSkeleton(
            modifier.padding(contentPadding).padding(horizontal = Immersive.Gutter),
        )
        is LyricsViewModel.State.NotFound -> Box(
            modifier.padding(contentPadding).padding(horizontal = Immersive.Gutter),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.immersive_lyrics_none),
                style = Immersive.Headline,
                color = Immersive.TextSecondary,
            )
        }
        is LyricsViewModel.State.Loaded -> {
            // A new track starts the list over: its scroll position and handover state belong to
            // the lines they were made for.
            key(trackKey) {
                Box(modifier) {
                    val target = com.music.spotui.ui.components.readerLanguage()
                    val canRomanize = current.lyrics.hasRomanization
                    val showTranslateButton = com.music.spotui.data.preferences.LyricsTranslateButtonPref.on
                    val controlsVisible = !selecting && (onExpand != null || canRomanize || showTranslateButton)
                    // Other lyrics for the same song (the line-timed ones shown first, then the
                    // word-timed ones): each has its own list, opened on the line being sung, and the
                    // new one fades in over the old. Reported: the lines jumped when the words came,
                    // the new list starting at its top for a frame before it found its line.
                    androidx.compose.animation.Crossfade(
                        targetState = current.lyrics, animationSpec = tween(LYRICS_SWAP_MS), label = "lyricsSwap",
                        modifier = Modifier.fillMaxSize(),
                    ) { shown ->
                        val live = shown === current.lyrics
                        // The translation the song options sheet turned on, line for line with the source's.
                        LyricsList(
                            shown, trackKey,
                            Modifier.fillMaxSize().padding(end = if (controlsVisible) 48.dp else 0.dp),
                            contentPadding, vm,
                            translations = current.translations.takeIf { live && current.showTranslation },
                            romanizing = LyricsRomanizationPref.on && shown.hasRomanization,
                        )
                    }
                    // Expand the panel, then romanization when present and the Classic screen's translation,
                    // with its language setting and its service: the lyrics are only sent when it is
                    // tapped, including songs with verses in several languages.
                    if (controlsVisible) {
                        val layoutDirection = LocalLayoutDirection.current
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(
                                    top = contentPadding.calculateTopPadding(),
                                    end = Immersive.Gutter + contentPadding.calculateEndPadding(layoutDirection),
                                ),
                        ) {
                            if (onExpand != null) LyricsToggle(
                                icon = Icons.Rounded.OpenInFull,
                                description = stringResource(R.string.lyrics_fullscreen),
                                on = false,
                                onClick = onExpand,
                            )
                            if (canRomanize) LyricsToggle(
                                icon = Icons.Rounded.Abc,
                                description = stringResource(R.string.lyrics_romanize),
                                on = LyricsRomanizationPref.on,
                                onClick = { LyricsRomanizationPref.set(context, !LyricsRomanizationPref.on) },
                            )
                            if (showTranslateButton) LyricsToggle(
                                icon = Icons.Rounded.Translate,
                                description = stringResource(if (current.showTranslation) R.string.lyrics_hide_translation else R.string.lyrics_fullscreen_chip_label_translate),
                                on = current.showTranslation,
                                loading = current.translating && current.translationRequested,
                                onClick = { vm.toggleTranslation(target) },
                            )
                        }
                    }
                    if (selecting) ShareBar(
                        canShare = picked != null,
                        onCancel = { vm.stopSelecting() },
                        onShare = { picked?.let { shareLyricLines(context, current.lyrics, it, title, artist); vm.stopSelecting() } },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(contentPadding).padding(horizontal = Immersive.Gutter),
                    )
                }
            }
        }
    }
}

/** A round toggle over the lyrics, lit white while what it shows is on; a spinner while that is fetched. */
@Composable
private fun LyricsToggle(
    icon: ImageVector,
    description: String,
    on: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (on) Color.White else Color.White.copy(alpha = 0.14f))
            .immersiveClickable(onClick = onClick, enabled = !loading, pressedScale = 0.9f),
    ) {
        if (loading) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        } else {
            Icon(
                icon,
                contentDescription = description,
                tint = if (on) Color.Black else Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

// ─── Rows ────────────────────────────────────────────────────────────────────────────────

/**
 * One row of the panel: a line of the song, or the break counted out between two of them.
 * [swept] carries the word timings where the source has them.
 */
private class PanelLine(
    val timeMs: Long,
    val text: String,
    val isGap: Boolean,
    /** Where a break ends; unused for a sung line. */
    val untilMs: Long,
    val swept: SweptLine,
    /** The line's place in the source's lines (the translation's), or -1 for a break of the panel's own. */
    val sourceIndex: Int = -1,
    /** Who sings it (1, 2...; 0 together), null when the source does not say. */
    val voice: Int? = null,
    /** The backing vocals sung over the line, and their word timings where the source has them. */
    val background: String? = null,
    val backgroundSwept: SweptLine? = null,
    val romanization: String? = null,
) {
    val isWordSynced: Boolean get() = !isGap && swept.isWordSynced

    /** When the line stops being sung, as far as the source says. */
    val endMs: Long get() = if (isGap) untilMs else swept.endMs
}

private fun isGapText(text: String): Boolean = text.isBlank() || text.trim() == "♪"

/** Breaks shorter than this before the first line are not worth counting out. */
private const val INTRO_GAP_MIN_MS = 3_000L

/** How long a break at the very end is counted over. */
private const val TRAILING_GAP_MS = 5_000L

private fun panelLines(lyrics: Lyrics, synced: Boolean): List<PanelLine> {
    val source = lyrics.lines
    val out = ArrayList<PanelLine>(source.size + 1)
    if (synced) {
        // An intro: the panel counts it out rather than sitting on nothing.
        val firstSung = source.firstOrNull { !isGapText(it.text) }
        if (firstSung != null && firstSung.timeMs >= INTRO_GAP_MIN_MS && source.first().timeMs > 0L) {
            out += PanelLine(0L, "", true, firstSung.timeMs, SweptLine(0L, ""))
        }
    }
    source.forEachIndexed { index, line ->
        val next = source.getOrNull(index + 1)?.timeMs
        if (synced && isGapText(line.text)) {
            out += PanelLine(line.timeMs, "", true, next ?: (line.timeMs + TRAILING_GAP_MS), SweptLine(line.timeMs, ""), index)
        } else {
            val background = line.background?.trim()?.takeIf { it.isNotEmpty() }
            val romanization = line.romanization?.trim()?.takeIf { it.isNotEmpty() && !it.equals(line.text.trim(), ignoreCase = true) }
            out += PanelLine(
                line.timeMs, line.text, false, 0L, line.toSwept(next), index,
                voice = line.voice, background = background,
                backgroundSwept = if (synced && background != null) backgroundSwept(line, next) else null,
                romanization = romanization,
            )
        }
    }
    return out
}

/** The backing vocals of [line] as the sweep draws them, brackets off the words; null when they are not timed. */
private fun backgroundSwept(line: LyricLine, nextLineMs: Long?): SweptLine? {
    val words = line.backgroundWords.orEmpty()
        .map { it.copy(text = it.text.replace("(", "").replace(")", "")) }
        .filter { it.text.isNotBlank() }
    if (words.isEmpty()) return null
    val text = words.joinToString("") { it.text }.trim()
    return LyricLine(words.first().startMs, text, words).toSwept(nextLineMs).takeIf { it.isWordSynced }
}

/**
 * Which end of the row a line sits at in a duet: true the end (the second singer), false the
 * start (the first), null for lines sung together, and for every line when the song is no duet,
 * which then go by their text's direction.
 */
private fun endLane(row: PanelLine, duet: Boolean): Boolean? =
    if (duet && (row.voice == 1 || row.voice == 2)) row.voice == 2 else null

// ─── Constants (BitChord's, at its sizes) ───────────────────────────────────────────────

/** How tall a break stands while it is playing; nothing when it is not. */
private val GAP_ROW_HEIGHT = 40.dp
private val GAP_ROW_SPACING = 16.dp

/** What a line reads at while the list is being scrolled by hand. */
/** How long other lyrics for the same song take to fade in over the ones shown. */
private const val LYRICS_SWAP_MS = 350

private const val BROWSING_ALPHA = 0.8f

/** A line under a finger dips, the way a button does. */
private const val PRESSED_SCALE = 0.96f

/** The break between verses, counted out rather than marked. */
private const val GAP_DOTS = 3
private val GAP_DOT_SIZE = 13.dp
private val GAP_DOT_GAP = 5.dp
private const val GAP_DOT_REST = 0.25f
private const val GAP_REST_SCALE = 0.76f
private const val GAP_RUNNING = -1f

/** ArchiveTune's alpha easing (Lyrics.kt at 2973fbb). */
private val SmoothDecelerateEasing = CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f)

/** ArchiveTune waits this long after a manual scroll before it follows the song again (2.seconds). */
private val LyricsPreviewTime = 2.seconds

/** The row being sung at [positionMs], or -1 before the first one. */
private fun activeRow(rows: List<PanelLine>, positionMs: Long): Int =
    rows.indexOfLast { it.timeMs <= positionMs }

// ─── The list ────────────────────────────────────────────────────────────────────────────

@Composable
private fun LyricsList(
    lyrics: Lyrics,
    trackKey: String,
    modifier: Modifier,
    contentPadding: PaddingValues,
    vm: LyricsViewModel,
    /** The lines translated, in the source's order; null while no translation is shown. */
    translations: List<String>? = null,
    /** Shows the lines' romanization under them. */
    romanizing: Boolean = false,
) {
    // Lines picked to share (see ImmersiveLyricsPanel): taps select, the follow waits.
    val selecting by vm.selecting.collectAsState()
    val picked by vm.picked.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val isSynced = remember(lyrics) { lyrics.synced && lyrics.lines.any { it.timeMs > 0L } }
    val rows = remember(lyrics, isSynced) { panelLines(lyrics, isSynced) }
    val duet = remember(lyrics) { lyrics.hasDuet }
    val playing = Graph.currentSongState.playingState.value
    val wordSynced = remember(lyrics) { lyrics.lines.any { !it.words.isNullOrEmpty() } }
    val head = rememberLyricsPlayhead(trackKey, playing && isSynced, if (wordSynced) LYRICS_WORD_FPS else LYRICS_LINE_FPS)
    val clock = head.clock

    // Genius's notes on the lines, read in the background when the song started (App.kt) and kept
    // by track id. A line it explains sits on a soft pill with a small quote mark after its last
    // word; the mark opens the note, and so does a long press anywhere on the line. Tap still seeks.
    val trackId = SongPlayer.nowPlaying.value.uri.substringAfterLast(':')
    val genTitle = Graph.currentSongState.title.value
    val genArtist = Graph.currentSongState.singer.value
    val genLang = com.music.spotui.ui.components.readerLanguage()
    val meaning = com.music.spotui.data.api.GeniusMeaning.currentFor(trackId)
    LaunchedEffect(trackId, genTitle, genArtist) {
        if (meaning == null) com.music.spotui.data.api.GeniusMeaning.prefetch(trackId, genTitle, genArtist, genLang)
    }
    val notes = remember(rows, meaning) {
        meaning?.let { com.music.spotui.ui.components.notesByLine(it, rows.map { r -> r.text }) }.orEmpty()
    }
    var noteOpen by remember(trackKey) { mutableStateOf<Int?>(null) }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    noteOpen?.let { n ->
        com.music.spotui.ui.immersive.sheets.ImmersiveMeaningSheet(
            trackId, genTitle, genArtist, n, coverUrl = Graph.currentSongState.coverUri.value,
        ) { noteOpen = null }
    }
    val noteMeasurer = rememberTextMeasurer(cacheSize = 16)

    val activeRow by remember(rows, isSynced) {
        derivedStateOf { if (!isSynced) -1 else activeRow(rows, clock.longValue) }
    }
    // ArchiveTune's scroll state (Lyrics.kt at 2973fbb), wired to SUNAA: its currentLineIndex
    // is SUNAA's activeRow (from rows/clock above), deferredCurrentLineIndex is what the rows
    // show while seeking/selecting, and isSeeking is SUNAA's playhead discontinuity. There is
    // no lead line and no top placement any more: the line is centred, as upstream centres it.
    var deferredCurrentLineIndex by remember { mutableIntStateOf(0) }
    var previousLineIndex by rememberSaveable { mutableIntStateOf(0) }
    var lastPreviewTime by rememberSaveable { mutableLongStateOf(0L) }
    var isManualScrolling by rememberSaveable { mutableStateOf(false) }
    var initialScrollDone by rememberSaveable { mutableStateOf(false) }
    var shouldScrollToFirstLine by rememberSaveable { mutableStateOf(true) }
    var isSeeking by remember { mutableStateOf(false) }
    val currentLineIndex = activeRow
    // ArchiveTune's two lyrics modes (Lyrics.kt / LyricsV2.kt at 2973fbb): Enhanced is the
    // fluid centred scroll below; V2 Legacy is the customizable one (35% offset, snap past
    // 15, bounce/glow/fill tuning). Both looks read LyricsModePref.
    val lyricsMode = com.music.spotui.data.preferences.LyricsModePref.mode
    val isV2 = lyricsMode == com.music.spotui.data.preferences.LyricsMode.V2
    // ArchiveTune reads the list from its first layout; SUNAA waits for the viewport height.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = currentLineIndex.coerceIn(0, (rows.size - 1).coerceAtLeast(0)))

    // LayoutInfo changes on every scroll frame. Observe only height here so the entire lyrics
    // list is not recomposed for every scrolling pixel.
    val viewportHeight by remember(listState) {
        derivedStateOf { listState.layoutInfo.viewportSize.height }
    }
    val reduceMotion = rememberReduceMotion()
    val blurOk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceMotion

    // SUNAA's seek signal for ArchiveTune's isSeeking: the playhead counts a discontinuity on
    // a seek or a tapped line. deferredCurrentLineIndex follows ArchiveTune: while seeking or
    // selecting, the rows keep showing the line before.
    LaunchedEffect(head.discontinuity) {
        isSeeking = head.discontinuity > 0L
    }

    LaunchedEffect(isSeeking, lastPreviewTime) {
        if (isSeeking) {
            lastPreviewTime = 0L
        } else if (lastPreviewTime != 0L) {
            delay(LyricsPreviewTime)
            isManualScrolling = false
            lastPreviewTime = 0L
        }
    }
    // ArchiveTune V2's resume (MANUAL_SCROLL_TIMEOUT_MS = 3000L, LyricsV2.kt at 2973fbb).
    LaunchedEffect(isV2, isManualScrolling) {
        if (isV2 && isManualScrolling) {
            delay(3000L)
            isManualScrolling = false
        }
    }


    // running. Held as a plain value plus a frame clock rather than an animation per row:
    // sixty rows each with their own Animatable is sixty animations to start and stop on every
    // handover.
    // ArchiveTune's scroll driver (Lyrics.kt, LaunchedEffect(currentLineIndex, lastPreviewTime,
    // initialScrollDone) at 2973fbb), transplanted. SUNAA feeds it its own currentLineIndex
    // (activeRow), its own isSeeking (above) and selecting in place of upstream's selection
    // mode; performSmoothPageScroll itself is upstream's, word for word. The old SUNAA driver
    // (lead target to the top, staggered rows) is gone.
    // ArchiveTune V2's driver (LyricsV2.kt lines 408-430 at 2973fbb), verbatim numbers:
    // 35% from the top, past 15 lines snap to current-2 first, then animateScrollToItem.
    // Its manual flag comes from the same nested scroll below (onPreScroll UserInput),
    // resumed after MANUAL_SCROLL_TIMEOUT_MS = 3000 in the LaunchedEffect under it.
    LaunchedEffect(currentLineIndex, isManualScrolling, isV2) {
        if (!com.music.spotui.data.preferences.LyricsAutoScrollPref.on) return@LaunchedEffect
        if (!isV2 || !isSynced || isManualScrolling || selecting) return@LaunchedEffect
        if (currentLineIndex < 0 || currentLineIndex >= rows.size) return@LaunchedEffect
        val viewportHeightV = listState.layoutInfo.viewportEndOffset - listState.layoutInfo.viewportStartOffset
        val targetOffset = (viewportHeightV * 0.35f).toInt() // Center bias at 35% from top
        val distance = kotlin.math.abs(currentLineIndex - listState.firstVisibleItemIndex)
        if (distance > 15) {
            // Far jump — snap first, then settle
            listState.scrollToItem(
                (currentLineIndex - 2).coerceAtLeast(0),
                0,
            )
        }
        listState.animateScrollToItem(
            index = currentLineIndex,
            scrollOffset = -targetOffset,
        )
        deferredCurrentLineIndex = currentLineIndex
        previousLineIndex = currentLineIndex
    }

    LaunchedEffect(currentLineIndex, lastPreviewTime, initialScrollDone) {
        if (!com.music.spotui.data.preferences.LyricsAutoScrollPref.on) return@LaunchedEffect
        if (!isSynced || isV2) return@LaunchedEffect

        suspend fun performSmoothPageScroll(
            targetIndex: Int,
            isSeek: Boolean = false,
        ) {
            // Don't block on animation - let new scroll requests interrupt old ones

            try {
                val itemInfo = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
                if (itemInfo != null) {
                    // Item is visible, just center it
                    val viewportHeight = listState.layoutInfo.viewportEndOffset - listState.layoutInfo.viewportStartOffset
                    val center = listState.layoutInfo.viewportStartOffset + (viewportHeight / 2)
                    val itemCenter = itemInfo.offset + itemInfo.size / 2
                    val offset = itemCenter - center

                    if (abs(offset) > 5) {
                        listState.animateScrollBy(
                            value = offset.toFloat(),
                            animationSpec =
                                if (isSeek) {
                                    // Faster response for seeking
                                    spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    )
                                } else {
                                    // Smooth auto-scroll
                                    spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessLow,
                                    )
                                },
                        )
                    }
                } else {
                    // Item not visible - use simpler scrollToItem for better performance
                    val firstVisibleIndex = listState.firstVisibleItemIndex
                    val distance = abs(targetIndex - firstVisibleIndex)

                    if (distance > 15) {
                        // Far away - instant scroll to vicinity, then smooth scroll
                        listState.scrollToItem(targetIndex)
                    } else {
                        // Close - just animate
                        listState.animateScrollToItem(
                            index = targetIndex,
                            scrollOffset = 0,
                        )
                    }
                }
            } catch (e: Exception) {
                // Ignore scroll interruptions
            }
        }

        if ((currentLineIndex == 0 && shouldScrollToFirstLine) || !initialScrollDone) {
            shouldScrollToFirstLine = false
            val initialCenterIndex = kotlin.math.max(0, currentLineIndex)
            performSmoothPageScroll(initialCenterIndex)
            initialScrollDone = true
        } else if (currentLineIndex != -1) {
            deferredCurrentLineIndex = currentLineIndex
            if (isSeeking) {
                val seekCenterIndex = kotlin.math.max(0, currentLineIndex)
                performSmoothPageScroll(seekCenterIndex, isSeek = true)
            } else if ((lastPreviewTime == 0L || currentLineIndex != previousLineIndex) && !isManualScrolling && !selecting) {
                if (currentLineIndex != previousLineIndex) {
                    val centerTargetIndex = kotlin.math.max(0, currentLineIndex)
                    performSmoothPageScroll(centerTargetIndex)
                }
            }
        }
        if (currentLineIndex > 0) {
            shouldScrollToFirstLine = true
        }
        previousLineIndex = currentLineIndex
    }


    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    // Enhanced (ArchiveTune LyricsEnhanced.kt at 2973fbb): the real MochaRealm Accompanist
    // KaraokeLyricsView drives rendering, scrolling and the sweep. SUNAA feeds it its lyrics
    // (toAccompanistLyrics), its playhead clock, and tap-to-seek; no SUNAA row code runs.
    if (!isV2) {
        val accState = rememberLyricsLazyListState()
        val appearance = com.music.spotui.ui.components.rememberLyricsAppearance()
        val baseStyle = Immersive.Lyric
        val normalStyle = baseStyle.copy(fontSize = baseStyle.fontSize * appearance.scale * (com.music.spotui.data.preferences.LyricsTextSizePref.sp / 26f), lineHeight = baseStyle.lineHeight * appearance.scale, textMotion = androidx.compose.ui.text.style.TextMotion.Animated)
        val accLyrics = remember(lyrics, translations, romanizing) {
            lyrics.toAccompanistLyrics(
                translationOf = { idx, _ -> if (translations != null) translations.getOrNull(idx) else null },
                romanizationOf = { _, line -> if (romanizing) line.romanization else null },
            )
        }
        val positionProvider = rememberUpdatedState({ clock.longValue.toInt().coerceAtLeast(0) })
        // SUNAA (2026-12-14): the current line sits two lines down from the top, not in the
        // middle, in this panel (half and full height both use this list). The library's
        // anchor is the top edge of the current line, so two lines above it need roughly
        // two line heights plus their spacing: fontSize ~30sp, lineHeight 36sp, spacing
        // 16dp, scaled by the lyrics appearance, measured with the current density.
        // The blur step is set a little below the library default (3f): distance grows the
        // blur above and below alike. The edge fades stay the library defaults, so lines
        // before the two shown above fade out at the top and lines below fade at the bottom.
        val anchorDensity = LocalDensity.current
        val anchorDp = with(anchorDensity) {
            ((normalStyle.lineHeight.value.takeIf { it.isFinite() } ?: normalStyle.fontSize.value)
                * appearance.scale * 2f).sp.toDp() + 32.dp
        }
        KaraokeLyricsView(
            listState = accState,
            lyrics = accLyrics,
            currentPosition = { positionProvider.value() },
            onLineClicked = { line ->
                if (!selecting && com.music.spotui.data.preferences.LyricsClickPref.on) {
                    SongPlayer.logLyricJump(line.start.toLong())
                    head.announceJump()
                    SongPlayer.seekTo(line.start.toLong())
                    SongPlayer.play()
                }
            },
            onLinePressed = { line ->
                if (!selecting) {
                    val idx = lyrics.lines.indexOfFirst { it.timeMs.toInt() == line.start }
                    if (idx >= 0) vm.startSelecting(idx)
                }
            },
            normalLineTextStyle = normalStyle,
            accompanimentLineTextStyle = normalStyle.copy(fontSize = normalStyle.fontSize * 0.6f),
            translationTextStyle = normalStyle.copy(fontSize = normalStyle.fontSize * 0.55f),
            phoneticTextStyle = normalStyle.copy(fontSize = normalStyle.fontSize * 0.55f, textMotion = androidx.compose.ui.text.style.TextMotion.Static),
            textColor = Color.White,
            breathingDotsDefaults = KaraokeBreathingDotsDefaults(breathingDotsColor = Color.White),
            blendMode = androidx.compose.ui.graphics.BlendMode.Plus,
            useBlurEffect = blurOk && com.music.spotui.data.preferences.LyricsBlurPref.on,
            showTranslation = translations != null,
            showPhonetic = romanizing,
            anchor = LyricsAnchor.Fixed(anchorDp),
            // SUNAA (2026-12-14): the bottom fade is short now. Lines below the current line
            // were too faded, so the fade that starts at the bottom of the screen now
            // covers a much shorter band. The lines above and the blur stay as they were.
            // The library has no per-line alpha for lines below the current line, so this
            // is the only way to make them more visible without touching the blur.
            blurDelta = 2.2f, topFade = LyricsFade.ToAnchor(16.dp), bottomFade = LyricsFade.Fraction(0.18f),
            keepAliveZone = 72.dp,
            itemSpacing = (16.dp * (com.music.spotui.data.preferences.LyricsLineSpacingPref.factor / 1.3f)).coerceAtLeast(0.dp),
            scrollAnimationSpec = accTween<Float>(durationMillis = 700, easing = AccCubicBezierEasing(0.2f, 0f, 0f, 1f)),
            modifier = modifier.padding(start = (Immersive.Gutter + contentPadding.calculateStartPadding(layoutDirection) - GLOW_ROOM).coerceAtLeast(0.dp), end = (Immersive.Gutter + contentPadding.calculateEndPadding(layoutDirection) - GLOW_ROOM).coerceAtLeast(0.dp), top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding()),
        )
        return
    }
    // LazyColumn with ArchiveTune's half-viewport centring padding (Lyrics.kt at 2973fbb):
    // the current line centres, with half the viewport above and below it. The padding value
    // is taken from the measured viewport height (the list's own height, read above) rather
    // than upstream's BoxWithConstraints maxHeight, which SUNAA has no constraint for here.
    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(maxOf(10.dp, with(density) { (com.music.spotui.data.preferences.LyricsTextSizePref.sp.sp * (com.music.spotui.data.preferences.LyricsLineSpacingPref.factor - 1f)).toDp() })),
        modifier = modifier
            // ArchiveTune's manual-scroll flag (Lyrics.kt nestedScroll at 2973fbb): a user
            // scroll or fling marks isManualScrolling; the driver above clears it after
            // LyricsPreviewTime. SUNAA's keepScrollInList swallow stays inside the same
            // connection, so a sheet or pager around the panel still never reads the leftover.
            .nestedScroll(
                remember {
                    var lastScrollTime = 0L
                    object : NestedScrollConnection {
                        override fun onPostScroll(
                            consumed: Offset,
                            available: Offset,
                            source: NestedScrollSource,
                        ): Offset {
                            if (!selecting && source == NestedScrollSource.UserInput) {
                                val currentTime = System.currentTimeMillis()
                                // Debounce scroll updates to reduce state changes
                                if (currentTime - lastScrollTime > 50) {
                                    lastPreviewTime = currentTime
                                    isManualScrolling = true
                                    lastScrollTime = currentTime
                                }
                            }
                            return available
                        }

                        override suspend fun onPreFling(available: Velocity): Velocity =
                            if (available.y > 0f && !listState.canScrollBackward) available else Velocity.Zero

                        override suspend fun onPostFling(
                            consumed: Velocity,
                            available: Velocity,
                        ): Velocity {
                            if (!selecting) {
                                lastPreviewTime = System.currentTimeMillis()
                                isManualScrolling = true
                            }
                            return available
                        }
                    }
                },
            )
            .fadingEdges(),
        // ArchiveTune's padding (Lyrics.kt at 2973fbb): half the viewport above and below, so
        // the current line can always centre. SUNAA keeps its gutter/glow insets inside it.
        contentPadding = PaddingValues(
            start = (Immersive.Gutter + contentPadding.calculateStartPadding(layoutDirection) - GLOW_ROOM)
                .coerceAtLeast(0.dp),
            top = contentPadding.calculateTopPadding() +
                with(density) { kotlin.math.max(0, viewportHeight / 2).toDp() },
            end = (Immersive.Gutter + contentPadding.calculateEndPadding(layoutDirection) - GLOW_ROOM)
                .coerceAtLeast(0.dp),
            bottom = contentPadding.calculateBottomPadding() +
                with(density) { kotlin.math.max(0, viewportHeight / 2).toDp() },
        ),

    ) {
        itemsIndexed(rows) { index, row ->
            PanelRow(
                index = index,
                row = row,
                synced = isSynced,
                activeRow = activeRow,
                // ArchiveTune's displayed line: while seeking or selecting, the line before.
                displayedCurrentLineIndex = if (isSeeking || selecting) deferredCurrentLineIndex else currentLineIndex,
                // Reading to pick lines flattens the stack the way reading by hand does.
                browsing = isManualScrolling || selecting,
                isV2 = isV2,
                blurOk = blurOk && com.music.spotui.data.preferences.LyricsBlurPref.on,
                glowing = blurOk,
                clock = clock,
                noteMeasurer = noteMeasurer,
                translation = translations?.getOrNull(row.sourceIndex)?.trim()?.takeIf { it.isNotEmpty() && !it.equals(row.text.trim(), ignoreCase = true) },
                romanizing = romanizing,
                duet = duet,
                onNote = notes[index]?.let { n -> { noteOpen = n } },
                // A line Genius explains opens its note; any other starts picking lines to share.
                onHold = if (selecting) null else notes[index]?.let { n ->
                    {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        noteOpen = n
                    }
                } ?: row.sourceIndex.takeIf { it >= 0 && !row.isGap }?.let { line ->
                    {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        vm.startSelecting(line)
                    }
                },
                selected = picked?.let { row.sourceIndex in it } == true,
                onPick = if (selecting && !row.isGap && row.sourceIndex >= 0) ({
                    if (!vm.pick(row.sourceIndex)) android.widget.Toast.makeText(context, context.getString(R.string.lyrics_select_max, LyricsViewModel.MAX_SHARED_LINES), android.widget.Toast.LENGTH_SHORT).show()
                }) else null,
                onSeek = { timeMs ->
                    if (selecting || !com.music.spotui.data.preferences.LyricsClickPref.on) return@PanelRow
                    SongPlayer.logLyricJump(timeMs)
                    head.announceJump()
                    SongPlayer.seekTo(timeMs)
                    SongPlayer.play()
                },
            )
        }
    }
}

private const val BLUR_SWITCH_MS = 200

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PanelRow(
    index: Int,
    row: PanelLine,
    synced: Boolean,
    activeRow: Int,
    /** ArchiveTune's displayedCurrentLineIndex: the line the row falloff is measured from. */
    displayedCurrentLineIndex: Int,
    browsing: Boolean,
    /** ArchiveTune V2 Legacy (LyricsV2.kt at 2973fbb): the 0.95 inactive scale and tuning. */
    isV2: Boolean = false,
    blurOk: Boolean,
    glowing: Boolean,
    clock: MutableLongState,
    noteMeasurer: TextMeasurer,
    /** The line in the reader's language, shown small under it; null when there is none. */
    translation: String?,
    /** The romanization under the line is shown (the row has one to show: see [PanelLine.romanization]). */
    romanizing: Boolean,
    /** The song has two singers: see [endLane]. */
    duet: Boolean,
    /** Opens the Genius note on this line; null when Genius has none. */
    onNote: (() -> Unit)?,
    onHold: (() -> Unit)?,
    /** Picked to be shared: the row sits on a soft pill. */
    selected: Boolean,
    /** Set while lines are being picked: a tap selects this row instead of seeking. */
    onPick: (() -> Unit)?,
    onSeek: (Long) -> Unit,
) {
    if (!synced && row.isGap) {
        Spacer(Modifier.height(14.dp))
        return
    }

    // ArchiveTune's row specs (Lyrics.kt at 2973fbb), wired to SUNAA's index: the distance is
    // from displayedCurrentLineIndex (the line before, while seeking/selecting), alpha runs on
    // SmoothDecelerateEasing for 400 ms and blur on FastOutSlowInEasing for 300 ms. Only the
    // blur radius values and the 0.95 unsynced alpha are SUNAA's own.
    val distance = abs(index - displayedCurrentLineIndex)
    val isActive = synced && index == activeRow
    val targetAlpha =
        when {
            !synced || (browsing && selected) -> {
                1f
            }

            browsing -> {
                when {
                    index == displayedCurrentLineIndex -> 1f
                    distance == 1 -> 0.72f
                    distance == 2 -> 0.56f
                    distance == 3 -> 0.40f
                    else -> 0.28f
                }
            }

            index == displayedCurrentLineIndex -> {
                1f
            }

            distance == 1 -> {
                0.52f
            }

            distance == 2 -> {
                0.30f
            }

            distance == 3 -> {
                0.18f
            }

            else -> {
                0.10f
            }
        }

    val lineAlpha = animateFloatAsState(
        targetValue = if (!synced) 0.95f else targetAlpha,
        animationSpec =
            tween(
                durationMillis = 400,
                easing = SmoothDecelerateEasing,
            ),
        label = "lyricAlpha",
    )

    val targetBlur =
        when {
            !synced || index == displayedCurrentLineIndex || browsing -> 0.dp

            distance == 1 -> 2.dp

            distance == 2 -> 5.dp

            else -> 12.dp
        }

    val blur = animateDpAsState(
        targetValue = if (!blurOk) 0.dp else targetBlur,
        animationSpec =
            tween(
                durationMillis = 300,
                easing = androidx.compose.animation.core.FastOutSlowInEasing,
            ),
        label = "lyricBlur",
    )

    if (row.isGap) {
        GapRow(row, clock, isActive, blur, lineAlpha, onSeek)
        return
    }

    val appearance = com.music.spotui.ui.components.rememberLyricsAppearance()
    val baseStyle = if (synced) Immersive.Lyric else Immersive.Lyric.copy(fontSize = 26.sp, lineHeight = 33.sp)
    val style = baseStyle.copy(fontSize = baseStyle.fontSize * appearance.scale * (com.music.spotui.data.preferences.LyricsTextSizePref.sp / 26f), lineHeight = baseStyle.lineHeight * appearance.scale)
    val lane = endLane(row, duet)
    val sung = index < activeRow
    val lineStyle = remember(style, row.text, lane) { voiceStyle(style, row.text, lane) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // Where the finger went down and how wide the row was: a tap plays from the word it hit.
    var pressAt by remember { mutableStateOf(Offset.Zero) }
    var pressWidth by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    // ArchiveTune's scale spec (lyricScale at 2973fbb); SUNAA keeps its pressed/inactive values.
    // V2 Legacy scales inactive rows to V2InactiveLineScale = 0.95f (LyricsV2.kt at 2973fbb)
    // on the motion scheme's spatial spec, as upstream does.
    val scale = animateFloatAsState(
        targetValue = when {
            pressed -> PRESSED_SCALE
            isActive || !synced -> 1f
            isV2 -> 0.95f
            else -> INACTIVE_SCALE
        },
        animationSpec = if (isV2) androidx.compose.material3.MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
            else spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        label = "lyricScale",
    )
    // The bloom on the line being sung fades in and out with the line rather than switching.
    val glow by animateFloatAsState(
        targetValue = if (isActive && glowing) GLOW_ALPHA else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "lyricGlow",
    )
    val pickedFill by animateColorAsState(
        if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent,
        tween(180), label = "lyricPicked",
    )
    val shape = Modifier
        .fillMaxWidth()
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
            // Anchored to the left edge (the right one for the second singer), so the words don't
            // slide sideways under the highlight.
            transformOrigin = TransformOrigin(if (lane == true) 1f else 0f, 0.5f)
            alpha = lineAlpha.value
            // What Modifier.blur does, with its radius read here instead of at composition.
            val radius = blur.value.toPx()
            renderEffect = if (radius > 0f) BlurEffect(radius, radius, TileMode.Decal) else null
        }
        .clip(RoundedCornerShape(10.dp))
        .background(pickedFill)
        .then(if (onNote != null) Modifier.drawWithCache {
            // Genius explains this line: each row of its words sits on a faint pill, as Genius
            // marks the lines it explains. Drawn behind the words, inside the row, so the sweep
            // and the glow are untouched and the pill dims and blurs with its line.
            val text = measureNoteLine(noteMeasurer, row.text, lineStyle, size.width.toInt(), GLOW_ROOM.roundToPx())
            val room = GLOW_ROOM.toPx()
            val padH = NOTE_PILL_PAD_H.toPx()
            val inset = NOTE_PILL_INSET.toPx()
            val radius = CornerRadius(NOTE_PILL_RADIUS.toPx())
            val pills = (0 until text.lineCount).mapNotNull { i ->
                val left = text.getLineLeft(i)
                val right = text.getLineRight(i)
                if (right - left < 1f) null
                else Rect(room + left - padH, room + text.getLineTop(i) + inset, room + right + padH, room + text.getLineBottom(i) - inset)
            }
            onDrawBehind {
                pills.forEach { r -> drawRoundRect(NOTE_PILL_COLOR, r.topLeft, r.size, radius) }
            }
        } else Modifier)
        .secondaryClick(onHold)
        .lastPress { at, size -> pressAt = at; pressWidth = size.width }
        .combinedClickable(
            enabled = synced || onHold != null || onPick != null, interactionSource = interaction, indication = null,
            onLongClick = onHold,
            onClick = {
                if (onPick != null) onPick()
                else if (synced && com.music.spotui.data.preferences.LyricsClickPref.on) {
                    val room = with(density) { GLOW_ROOM.roundToPx() }
                    val laid = measureNoteLine(noteMeasurer, row.text, lineStyle, pressWidth, room)
                    onSeek(tapTime(row.swept, laid, pressAt - Offset(room.toFloat(), room.toFloat())))
                }
            },
        )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(shape) {
            NoteLayout(
                text = row.text,
                style = lineStyle,
                measurer = noteMeasurer,
                onNote = onNote,
            ) {
                PanelVoice(
                    row = row,
                    clock = clock,
                    style = lineStyle,
                    isActive = isActive,
                    sung = sung,
                    synced = synced,
                    browsing = browsing,
                    isV2 = isV2,
                    glowAlpha = glow,
                    room = GLOW_ROOM,
                    lane = lane,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            // Under the words, smaller and dimmer, and they take the row's blur and brightness with
            // them: the backing vocals, then the romanization, then the translation. The romanization
            // in italics and the translation a little apart: one says how the line sounds, the other
            // what it means.
            val romanized = row.romanization.takeIf { romanizing }
            if (row.background != null) {
                PanelBackground(
                    row = row, clock = clock, style = secondaryStyle(BACKGROUND_STYLE.copy(fontSize = BACKGROUND_STYLE.fontSize * appearance.scale, lineHeight = BACKGROUND_STYLE.lineHeight * appearance.scale), lane),
                    isActive = isActive, sung = sung, synced = synced, lane = lane,
                    modifier = Modifier.fillMaxWidth().padding(start = GLOW_ROOM, end = GLOW_ROOM, bottom = if (romanized != null || translation != null) 4.dp else GLOW_ROOM),
                )
            }
            if (romanized != null) {
                Text(
                    text = romanized,
                    style = secondaryStyle(ROMANIZATION_STYLE.copy(fontSize = ROMANIZATION_STYLE.fontSize * appearance.scale, lineHeight = ROMANIZATION_STYLE.lineHeight * appearance.scale), lane),
                    color = Immersive.TextSecondary,
                    modifier = Modifier.fillMaxWidth().padding(start = GLOW_ROOM, end = GLOW_ROOM, bottom = if (translation != null) 10.dp else GLOW_ROOM),
                )
            }
            if (translation != null) {
                Text(
                    text = translation,
                    style = secondaryStyle(TRANSLATION_STYLE.copy(fontSize = TRANSLATION_STYLE.fontSize * appearance.scale, lineHeight = TRANSLATION_STYLE.lineHeight * appearance.scale), lane),
                    color = Immersive.TextSecondary,
                    modifier = Modifier.fillMaxWidth().padding(start = GLOW_ROOM, end = GLOW_ROOM, bottom = GLOW_ROOM),
                )
            }
        }
    }
}

/** Over the foot of the panel while lines are picked: what to do, then Cancel and Share. */
@Composable
private fun ShareBar(canShare: Boolean, onCancel: () -> Unit, onShare: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp)).padding(12.dp)) {
        Text(
            text = stringResource(R.string.lyrics_select_hint),
            style = Immersive.Caption,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ImmersiveButton(stringResource(R.string.cancel), onCancel, Modifier.weight(1f))
            ImmersiveButton(
                stringResource(R.string.lyrics_fullscreen_chip_label_share), onShare, Modifier.weight(1f),
                icon = Icons.Rounded.Share, filled = true, enabled = canShare,
            )
        }
    }
}

/** A translated line: well below the lyric's 30 sp, so the sung words stay the focus. */
private val TRANSLATION_STYLE = Immersive.Lyric.copy(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)

/** A romanized line: a translation's size, in italics as a transliteration is set, so the two never read alike. */
private val ROMANIZATION_STYLE = TRANSLATION_STYLE.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)

/** The backing vocals: a little smaller than a translation, and drawn dimmer still (see [PanelBackground]). */
private val BACKGROUND_STYLE = Immersive.Lyric.copy(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
private const val BACKGROUND_ALPHA = 0.7f

/** [base] set at the end of the row for the second singer of a duet, at its start otherwise. */
private fun secondaryStyle(base: TextStyle, lane: Boolean?): TextStyle =
    if (lane == true) base.copy(textAlign = TextAlign.Right) else base

// ─── Genius notes on the lines ───────────────────────────────────────────────────────────

private val NOTE_PILL_COLOR = Color.White.copy(alpha = 0.09f)
private val NOTE_PILL_PAD_H = 7.dp
private val NOTE_PILL_INSET = 3.dp
private val NOTE_PILL_RADIUS = 12.dp
/** The quote mark after an explained line, and the gap before it. */
private val NOTE_MARK_SIZE = 22.dp
private val NOTE_MARK_GAP = 6.dp
/** What the finger has to hit to open the note: larger than the mark it shows. */
private val NOTE_MARK_TOUCH = 40.dp

/**
 * The line's words laid out as the row lays them out: the row's width less the glow room on
 * each side, left to right. The measurer keeps the result, so the pills and the mark share it.
 */
private fun measureNoteLine(measurer: TextMeasurer, text: String, style: TextStyle, rowWidth: Int, room: Int): TextLayoutResult =
    measurer.measure(
        text = text,
        style = style,
        constraints = Constraints(maxWidth = (rowWidth - room * 2).coerceAtLeast(0)),
        layoutDirection = LayoutDirection.Ltr,
    )

/**
 * A lyric row, and when Genius explains it ([onNote] set) the small quote mark that opens the
 * note: just after the last word, centred on that row of text (before it for right-to-left
 * lines). When the last row of words runs too close to the edge for it, the mark goes on a row of
 * its own under the words rather than over them, so nothing the singing lights is ever covered.
 */
@Composable
private fun NoteLayout(
    text: String,
    style: TextStyle,
    measurer: TextMeasurer,
    onNote: (() -> Unit)?,
    modifier: Modifier = Modifier,
    voice: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = {
            voice()
            if (onNote != null) NoteMark(onNote)
        },
    ) { measurables, constraints ->
        val line = measurables[0].measure(constraints)
        val markMeasurable = measurables.getOrNull(1)
        if (markMeasurable == null) {
            return@Layout layout(line.width, line.height) { line.place(0, 0) }
        }
        val mark = markMeasurable.measure(Constraints())
        val room = GLOW_ROOM.roundToPx()
        val laid = measureNoteLine(measurer, text, style, line.width, room)
        val last = (laid.lineCount - 1).coerceAtLeast(0)
        val radius = NOTE_MARK_SIZE.toPx() / 2f
        val lead = NOTE_PILL_PAD_H.toPx() + NOTE_MARK_GAP.toPx() + radius
        val rtl = isRtl(text)
        val inlineX = if (rtl) room + laid.getLineLeft(last) - lead else room + laid.getLineRight(last) + lead
        val fits = if (rtl) inlineX - radius >= 0f else inlineX + radius <= line.width
        val centerX: Float
        val centerY: Float
        val height: Int
        if (fits) {
            centerX = inlineX
            centerY = room + (laid.getLineTop(last) + laid.getLineBottom(last)) / 2f
            height = line.height
        } else {
            centerX = if (rtl) line.width - room - radius else room + radius
            centerY = room + laid.size.height + NOTE_MARK_GAP.toPx() + radius
            height = maxOf(line.height, (centerY + radius + room / 2f).toInt())
        }
        layout(line.width, height) {
            line.place(0, 0)
            mark.place((centerX - mark.width / 2f).toInt(), (centerY - mark.height / 2f).toInt())
        }
    }
}

/** The quote mark itself: a small frosted disc, with a finger-sized target around it. */
@Composable
private fun NoteMark(onOpen: () -> Unit) {
    val label = stringResource(R.string.immersive_genius_note_open)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(NOTE_MARK_TOUCH)
            .clip(CircleShape)
            .immersiveClickable(onClick = onOpen, pressedScale = 0.85f)
            .semantics { contentDescription = label },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(NOTE_MARK_SIZE)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f)),
        ) {
            Icon(
                Icons.Rounded.FormatQuote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

private fun isRtl(text: String): Boolean {
    var rtl = 0
    var ltr = 0
    for (ch in text) {
        if (ch.code in 0xFB1D..0xFB4F) return true
        when (Character.getDirectionality(ch)) {
            Character.DIRECTIONALITY_RIGHT_TO_LEFT,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> rtl++
            Character.DIRECTIONALITY_LEFT_TO_RIGHT -> ltr++
        }
    }
    return rtl > ltr
}

/**
 * The style with an absolute alignment taken from the line's own text direction, or from its
 * duet [endLane] (true the right edge, false the left) when the song has two singers.
 */
private fun voiceStyle(base: TextStyle, text: String, endLane: Boolean? = null): TextStyle {
    val rtl = isRtl(text)
    return base.copy(
        textAlign = if (endLane ?: rtl) TextAlign.Right else TextAlign.Left,
        textDirection = if (rtl) TextDirection.Rtl else TextDirection.Ltr,
    )
}

/**
 * One voice of a row: the whole line lit at once, or swept word by word where the source has
 * word timings.
 */
@Composable
private fun PanelVoice(
    row: PanelLine,
    clock: MutableLongState,
    style: TextStyle,
    isActive: Boolean,
    /** Whether the panel has already left this line behind. */
    sung: Boolean,
    /** Whether the source stamps its lines at all. */
    synced: Boolean,
    browsing: Boolean,
    /** ArchiveTune V2 Legacy: word bounce/glow/fill tuning and the LRC bounce. */
    isV2: Boolean = false,
    glowAlpha: Float,
    room: Dp,
    /** The duet side: see [endLane]. */
    lane: Boolean?,
    modifier: Modifier = Modifier,
) {
    // The line being sung is white; every other one takes a quieter white. Faded across the
    // handover rather than cut, so a line warms as it is reached and cools as it is left.
    // Lyrics with no timing have no line being sung, and stay white throughout.
    val color by animateColorAsState(
        targetValue = com.music.spotui.ui.components.rememberLyricsAppearance().color(if (isActive || !synced) Color.White else Immersive.TextSecondary.copy(alpha = 0.85f)),
        label = "lyricLineColor",
    )
    if (row.isWordSynced && synced) {
        // Every word-synced line goes through the sweep, not just the playing one — a line
        // already sung is fully revealed and one still to come is not, which falls out of the
        // same arithmetic. Animating the tail lets a finished line close up as it dims away.
        val tail by animateFloatAsState(
            targetValue = if (sung) 1f else UNSUNG_ALPHA,
            label = "lyricTail",
        )
        SweptLyricLine(
            line = row.swept,
            clock = clock,
            style = style,
            dimAlpha = tail,
            modifier = modifier,
            // Browsing keeps the sweep but skips the bloom: a playback flourish, not a reading aid.
            glowAlpha = if (browsing) 0f else glowAlpha,
            glowRoom = room,
            feather = isActive,
            color = color,
            alignEnd = lane == true,
            laneLocked = lane != null,
            // ArchiveTune V2's AnimatedWordV2 tuning (LyricsV2.kt at 2973fbb): bounce
            // amplitude, glow intensity and the liquid fill's gradient width, from
            // Settings > Lyrics > Animation Tuning. Enhanced leaves SUNAA's sweep alone.
            v2BounceFactor = if (isV2) com.music.spotui.data.preferences.LyricsV2TuningPref.bounceFactor else 0f,
            v2GlowFactor = if (isV2) com.music.spotui.data.preferences.LyricsV2TuningPref.glowFactor else 0f,
            v2FillWidthDp = if (isV2) com.music.spotui.data.preferences.LyricsV2TuningPref.fillTransitionWidth else 0f,
        )
    } else if (isV2 && isActive && synced && com.music.spotui.data.preferences.LyricsV2TuningPref.lrcBounceEnabled) {
        // ArchiveTune V2's LRC bounce (LyricsLineLrcBounce / LrcBouncingWord at 2973fbb):
        // line-synced words bounce in turn as the line becomes active. SUNAA keeps its
        // own text style and colour; upstream's springs and 40 ms stagger are verbatim.
        PanelLrcBounce(
            text = row.text,
            style = style,
            color = color,
            bounceFactor = com.music.spotui.data.preferences.LyricsV2TuningPref.bounceFactor,
            modifier = modifier.padding(room),
        )
    } else {
        // No word timings, so there is no sweep to light the words as they are sung: the line
        // lights whole, the moment it starts, and holds itself back at the same dim a swept
        // line's unsung words sit at until then.
        val lit by animateFloatAsState(
            targetValue = if (!synced || sung || isActive) 1f else UNSUNG_ALPHA,
            label = "lyricLit",
        )
        Text(
            text = row.text,
            style = style,
            color = color.copy(alpha = lit),
            modifier = modifier.padding(room),
        )
    }
}

/**
 * The backing vocals under a line: swept word by word where the source times them, else lit
 * whole with their line. Smaller than the words and drawn at [BACKGROUND_ALPHA] of them.
 */
@Composable
private fun PanelBackground(
    row: PanelLine,
    clock: MutableLongState,
    style: TextStyle,
    isActive: Boolean,
    sung: Boolean,
    synced: Boolean,
    lane: Boolean?,
    modifier: Modifier = Modifier,
) {
    val color by animateColorAsState(
        targetValue = com.music.spotui.ui.components.rememberLyricsAppearance().color(if (isActive || !synced) Color.White else Immersive.TextSecondary.copy(alpha = 0.85f)),
        label = "lyricBackgroundColor",
    )
    val dimmer = modifier.graphicsLayer { alpha = BACKGROUND_ALPHA }
    val swept = row.backgroundSwept
    if (swept != null && synced) {
        val tail by animateFloatAsState(if (sung) 1f else UNSUNG_ALPHA, label = "lyricBackgroundTail")
        SweptLyricLine(
            line = swept, clock = clock, style = style, dimAlpha = tail, modifier = dimmer,
            rise = false, color = color, alignEnd = lane == true, laneLocked = lane != null,
        )
    } else {
        val lit by animateFloatAsState(if (!synced || sung || isActive) 1f else UNSUNG_ALPHA, label = "lyricBackgroundLit")
        Text(text = row.background.orEmpty(), style = style, color = color.copy(alpha = lit), modifier = dimmer)
    }
}

/**
 * A break counts itself out rather than being marked: three dots lighting in turn across the
 * interlude, so a long one reads as time running down. The row itself opens and closes with
 * the break, so the list carries no dead space through the verses either side of it.
 */
@Composable
private fun GapRow(
    row: PanelLine,
    clock: MutableLongState,
    isActive: Boolean,
    blur: State<Dp>,
    lineAlpha: State<Float>,
    onSeek: (Long) -> Unit,
) {
    val until = row.untilMs
    // How far through the break the song is, held at 0 before it and 1 after: the dots read
    // the clock only while it is running, so a break that is not playing never redraws.
    val gapFill = remember(row, until, clock) {
        derivedStateOf(structuralEqualityPolicy()) {
            val now = clock.longValue
            when {
                now <= row.timeMs -> 0f
                now >= until -> 1f
                else -> GAP_RUNNING
            }
        }
    }
    val swell by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(durationMillis = if (isActive) 400 else 350, easing = LYRIC_EASING),
        label = "gapSwell",
    )
    val instrumental = stringResource(R.string.immersive_lyrics_instrumental)
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .height((GAP_ROW_HEIGHT + GAP_ROW_SPACING) * swell)
            .clipToBounds(),
    ) {
        Box(
            modifier = Modifier
                // Its own layer, outside the clip and the grow below: the dots blur at the full
                // radius and the blur bleeds past the rounded rect, as a sung line's does.
                .graphicsLayer {
                    val radius = blur.value.toPx()
                    renderEffect = if (radius > 0f) BlurEffect(radius, radius, TileMode.Decal) else null
                }
                .clip(RoundedCornerShape(10.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    onSeek(row.timeMs)
                }
                // Matches the inset every sung line carries, so the rhythm of the list doesn't
                // break at a break.
                .padding(GLOW_ROOM)
                .size(width = GAP_DOT_SIZE * 3 + GAP_DOT_GAP * 2, height = GAP_DOT_SIZE)
                .graphicsLayer {
                    val grow = GAP_REST_SCALE + (1f - GAP_REST_SCALE) * swell
                    scaleX = grow
                    scaleY = grow
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    alpha = lineAlpha.value * swell
                }
                .drawBehind {
                    val span = (until - row.timeMs).coerceAtLeast(1L)
                    val through = gapFill.value.takeUnless { it == GAP_RUNNING }
                        ?: ((clock.longValue - row.timeMs).toFloat() / span).coerceIn(0f, 1f)
                    val radius = GAP_DOT_SIZE.toPx() / 2f
                    val stride = (GAP_DOT_SIZE + GAP_DOT_GAP).toPx()
                    repeat(GAP_DOTS) { dot ->
                        // Each dot owns its share of the break and fills across it.
                        val lit = (through * GAP_DOTS - dot).coerceIn(0f, 1f)
                        drawCircle(
                            color = Color.White.copy(alpha = GAP_DOT_REST + (1f - GAP_DOT_REST) * lit),
                            radius = radius,
                            center = Offset(radius + dot * stride, size.height / 2f),
                        )
                    }
                }
                .semantics { contentDescription = instrumental },
        )
    }
}

// ─── Loading skeleton ────────────────────────────────────────────────────────────────────

/**
 * The shape of the page the lyrics are going to fill: one entry per line of the song, and one
 * number per row that line wraps to. Text is blocks with ragged bottoms.
 */
private val SKELETON_BLOCKS = listOf(
    floatArrayOf(0.97f, 0.54f),
    floatArrayOf(0.92f, 0.99f, 0.41f),
    floatArrayOf(0.68f),
    floatArrayOf(0.95f, 0.73f),
    floatArrayOf(0.89f, 0.96f, 0.37f),
)
private val SKELETON_BAR = 26.dp
private val SKELETON_LEADING = 15.dp
private val SKELETON_BLOCK_GAP = 35.dp
private const val SKELETON_PERIOD_MS = 1_400

@Composable
private fun LyricsSkeleton(modifier: Modifier = Modifier) {
    // Under "reduce motion" the band stays off the bars: flat placeholders, nothing endless running.
    val sweep = if (rememberReduceMotion()) null else rememberInfiniteTransition(label = "lyricsSkeleton").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(SKELETON_PERIOD_MS, easing = LinearEasing)),
        label = "sweep",
    )
    BoxWithConstraints(modifier.padding(top = 40.dp)) {
        // Every bar sweeps against the width of the column rather than its own, so one band
        // crosses the whole page.
        val column = maxWidth
        Column(verticalArrangement = Arrangement.spacedBy(SKELETON_BLOCK_GAP)) {
            SKELETON_BLOCKS.forEach { rows ->
                Column(verticalArrangement = Arrangement.spacedBy(SKELETON_LEADING)) {
                    rows.forEach { fraction ->
                        Box(
                            Modifier
                                .fillMaxWidth(fraction)
                                .height(SKELETON_BAR)
                                .clip(RoundedCornerShape(4.dp))
                                // Read in the draw block, not the body: all any bar needs per
                                // frame is a fresh gradient.
                                .drawWithCache {
                                    val full = column.toPx()
                                    val band = full * 0.45f
                                    val startX = -band + (sweep?.value ?: 0f) * (full + band * 2)
                                    val brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.10f),
                                            Color.White.copy(alpha = 0.26f),
                                            Color.White.copy(alpha = 0.10f),
                                        ),
                                        startX = startX,
                                        endX = startX + band,
                                    )
                                    onDrawBehind { drawRect(brush) }
                                },
                        )
                    }
                }
            }
        }
    }
}

/** The part of the window left under the last line of synced lyrics (see the list's padding). */
private const val LAST_LINE_ROOM = 0.35f

/**
 * ArchiveTune V2's LRC bounce (LyricsLineLrcBounce / LrcBouncingWord, LyricsV2.kt at
 * 2973fbb): each word scales to 1 + 0.045*bounceFactor and floats -5*bounceFactor px,
 * 40 ms apart, on upstream's two springs. Only the active line-synced line bounces.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun PanelLrcBounce(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    color: Color,
    bounceFactor: Float,
    modifier: Modifier = Modifier,
) {
    val words = remember(text) { text.split(Regex("(?<=\\s)")) }
    val scaleAnimatables = remember(words.size) { List(words.size) { androidx.compose.animation.core.Animatable(1f) } }
    val floatAnimatables = remember(words.size) { List(words.size) { androidx.compose.animation.core.Animatable(0f) } }
    LaunchedEffect(text, bounceFactor) {
        if (bounceFactor == 0f) return@LaunchedEffect
        kotlinx.coroutines.coroutineScope {
        words.indices.forEach { i ->
            launch {
                kotlinx.coroutines.delay(i * 40L)
                try {
                    scaleAnimatables[i].animateTo(
                        targetValue = 1f + 0.045f * bounceFactor,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
                    )
                    scaleAnimatables[i].animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                    )
                } finally {
                    withContext(kotlinx.coroutines.NonCancellable) { scaleAnimatables[i].snapTo(1f) }
                }
            }
            launch {
                kotlinx.coroutines.delay(i * 40L)
                try {
                    floatAnimatables[i].animateTo(
                        targetValue = -5f * bounceFactor,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
                    )
                    floatAnimatables[i].animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                    )
                } finally {
                    withContext(kotlinx.coroutines.NonCancellable) { floatAnimatables[i].snapTo(0f) }
                }
            }
        }
        }
    }
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
    ) {
        words.forEachIndexed { i, word ->
            Text(
                text = word,
                style = style,
                color = color,
                modifier = Modifier.graphicsLayer {
                    scaleX = scaleAnimatables[i].value
                    scaleY = scaleAnimatables[i].value
                    translationY = floatAnimatables[i].value
                },
            )
        }
    }
}
