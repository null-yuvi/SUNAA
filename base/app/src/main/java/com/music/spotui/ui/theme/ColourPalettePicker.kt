/*
 * SUNAA (2026), transplanted into SUNAA.
 * Original GPL-3.0 source attribution is preserved in THIRD_PARTY_NOTICES.md (in the SUNAA source).
 * This file contains SUNAA modifications: the preview card, the palette carousel and the dots,
 * from SUNAA's PalettePickerScreen.kt, drawn without its Scaffold/FABs so both looks host it.
 * SUNAA is a fork of Myspoti (https://github.com/kota-zo/myspoti), GPL-3.0.
 */
package com.music.spotui.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.myspoti.engine.R
import com.music.spotui.data.preferences.ColourPalettePref

/** The shared picker body: SUNAA's preview card over its palette carousel. Writes [ColourPalettePref]. */
@Composable
fun ColourPalettePicker() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val selected = ColourPalettePref.palette ?: ThemePalettes.Default
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(16.dp))
        ThemePreviewCard(palette = selected, isDarkTheme = true, modifier = Modifier.padding(horizontal = 24.dp))
        Spacer(Modifier.height(16.dp))
        // SUNAA has no "off" here (its Default is a palette); ours also offers the app default.
        Row(
            Modifier.fillMaxWidth().clickable { ColourPalettePref.set(ctx, null) }.padding(horizontal = 24.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val on = ColourPalettePref.palette == null
            Box(
                Modifier.size(24.dp).clip(CircleShape).border(2.dp, if (on) selected.primary else Color(0xFF727272), CircleShape),
                contentAlignment = Alignment.Center,
            ) { if (on) Icon(Icons.Filled.Check, null, tint = selected.primary, modifier = Modifier.size(14.dp)) }
            Text(
                stringResource(R.string.palette_use_default),
                color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        ColourPaletteSelector(
            palettes = ThemePalettes.allPalettes,
            selectedPalette = selected,
            onPaletteSelected = { p ->
                ColourPalettePref.set(ctx, p.id)
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun ThemePreviewCard(palette: ThemePalette, isDarkTheme: Boolean, modifier: Modifier = Modifier) {
    val animatedPrimary by animateColorAsState(palette.primary, tween(500, easing = FastOutSlowInEasing), label = "primaryColor")
    val animatedSecondary by animateColorAsState(palette.secondary, tween(500, easing = FastOutSlowInEasing), label = "secondaryColor")
    val animatedTertiary by animateColorAsState(palette.tertiary, tween(500, easing = FastOutSlowInEasing), label = "tertiaryColor")
    val animatedNeutral by animateColorAsState(palette.neutral, tween(500, easing = FastOutSlowInEasing), label = "neutralColor")
    val backgroundColor = if (isDarkTheme) Color(0xFF1C1C1E) else animatedTertiary.copy(alpha = 0.3f)

    Card(
        modifier = modifier.fillMaxWidth().height(280.dp).shadow(16.dp, RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
    ) {
        Box(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxSize()) {
                val brush = Brush.radialGradient(
                    colors = listOf(animatedPrimary.copy(alpha = 0.3f), Color.Transparent),
                    center = Offset(size.width * 0.7f, size.height * 0.3f),
                    radius = size.width * 0.8f,
                )
                drawRect(brush = brush)
            }
            Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Card(
                        modifier = Modifier.width(140.dp).height(100.dp),
                        colors = CardDefaults.cardColors(containerColor = animatedPrimary.copy(alpha = 0.15f)),
                    ) {
                        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Box(
                                Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(
                                    Brush.linearGradient(listOf(animatedPrimary, animatedSecondary)),
                                ),
                            )
                            Box(
                                Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(animatedNeutral.copy(alpha = 0.3f)),
                            ) {
                                Box(Modifier.fillMaxWidth(0.6f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(animatedPrimary))
                            }
                        }
                    }
                    Box(
                        Modifier.size(56.dp).shadow(8.dp, CircleShape).clip(CircleShape).background(animatedPrimary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.PlayArrow, null, tint = palette.onPrimary, modifier = Modifier.size(28.dp))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    listOf(animatedPrimary to 48.dp, animatedSecondary to 36.dp, animatedTertiary to 28.dp)
                        .forEachIndexed { index, (color, size) ->
                            Box(
                                Modifier.offset(x = (-12 * index).dp).size(size).shadow(4.dp, CircleShape)
                                    .clip(CircleShape).background(color).border(2.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                            )
                        }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(animatedPrimary, animatedSecondary, animatedNeutral).forEach { color ->
                        Box(
                            Modifier.height(32.dp).width(72.dp).clip(RoundedCornerShape(16.dp))
                                .background(color.copy(alpha = 0.2f)).border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(color))
                        }
                    }
                }
            }
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                shape = RoundedCornerShape(12.dp), color = animatedPrimary, shadowElevation = 4.dp,
            ) {
                Text(
                    stringResource(palette.nameResId), style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold, color = palette.onPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun ColourPaletteSelector(palettes: List<ThemePalette>, selectedPalette: ThemePalette, onPaletteSelected: (ThemePalette) -> Unit, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    val selectedIndex = palettes.indexOf(selectedPalette)
    val totalDots = (palettes.size + 3) / 4
    val currentPage by remember { derivedStateOf { listState.firstVisibleItemIndex / 4 } }
    var stableCurrentPage by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(currentPage) { kotlinx.coroutines.delay(50); stableCurrentPage = currentPage }
    LaunchedEffect(selectedIndex) { if (selectedIndex >= 0) listState.animateScrollToItem(selectedIndex, -100) }

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        LazyRow(
            state = listState, modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(palettes) { palette -> PaletteCard(palette, palette.id == selectedPalette.id) { onPaletteSelected(palette) } }
        }
        Spacer(Modifier.height(16.dp))
        CarouselDotsIndicator(totalDots, stableCurrentPage, selectedPalette.primary, Modifier.padding(horizontal = 24.dp))
    }
}

@Composable
private fun CarouselDotsIndicator(totalDots: Int, currentPage: Int, selectedColor: Color, modifier: Modifier = Modifier) {
    val fixed = 10.dp
    Row(modifier.height(fixed), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        repeat(totalDots) { index ->
            val isSelected = index == currentPage
            val dotSize by animateDpAsState(if (isSelected) 8.dp else 4.dp, tween(200), label = "dotSize")
            val dotColor by animateColorAsState(if (isSelected) selectedColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f), tween(200), label = "dotColor")
            Box(Modifier.padding(horizontal = 2.dp).size(fixed), contentAlignment = Alignment.Center) {
                Box(Modifier.size(dotSize).clip(CircleShape).background(dotColor))
            }
        }
    }
}

@Composable
private fun PaletteCard(palette: ThemePalette, isSelected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(
        if (isSelected) 1.05f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow), label = "scaleAnimation",
    )
    val borderWidth by animateDpAsState(if (isSelected) 2.dp else 0.dp, tween(200), label = "borderAnimation")
    val borderColor by animateColorAsState(if (isSelected) palette.primary else Color.Transparent, tween(300), label = "borderColorAnimation")
    Card(
        modifier = Modifier.size(80.dp).scale(scale).border(borderWidth, borderColor, RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(56.dp)) {
                val center = Offset(size.width / 2, size.height / 2)
                drawArc(palette.primary, -90f, 180f, true, Offset.Zero, size)
                drawArc(palette.primary.copy(alpha = 0.4f), 90f, 90f, true, Offset.Zero, size)
                drawArc(palette.primary.copy(alpha = 0.2f), 180f, 90f, true, Offset.Zero, size)
            }
            if (isSelected) {
                Box(
                    Modifier.size(24.dp).shadow(2.dp, CircleShape).clip(CircleShape).background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Check, null, tint = palette.primary, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
