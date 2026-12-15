/*
 * SUNAA (2026), transplanted into SUNAA.
 * Original GPL-3.0 source attribution is preserved in THIRD_PARTY_NOTICES.md (in the SUNAA source).
 * Source: SUNAA ui/player/PlayerComponents.kt (StyledPlaybackSlider), ui/component/PlayerSlider.kt
 * (PlayerSliderTrack), ui/theme/PlayerSliderColors.kt, ui/player/PlayerReferenceSliders.kt
 * (SpatialFlowSlider, EditorialSlider) and ui/player/SliderHaptics.kt.
 *
 * Its slider styles drawn on SUNAA: the M3 Slider (Standard, Thick, Simple), the squiggle
 * (Wavy, Circular), the wavy progress (Editorial) and SpatialFlow are redrawn here with one
 * gesture loop, so the playhead can be read per frame and every style shares SUNAA's 50-step
 * haptic tick. Sizes, alphas and the wave are SUNAA's. The squiggles library is not added as a
 * dependency: the same sine track is drawn directly.
 */
package com.music.spotui.ui.look

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.spotui.data.preferences.SliderStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** SUNAA's SpatialFlow tick: one buzz per 1/50th of the bar. */
private class SliderTicker {
    private var last = -1

    fun changed(fraction: Float): Boolean {
        if (!fraction.isFinite()) return false
        val step = (fraction.coerceIn(0f, 1f) * 50f).roundToInt()
        if (step == last) return false
        last = step
        return true
    }

    fun finish() { last = -1 }
}

/**
 * The seek bar in SUNAA's style [style]. 0..1 fraction; [value] is read at draw, so the playhead
 * moves without recomposing the player. A tap or a drag seeks; a tick sounds every 1/50th.
 */
@Composable
fun StyledPlaybackSlider(
    style: SliderStyle,
    value: () -> Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    activeColor: Color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val change by rememberUpdatedState(onValueChange)
    val finished by rememberUpdatedState(onValueChangeFinished)
    val haptics = LocalHapticFeedback.current
    val ticker = remember { SliderTicker() }
    val interaction = remember { MutableInteractionSource() }
    val dragged by interaction.collectIsDraggedAsState()
    var dragging by remember { mutableStateOf(false) }
    val touchHeight = touchHeightOf(style)
    val tick = remember(haptics) {
        { runCatching { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick) } }
    }
    // SpatialFlow's travelling wave: only while playing, and only read in the draw.
    val phase = remember { Animatable(0f) }
    LaunchedEffect(style, isPlaying) {
        if (style != SliderStyle.SPATIAL_FLOW || !isPlaying) return@LaunchedEffect
        val full = (2 * PI).toFloat()
        while (true) {
            val start = phase.value % full
            phase.snapTo(start)
            phase.animateTo(start + full, tween(2200, easing = LinearEasing))
        }
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(touchHeight)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    dragging = true
                    val f0 = (down.position.x / size.width).coerceIn(0f, 1f)
                    if (ticker.changed(f0)) tick()
                    change(f0)
                    while (true) {
                        val event = awaitPointerEvent()
                        val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!pointer.pressed) { pointer.consume(); break }
                        if (pointer.positionChanged()) {
                            val f = (pointer.position.x / size.width).coerceIn(0f, 1f)
                            if (ticker.changed(f)) tick()
                            change(f)
                            pointer.consume()
                        }
                    }
                    dragging = false
                    ticker.finish()
                    finished()
                }
            },
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxWidth().height(drawHeightOf(style))) {
            val f = value().coerceIn(0f, 1f)
            val playing = isPlaying && !dragging && !dragged
            when (style) {
                SliderStyle.STANDARD -> drawStandard(f, activeColor, dragging || dragged)
                SliderStyle.WAVY -> drawSquiggle(f, activeColor, playing, Color.White.copy(alpha = 0.15f))
                SliderStyle.CIRCULAR -> drawSquiggle(f, activeColor, playing, Color.White.copy(alpha = 0.15f), thumb = true)
                SliderStyle.THICK -> drawThick(f, activeColor)
                SliderStyle.SIMPLE -> drawSimple(f, activeColor)
                SliderStyle.EDITORIAL -> drawEditorial(f, activeColor, playing)
                SliderStyle.SPATIAL_FLOW -> drawSpatialFlow(f, activeColor, playing, dragging || dragged, phase.value)
                SliderStyle.DEFAULT -> drawStandard(f, activeColor, dragging || dragged)
            }
        }
    }
}

