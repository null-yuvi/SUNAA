/*
 * ArchiveTune (2026) / SUNAA (2026) — Apple Music player, transplanted into SUNAA.
 * Original GPL-3.0 source attribution is preserved in THIRD_PARTY_NOTICES.md (in the SUNAA source).
 * SUNAA is a fork of Myspoti (https://github.com/kota-zo/myspoti), GPL-3.0.
 *
 * SUNAA's AppleMusicPlayer.kt (V2) rebuilt on SUNAA's ImmersivePlayerState/
 * ImmersivePlayerActions bridge: black background, blurred cover at 1.2x behind a sharp
 * cover that fades at the bottom, 28.dp padding, star/more chips, thin seek with
 * elapsed / -remaining, oversized transport, flat volume row, lyrics / devices / queue row,
 * shared-element morph cover -> lyrics/queue with a 56.dp mini header, 5 s auto-hide of the
 * controls while a panel is open, swipe-up on the controls to open the queue.
 * SUNAA's Canvas/video branches, quality chip, anchored lyrics menu and its own lyrics/queue
 * screens are left out: SUNAA's blur transformation, ImmersiveLyricsPanel,
 * ImmersiveQueuePanel and song-options sheet stand in (Lyrics V2 is a later phase).
 */
package com.music.spotui.ui.immersive.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import app.myspoti.engine.R
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.bumptech.glide.integration.compose.placeholder
import com.music.spotui.data.preferences.PlayerVolumePref
import com.music.spotui.di.Haptics
import com.music.spotui.ui.components.DevicesSheet
import com.music.spotui.ui.immersive.lyrics.ImmersiveLyricsPanel
import com.music.spotui.ui.immersive.lyrics.ImmersiveQueuePanel
import com.music.spotui.ui.immersive.sheets.ImmersiveSongOptionsSheet
import com.music.spotui.ui.look.ThinSlider
import kotlin.math.abs

private val AppleMusicContentPadding = 28.dp
private val AppleMusicControlsLift = 28.dp
private val AppleMusicChipSize = 34.dp
private val AppleMusicChipIconSize = 18.dp
private val AppleMusicTransportIconSize = 48.dp
private val AppleMusicPlayPauseIconSize = 80.dp
private val AppleMusicPlayPauseSpinnerSize = 48.dp
private val AppleMusicBottomIconSize = 26.dp
private val AppleMusicBottomButtonSize = 48.dp
private val AppleMusicMiniArtworkSize = 56.dp
private const val AmCoverBlurScale = 1.2f
private const val AmLyricsBackdropMorphMs = 650
private const val AppleMusicLyricsContentDeferMs = 160L
private const val AppleMusicLyricsControlsAutoHideDelayMs = 5_000L
private const val ControlsGesturePokeThrottleMs = 1_000L

private enum class AppleMorph { COVER, QUEUE, LYRICS }

/**
 * SUNAA's Apple Music (V2) player on SUNAA's bridge. Portrait is SUNAA's layout; landscape
 * keeps the same stack (cover on top, controls below) so no control is ever out of reach.
 */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalGlideComposeApi::class)