private fun touchHeightOf(style: SliderStyle): Dp = when (style) {
    SliderStyle.SPATIAL_FLOW -> 44.dp
    SliderStyle.THICK -> 40.dp
    else -> 34.dp
}

private fun drawHeightOf(style: SliderStyle): Dp = when (style) {
    SliderStyle.THICK -> 12.dp
    SliderStyle.EDITORIAL -> 14.dp
    SliderStyle.SPATIAL_FLOW -> 24.dp
    else -> 20.dp
}

/** SUNAA Standard: M3 track, 20.dp thumb, inactive white at 0.15. */
private fun DrawScope.drawStandard(f: Float, active: Color, pressed: Boolean) {
    val track = 5.dp.toPx()
    val thumb = (if (pressed) 22.dp else 20.dp).toPx()
    val cy = size.height / 2f
    val r = CornerRadius(track / 2f)
    drawRoundRect(Color.White.copy(alpha = 0.15f), Offset(0f, cy - track / 2f), Size(size.width, track), r)
    if (f > 0f) drawRoundRect(active, Offset(0f, cy - track / 2f), Size(size.width * f, track), r)
    drawCircle(active, thumb / 2f, Offset(thumb / 2f + (size.width - thumb) * f, cy))
}

/** SUNAA Thick: a 12.dp capsule, no thumb. */
private fun DrawScope.drawThick(f: Float, active: Color) {
    val track = 12.dp.toPx()
    val cy = size.height / 2f
    val r = CornerRadius(track / 2f)
    drawRoundRect(Color.White.copy(alpha = 0.2f), Offset(0f, cy - track / 2f), Size(size.width, track), r)
    if (f > 0f) drawRoundRect(active, Offset(0f, cy - track / 2f), Size(size.width * f, track), r)
}

/** SUNAA Simple: a 3.dp hairline, no thumb. */
private fun DrawScope.drawSimple(f: Float, active: Color) {
    val track = 3.dp.toPx()
    val cy = size.height / 2f
    val r = CornerRadius(track / 2f)
    drawRoundRect(Color.White.copy(alpha = 0.1f), Offset(0f, cy - track / 2f), Size(size.width, track), r)
    if (f > 0f) drawRoundRect(active.copy(alpha = 0.8f), Offset(0f, cy - track / 2f), Size(size.width * f, track), r)
}

/**
 * SUNAA Wavy / Circular: the squiggles track (6.dp stroke, 2.dp amplitude while playing, flat
 * otherwise). Circular adds the round handle the squiggles slider carries.
 */