@Composable
fun AppleMusicPlayer(
    state: ImmersivePlayerState,
    actions: ImmersivePlayerActions,
    navController: NavController? = null,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var queueOpen by rememberSaveable(state.trackId, state.title) { mutableStateOf(false) }
    var lyricsOpen by rememberSaveable(state.trackId, state.title) { mutableStateOf(false) }
    val morphOpen = queueOpen || lyricsOpen
    val toggleQueue = { lyricsOpen = false; queueOpen = !queueOpen }
    val toggleLyrics = { queueOpen = false; lyricsOpen = !lyricsOpen }
    val restoreCover = { queueOpen = false; lyricsOpen = false }
    BackHandler(enabled = morphOpen) { restoreCover() }

    // SUNAA: controls auto-hide after 5 s while lyrics/queue is open; a tap/scrub/volume pokes
    // them back (throttled to 1 s for gestures).
    var controlsExpanded by remember { mutableStateOf(true) }
    var revealToken by remember { mutableIntStateOf(0) }
    LaunchedEffect(lyricsOpen, queueOpen) { controlsExpanded = true }
    val poke = remember { { revealToken++ } }
    val lastPoke = remember { longArrayOf(0L) }
    val pokeThrottled = remember {
        {
            val now = android.os.SystemClock.uptimeMillis()
            if (now - lastPoke[0] >= ControlsGesturePokeThrottleMs) { lastPoke[0] = now; revealToken++ }
        }
    }
    LaunchedEffect(lyricsOpen, queueOpen, revealToken) {
        controlsExpanded = true
        if (!morphOpen) return@LaunchedEffect
        kotlinx.coroutines.delay(AppleMusicLyricsControlsAutoHideDelayMs)
        controlsExpanded = false
    }
    val controlsVisible = !morphOpen || controlsExpanded

    var lyricsReady by remember { mutableStateOf(false) }
    LaunchedEffect(lyricsOpen) {
        if (!lyricsOpen) { lyricsReady = false; return@LaunchedEffect }
        lyricsReady = false
        kotlinx.coroutines.delay(AppleMusicLyricsContentDeferMs)
        lyricsReady = true
    }
    val backdropProgress by animateFloatAsState(
        if (lyricsOpen) 1f else 0f,
        tween(AmLyricsBackdropMorphMs, easing = FastOutSlowInEasing),
        label = "amLyricsBackdrop",
    )

    var showMenu by remember { mutableStateOf(false) }
    var showDevices by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    var showQuality by remember { mutableStateOf(false) }
    val volume = rememberPlayerVolume()
    val scrub = rememberPlayerScrub(state.trackId.ifBlank { state.title }, state.positionMs, state.durationMs)

    BoxWithConstraints(modifier.fillMaxSize().background(Color.Black)) {
        // Blurred cover behind everything (SUNAA: 1.2x, drifting to 2.4x under lyrics; SUNAA's
        // bitmap blur stands in for the GPU blur, the drift itself is kept only as the scale morph).
        Box(Modifier.matchParentSize().clipToBounds(), contentAlignment = Alignment.Center) {
            GlideImage(
                model = state.coverUrl.takeIf { it.isNotBlank() },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                loading = placeholder(R.drawable.placeholder),
                failure = placeholder(R.drawable.placeholder),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = AmCoverBlurScale + (2.4f - AmCoverBlurScale) * backdropProgress
                        scaleX = s; scaleY = s
                        compositingStrategy = CompositingStrategy.Offscreen
                    },
                requestBuilderTransform = { it.override(360).transform(AppleBlurTransformation) },
            )
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.25f),
                    0.5f to Color.Black.copy(alpha = 0.40f),
                    1f to Color.Black.copy(alpha = 0.65f),
                )
            )
        )

        Column(
            Modifier
                .fillMaxSize()
                .pointerInput(lyricsOpen, queueOpen) {
                    if (!lyricsOpen && !queueOpen) return@pointerInput
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        poke()
                    }
                },
        ) {
            BoxWithConstraints(Modifier.weight(1f)) {
                val miniHeaderHeight = AppleMusicMiniArtworkSize + 16.dp
                SharedTransitionLayout(Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = when {
                            queueOpen -> AppleMorph.QUEUE
                            lyricsOpen -> AppleMorph.LYRICS
                            else -> AppleMorph.COVER
                        },
                        transitionSpec = {
                            fadeIn(tween(320, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(320, easing = FastOutSlowInEasing))
                        },
                        modifier = Modifier.fillMaxSize(),
                        label = "AppleMusicMorph",
                    ) { target ->
                        if (target == AppleMorph.COVER) {
                            Box(Modifier.fillMaxSize()) {
                                AppleSharpArtwork(state.coverUrl, fadeBottom = true, modifier = Modifier.fillMaxSize())
                            }
                        } else {
                            Box(Modifier.fillMaxSize().statusBarsPadding()) {
                                Column(Modifier.fillMaxSize()) {
                                    AppleMiniHeader(
                                        state = state, actions = actions,
                                        onToggleLike = actions.toggleLike,
                                        onMore = { showMenu = true },
                                        onArtworkClick = restoreCover,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    if (target == AppleMorph.QUEUE) {
                                        // SUNAA's three wide actions over the queue, then SUNAA's list.
                                        AppleQueueActions(
                                            shuffleOn = state.shuffle || state.smart,
                                            repeatMode = state.repeatMode,
                                            onShuffle = actions.toggleShuffle,
                                            onRepeat = actions.cycleRepeat,
                                            onSleep = { showSleep = true },
                                        )
                                        ImmersiveQueuePanel(Modifier.weight(1f), PaddingValues(horizontal = 12.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                // Fade the lyrics in/out (SUNAA: 400/300 ms).
                val lyricAlpha by animateFloatAsState(
                    if (lyricsOpen) 1f else 0f,
                    tween(if (lyricsOpen) 400 else 300, easing = FastOutSlowInEasing),
                    label = "amLyricsFade",
                )
                if (lyricsOpen || lyricAlpha > 0.01f) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(maxHeight - miniHeaderHeight)
                            .offset(y = miniHeaderHeight + 24.dp)
                            .graphicsLayer { alpha = lyricAlpha },
                    ) {
                        if (lyricsReady) {
                            ImmersiveLyricsPanel(
                                Modifier.fillMaxSize().padding(horizontal = AppleMusicContentPadding - 16.dp),
                                PaddingValues(bottom = 120.dp),
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 6 },
                exit = fadeOut(tween(140)) + slideOutVertically(tween(140)) { it / 8 },
            ) {
                AppleControlsColumn(
                    state = state, actions = actions, scrub = scrub, volume = volume,
                    isLyricsActive = lyricsOpen, isQueueActive = queueOpen,
                    onToggleLyrics = toggleLyrics, onToggleQueue = toggleQueue,
                    onMore = { showMenu = true }, onDevices = { showDevices = true },
                    onPoke = pokeThrottled,
                    onSource = { showQuality = true },
                    modifier = Modifier.fillMaxWidth().offset(y = -AppleMusicControlsLift),
                )
            }
            if (!controlsVisible) Spacer(Modifier.height(28.dp))
        }
    }

    if (showDevices) DevicesSheet { showDevices = false }
    if (showSleep) com.music.spotui.ui.immersive.sheets.ImmersiveSleepTimerSheet { showSleep = false }
    if (showQuality) com.music.spotui.ui.components.QualitySheet { showQuality = false }
    val song = state.song
    if (showMenu && song != null && navController != null) {
        ImmersiveSongOptionsSheet(
            song = song, navController = navController, context = context,
            onDismiss = { showMenu = false }, nowPlaying = true,
            onOpenQueue = { queueOpen = true; lyricsOpen = false },
            lyricsOpen = lyricsOpen,
        )
    }
}

@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun AppleSharpArtwork(coverUrl: String, fadeBottom: Boolean, modifier: Modifier = Modifier) {
    val fadeBrush = remember {
        Brush.verticalGradient(0.62f to Color.Black, 1f to Color.Transparent)
    }
    Box(
        modifier.then(
            if (fadeBottom) Modifier
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(brush = fadeBrush, blendMode = BlendMode.DstIn)
                }
            else Modifier
        ),
    ) {
        GlideImage(
            model = coverUrl.takeIf { it.isNotBlank() },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            loading = placeholder(R.drawable.placeholder),
            failure = placeholder(R.drawable.placeholder),
            modifier = Modifier.fillMaxSize(),
            requestBuilderTransform = { it.override(640) },
        )
    }
}

@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun AppleMiniHeader(
    state: ImmersivePlayerState,
    actions: ImmersivePlayerActions,
    onToggleLike: () -> Unit,
    onMore: () -> Unit,
    onArtworkClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.padding(horizontal = AppleMusicContentPadding, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(AppleMusicMiniArtworkSize).clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onArtworkClick),
        ) {
            if (state.coverUrl.isNotBlank()) {
                GlideImage(
                    model = state.coverUrl, contentDescription = null,
                    contentScale = ContentScale.Crop,
                    loading = placeholder(R.drawable.placeholder),
                    failure = placeholder(R.drawable.placeholder),
                    modifier = Modifier.fillMaxSize(),
                    requestBuilderTransform = { it.override(144) },
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            AppleMarqueeText(
                text = state.title, bold = true,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White, onClick = actions.openAlbum,
            )
            AppleMarqueeText(
                text = state.artist, bold = false,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White.copy(alpha = 0.7f), onClick = actions.openArtist,
            )
        }
        AppleChip(
            iconRes = if (state.liked) R.drawable.player_star_filled else R.drawable.player_star,
            contentDescription = null, onClick = onToggleLike,
        )
        Spacer(Modifier.width(8.dp))
        AppleChip(iconRes = R.drawable.player_more_horiz, contentDescription = null, onClick = onMore)
    }
}

@Composable
private fun AppleMarqueeText(
    text: String, bold: Boolean,
    style: androidx.compose.ui.text.TextStyle,
    color: Color, onClick: () -> Unit,
) {
    val layout = remember { mutableStateOf<TextLayoutResult?>(null) }
    var viewport by remember { mutableStateOf(0) }
    val overflow = viewport > 0 && (layout.value?.size?.width ?: 0) > viewport
    Box(
        (if (overflow) Modifier.fadingEdge(horizontal = 16.dp) else Modifier)
            .fillMaxWidth().clipToBounds()
            .onSizeChanged { viewport = it.width }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClick() },
    ) {
        Text(
            text = text, style = style,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = color, maxLines = 1, overflow = TextOverflow.Ellipsis,
            onTextLayout = { layout.value = it },
            modifier = Modifier.fillMaxWidth().basicMarquee(iterations = Int.MAX_VALUE),
        )
    }
}

@Composable
private fun AppleControlsColumn(
    state: ImmersivePlayerState,
    actions: ImmersivePlayerActions,
    scrub: PlayerScrub,
    volume: PlayerVolume,
    isLyricsActive: Boolean,
    isQueueActive: Boolean,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onMore: () -> Unit,
    onDevices: () -> Unit,
    onPoke: () -> Unit,
    onSource: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val compact = screenHeight < 720.dp
    val veryCompact = screenHeight < 620.dp
    val titleToScrubber = if (veryCompact) 8.dp else if (compact) 14.dp else 20.dp
    val scrubberToTransport = if (veryCompact) 12.dp else if (compact) 14.dp else 18.dp
    val transportToVolume = if (veryCompact) 8.dp else if (compact) 12.dp else 16.dp
    val volumeToActions = if (veryCompact) 12.dp else if (compact) 16.dp else 22.dp
    val transportSize = if (veryCompact) 40.dp else if (compact) 44.dp else AppleMusicTransportIconSize
    val playPauseSize = if (veryCompact) 67.dp else if (compact) 73.dp else AppleMusicPlayPauseIconSize
    val showVolume = PlayerVolumePref.on

    var swipeAcc by remember { mutableStateOf(0f) }
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = AppleMusicContentPadding)
            .navigationBarsPadding()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var accumulated = 0f
                    var activated = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull() ?: break
                        if (change.changedToUp()) break
                        val dy = change.positionChange().y
                        if (!activated) {
                            if (dy < 0f) accumulated += dy
                            if (abs(accumulated) > 72f) { activated = true; swipeAcc = accumulated }
                        } else if (dy < 0f) {
                            swipeAcc += dy
                            if (abs(swipeAcc) > 120f) { onToggleQueue(); break }
                        }
                    }
                    swipeAcc = 0f
                }
            },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                AppleMarqueeText(
                    text = state.title, bold = true,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White, onClick = actions.openAlbum,
                )
                Spacer(Modifier.height(2.dp))
                AppleMarqueeText(
                    text = state.artist, bold = false,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.64f), onClick = actions.openArtist,
                )
            }
            Spacer(Modifier.width(12.dp))
            AppleChip(
                iconRes = if (state.liked) R.drawable.player_star_filled else R.drawable.player_star,
                contentDescription = stringResource(if (state.liked) R.string.immersive_player_unlike else R.string.immersive_player_like),
                onClick = actions.toggleLike,
            )
            Spacer(Modifier.width(8.dp))
            AppleChip(
                iconRes = R.drawable.player_more_horiz,
                contentDescription = stringResource(R.string.immersive_player_more),
                onClick = { Haptics.click(); onMore() },
            )
        }

        Spacer(Modifier.height(titleToScrubber))

        // Seek: SUNAA's scrub state (settle after release), in the slider style picked in
        // Appearance; SUNAA's own flat bar is the default.
        val sliderStyle = com.music.spotui.data.preferences.SliderStylePref.style
        if (sliderStyle == com.music.spotui.data.preferences.SliderStyle.DEFAULT) {
            ThinSlider(
                value = { scrub.shown(state.positionMs(), state.durationMs) },
                onValueChange = { onPoke(); scrub.drag(it) },
                onValueChangeFinished = {
                    onPoke()
                    scrub.release { f -> actions.seekTo((f * (state.seekLengthMs?.invoke() ?: state.durationMs)).toLong()) }
                },
                loading = state.buffering && !scrub.scrubbing,
                idleHeight = 7.dp, activeHeight = 10.dp,
                activeColor = Color.White.copy(alpha = 0.85f),
                inactiveColor = Color.White.copy(alpha = 0.28f),
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            com.music.spotui.ui.look.StyledPlaybackSlider(
                style = sliderStyle,
                value = { scrub.shown(state.positionMs(), state.durationMs) },
                onValueChange = { onPoke(); scrub.drag(it) },
                onValueChangeFinished = {
                    onPoke()
                    scrub.release { f -> actions.seekTo((f * (state.seekLengthMs?.invoke() ?: state.durationMs)).toLong()) }
                },
                activeColor = Color.White.copy(alpha = 0.9f),
                isPlaying = state.playing && !state.buffering && !scrub.scrubbing,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(4.dp))
        AppleTimeRow(state = state, scrub = scrub, onSource = onSource)

        Spacer(Modifier.height(scrubberToTransport))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppleTransportButton(R.drawable.apple_skip_previous, stringResource(R.string.immersive_player_previous), transportSize) {
                Haptics.click(); actions.previous()
            }
            Box(Modifier.size(playPauseSize + 20.dp).clip(CircleShape), contentAlignment = Alignment.Center) {
                if (state.buffering) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(AppleMusicPlayPauseSpinnerSize), strokeWidth = 3.dp)
                } else {
                    AppleTransportButton(
                        if (state.playing) R.drawable.pause_applemusic else R.drawable.play_applemusic,
                        stringResource(if (state.playing) R.string.immersive_player_pause else R.string.immersive_player_play),
                        playPauseSize,
                    ) { Haptics.click(); actions.playPause() }
                }
            }
            AppleTransportButton(R.drawable.apple_skip_next, stringResource(R.string.immersive_player_next), transportSize) {
                Haptics.click(); actions.next()
            }
        }

        if (showVolume) {
            Spacer(Modifier.height(transportToVolume))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                val level = volume.level.value
                Icon(
                    painterResource(if (level <= 0.001f) R.drawable.player_volume_off else R.drawable.player_volume_min),
                    contentDescription = stringResource(R.string.immersive_player_volume_down),
                    tint = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.size(AppleMusicChipIconSize),
                )
                Spacer(Modifier.width(12.dp))
                ThinSlider(
                    value = level,
                    onValueChange = { onPoke(); volume.drag(it) },
                    onValueChangeFinished = volume::release,
                    idleHeight = 6.dp, activeHeight = 10.dp,
                    activeColor = Color.White, inactiveColor = Color.White.copy(alpha = 0.28f),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                Icon(
                    painterResource(R.drawable.player_volume_up),
                    contentDescription = stringResource(R.string.immersive_player_volume_up),
                    tint = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.size(AppleMusicChipIconSize),
                )
            }
            Spacer(Modifier.height(volumeToActions))
        } else {
            Spacer(Modifier.height(volumeToActions))
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppleBottomButton(R.drawable.player_lyrics, stringResource(if (isLyricsActive) R.string.immersive_player_lyrics_close else R.string.immersive_player_lyrics),
                if (isLyricsActive) Color.White else Color.White.copy(alpha = 0.85f)) { Haptics.click(); onToggleLyrics() }
            AppleBottomButton(R.drawable.cast, stringResource(R.string.immersive_player_devices),
                if (state.deviceName != null) Color.White else Color.White.copy(alpha = 0.85f)) { Haptics.click(); onDevices() }
            AppleBottomButton(R.drawable.player_queue_music, stringResource(if (isQueueActive) R.string.immersive_player_queue_close else R.string.immersive_player_queue),
                if (isQueueActive) Color.White else Color.White.copy(alpha = 0.85f)) { Haptics.click(); onToggleQueue() }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun AppleTimeRow(state: ImmersivePlayerState, scrub: PlayerScrub, onSource: () -> Unit) {
    val duration = state.durationMs.coerceAtLeast(0L)
    val shown = scrub.shown(state.positionMs(), duration)
    val elapsed = (shown * duration).toLong()
    Box(Modifier.fillMaxWidth()) {
        Text(
            formatTime(elapsed),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.align(Alignment.CenterStart),
        )
        // SUNAA's chip between the times: SUNAA's own source badge (the real format).
        PlaybackQualityBadge(
            state = state,
            onSource = onSource,
            onSourceLong = onSource,
            modifier = Modifier.align(Alignment.Center),
        )
        Text(
            "-" + formatTime((duration - elapsed).coerceAtLeast(0L)),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

/**
 * SUNAA's queue header: three wide rounded buttons (shuffle, repeat, sleep timer) above the list.
 * SUNAA's own queue list follows under them.
 */
@Composable
private fun AppleQueueActions(
    shuffleOn: Boolean,
    repeatMode: Int,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onSleep: () -> Unit,
) {
    val sleepOn = com.music.spotui.di.SongPlayer.sleepEndsAt.value != null
    Row(
        Modifier.fillMaxWidth().padding(horizontal = AppleMusicContentPadding, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AppleQueueAction(
            icon = BitChordPlayerIcons.Shuffle,
            label = null,
            active = shuffleOn,
            modifier = Modifier.weight(1f),
            onClick = { Haptics.click(); onShuffle() },
        )
        AppleQueueAction(
            icon = BitChordPlayerIcons.Repeat,
            label = if (repeatMode == ImmersiveRepeat.ONE) "1" else null,
            active = repeatMode != ImmersiveRepeat.OFF,
            modifier = Modifier.weight(1f),
            onClick = { Haptics.click(); onRepeat() },
        )
        AppleQueueAction(
            icon = Icons.Rounded.Bedtime,
            label = null,
            active = sleepOn,
            modifier = Modifier.weight(1f),
            onClick = { Haptics.click(); onSleep() },
        )
    }
}

@Composable
private fun AppleQueueAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String?,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg by androidx.compose.animation.animateColorAsState(
        if (active) Color.White.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.12f),
        label = "appleQueueActionBg",
    )
    Row(
        modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = ripple(bounded = true)) { onClick() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        if (label != null) {
            Spacer(Modifier.width(6.dp))
            Text(label, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun AppleChip(iconRes: Int, contentDescription: String?, onClick: () -> Unit) {
    Box(
        Modifier.size(AppleMusicChipSize).clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .clickable { Haptics.click(); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(iconRes), contentDescription, tint = Color.White, modifier = Modifier.size(AppleMusicChipIconSize))
    }
}

@Composable
private fun AppleTransportButton(iconRes: Int, description: String, iconSize: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    Box(
        Modifier.size(iconSize + 20.dp).clip(CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = ripple(bounded = false, radius = (iconSize + 20.dp) / 2)) {
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(iconRes), description, tint = Color.White, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun AppleBottomButton(iconRes: Int, description: String, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(AppleMusicBottomButtonSize).clip(CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = ripple(bounded = false, radius = AppleMusicBottomButtonSize / 2)) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(iconRes), description, tint = tint, modifier = Modifier.size(AppleMusicBottomIconSize))
    }
}

private fun Modifier.fadingEdge(horizontal: androidx.compose.ui.unit.Dp) = this
    .graphicsLayer(alpha = 0.99f)
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color.Black),
                startX = 0f, endX = horizontal.toPx(),
            ),
            blendMode = BlendMode.DstIn,
        )
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Black, Color.Transparent),
                startX = size.width - horizontal.toPx(), endX = size.width,
            ),
            blendMode = BlendMode.DstIn,
        )
    }

/** SUNAA's backdrop blur (same box blur as the Immersive player's portrait backdrop). */
private object AppleBlurTransformation : com.bumptech.glide.load.resource.bitmap.BitmapTransformation() {
    private val ID_BYTES = "sunaa.apple.blur.v1".toByteArray(Charsets.UTF_8)
    override fun updateDiskCacheKey(messageDigest: java.security.MessageDigest) {
        messageDigest.update(ID_BYTES)
    }

    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = ID_BYTES.contentHashCode()

    override fun transform(
        pool: com.bumptech.glide.load.engine.bitmap_recycle.BitmapPool,
        toTransform: android.graphics.Bitmap,
        outWidth: Int,
        outHeight: Int,
    ): android.graphics.Bitmap {
        val w = toTransform.width.coerceAtLeast(1)
        val h = toTransform.height.coerceAtLeast(1)
        val out = pool.get(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val src = if (toTransform.config == android.graphics.Bitmap.Config.ARGB_8888) toTransform
        else toTransform.copy(android.graphics.Bitmap.Config.ARGB_8888, false)
        val a = IntArray(w * h)
        val b = IntArray(w * h)
        src.getPixels(a, 0, w, 0, 0, w, h)
        if (src !== toTransform) src.recycle()
        boxBlur(a, b, w, h, radius = 10)
        boxBlur(b, a, w, h, radius = 10)
        out.setPixels(a, 0, w, 0, 0, w, h)
        return out
    }

    private fun boxBlur(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
        val tmp = IntArray(w * h)
        val div = radius * 2 + 1
        for (y in 0 until h) {
            val row = y * w
            var sa = 0; var sr = 0; var sg = 0; var sb = 0
            for (k in -radius..radius) {
                val c = src[row + k.coerceIn(0, w - 1)]
                sa += (c ushr 24) and 0xff; sr += (c ushr 16) and 0xff; sg += (c ushr 8) and 0xff; sb += c and 0xff
            }
            for (x in 0 until w) {
                var sa = 0; var sr = 0; var sg = 0; var sb = 0
                for (k in -radius..radius) {
                    val c = src[row + k.coerceIn(0, w - 1)]
                    sa += (c ushr 24) and 0xff; sr += (c ushr 16) and 0xff; sg += (c ushr 8) and 0xff; sb += c and 0xff
                }
                tmp[row + x] = ((sa / div) shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
            }
            for (x in 0 until w) {
                var sa = 0; var sr = 0; var sg = 0; var sb = 0
                for (k in -radius..radius) {
                    val c = tmp[row + k.coerceIn(0, w - 1)]
                    sa += (c ushr 24) and 0xff; sr += (c ushr 16) and 0xff; sg += (c ushr 8) and 0xff; sb += c and 0xff
                }
                tmp[row + x] = ((sa / div) shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
            }
        }
    }
}