private fun DrawScope.drawSquiggle(f: Float, active: Color, playing: Boolean, inactive: Color, thumb: Boolean = false) {
    val stroke = 6.dp.toPx()
    val amp = if (playing) 2.dp.toPx() else 0f
    val cy = size.height / 2f
    val end = size.width * f
    val lineY = { x: Float -> cy + amp * sin((x / 24.dp.toPx()) * 2f * PI.toFloat()) }

    // Inactive: a straight line, as the squiggles library draws it.
    drawLine(inactive, Offset(0f, cy), Offset(size.width, cy), stroke, StrokeCap.Round)
    if (end > 0f) {
        if (amp <= 0.01f) {
            drawLine(active, Offset(0f, cy), Offset(end, cy), stroke, StrokeCap.Round)
        } else {
            val path = Path()
            val step = 1.5f
            var x = 0f
            path.moveTo(0f, lineY(0f))
            while (x < end) {
                x = (x + step).coerceAtMost(end)
                path.lineTo(x, lineY(x))
            }
            drawPath(path, active, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
    if (thumb) {
        drawCircle(active, 9.dp.toPx() / 2f, Offset(9.dp.toPx() / 2f + (size.width - 9.dp.toPx()) * f, cy))
    }
}

/** SUNAA Editorial: the wavy progress indicator, 4.dp stroke, a 2.dp wave while playing. */
private fun DrawScope.drawEditorial(f: Float, active: Color, playing: Boolean) {
    val stroke = 4.dp.toPx()
    val cy = size.height / 2f
    val amp = if (playing) 1.6.dp.toPx() else 0f
    drawLine(active.copy(alpha = 0.35f), Offset(0f, cy), Offset(size.width, cy), stroke, StrokeCap.Round)
    val end = size.width * f
    if (end > 0f) {
        if (amp <= 0.01f) {
            drawLine(active, Offset(0f, cy), Offset(end, cy), stroke, StrokeCap.Round)
        } else {
            val path = Path()
            val wavelength = 22.dp.toPx()
            val step = 1.5f
            var x = 0f
            path.moveTo(0f, cy)
            while (x < end) {
                x = (x + step).coerceAtMost(end)
                path.lineTo(x, cy + amp * sin(x / wavelength * 2f * PI.toFloat()))
            }
            drawPath(path, active, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/**
 * SpatialFlow's own draw: a tapered wave on the played part with a spatial gradient, the rest of
 * the track hidden, and a thumb that morphs to a bar while held. [phase] shifts the wave.
 */
private fun DrawScope.drawSpatialFlow(f: Float, active: Color, playing: Boolean, pressed: Boolean, phase: Float) {
    val track = 4.dp.toPx()
    val thumbR = 10.dp.toPx()
    val thumbLine = 20.dp.toPx()
    val cy = size.height / 2f
    val start = thumbR
    val endTrack = size.width - thumbR
    val width = (endTrack - start).coerceAtLeast(0f)
    val currentEnd = start + width * f
    val amp = if (playing) 2.5.dp.toPx() else 0f
    val gap = 4.dp.toPx()

    if (currentEnd < endTrack) {
        drawLine(Color.White.copy(alpha = 0.22f), Offset(currentEnd, cy), Offset(endTrack, cy), track, StrokeCap.Round)
    }

    if (f > 0f) {
        val visualEnd = currentEnd - gap * (if (pressed) 1f else 0f)
        val gradient = Brush.linearGradient(
            listOf(active.copy(alpha = 0.35f), active),
            start = Offset(start, cy),
            end = Offset(visualEnd.coerceAtLeast(start), cy),
        )
        if (amp > 0.01f) {
            val path = Path()
            val wavelength = 48.dp.toPx()
            val freq = (2f * PI / wavelength).toFloat()
            val taperDist = 64.dp.toPx()
            val step = 2f
            var x = start
            path.moveTo(x, cy)
            while (x < visualEnd) {
                x = (x + step).coerceAtMost(visualEnd)
                val taper = ((x - start) / taperDist).coerceIn(0f, 1f)
                path.lineTo(x, cy + amp * taper * sin(freq * x + phase))
            }
            drawPath(path, gradient, style = Stroke(width = track, cap = StrokeCap.Round, join = StrokeJoin.Round))
        } else if (visualEnd > start) {
            drawLine(gradient, Offset(start, cy), Offset(visualEnd, cy), track, StrokeCap.Round)
        }
    }

    val centerX = start + width * f
    val w = thumbR * 2 + (thumbLine * 1.2f - thumbR * 2) * if (pressed) 1f else 0f
    val h = thumbR * 2 + (thumbLine - thumbR * 2) * if (pressed) 1f else 0f
    drawRoundRect(
        active,
        Offset(centerX - w / 2f, cy - h / 2f),
        Size(w, h),
        CornerRadius(w / 2f),
    )
}

// (end of file)
/**
 * The live preview in the settings page, as SUNAA's SliderStyleOptionCard: a bar you can drag,
 * at half way, moving as if a song played.
 */
@Composable
fun SliderStylePreview(
    style: SliderStyle,
    activeColor: Color,
    modifier: Modifier = Modifier,
) {
    var value by remember(style) { mutableStateOf(0.5f) }
    var held by remember(style) { mutableStateOf(false) }
    val moving = remember { Animatable(0.5f) }
    LaunchedEffect(style, held) {
        if (held) return@LaunchedEffect
        moving.snapTo(value)
        while (true) {
            moving.animateTo(0.92f, tween(2600, easing = LinearEasing))
            moving.snapTo(0.08f)
        }
    }
    val shown by rememberUpdatedState(if (held) value else moving.value)
    StyledPlaybackSlider(
        style = style,
        value = { shown },
        onValueChange = { held = true; value = it },
        onValueChangeFinished = { held = false },
        activeColor = activeColor,
        isPlaying = true,
        modifier = modifier,
    )
}

