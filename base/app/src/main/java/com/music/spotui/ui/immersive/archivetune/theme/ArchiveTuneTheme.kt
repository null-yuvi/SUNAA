/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Transplanted into SUNAA from commit 2973fbb (the theme wrapper the settings screens expect).
 * Adapted for SUNAA: the Material scheme is built from the Immersive tokens (black page, Inter,
 * the accent of the playing row) instead of ArchiveTune's own dynamic scheme, and the reduce-motion
 * setting of SUNAA fills LocalAnimationsDisabled.
 */

package com.music.spotui.ui.immersive.archivetune.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Modifier
import com.music.spotui.ui.immersive.Immersive
import com.music.spotui.ui.look.ImmersiveSans
import com.music.spotui.ui.look.rememberReduceMotion

/**
 * ArchiveTune's screens read two app-wide values that SUNAA keeps elsewhere: whether motion is
 * off (its own `LocalAnimationsDisabled`), filled here from SUNAA's reduce-motion setting.
 */
val LocalAnimationsDisabled = staticCompositionLocalOf { false }

/** The scheme the transplanted screens draw with: the Immersive page, raised rows and accent. */
@Composable
private fun archiveTuneColorScheme() = darkColorScheme(
    primary = Immersive.Accent,
    onPrimary = Color.Black,
    primaryContainer = Immersive.Raised,
    onPrimaryContainer = Immersive.Text,
    secondary = Immersive.Accent,
    onSecondary = Color.Black,
    secondaryContainer = Immersive.Raised,
    onSecondaryContainer = Immersive.Text,
    tertiary = Immersive.Accent,
    onTertiary = Color.Black,
    tertiaryContainer = Immersive.Raised,
    onTertiaryContainer = Immersive.Text,
    background = Immersive.Page,
    onBackground = Immersive.Text,
    surface = Immersive.Page,
    onSurface = Immersive.Text,
    surfaceVariant = Immersive.Raised,
    onSurfaceVariant = Immersive.TextSecondary,
    surfaceTint = Immersive.Accent,
    surfaceBright = Immersive.Raised,
    surfaceDim = Immersive.Page,
    surfaceContainerLowest = Immersive.Page,
    surfaceContainerLow = Immersive.Raised,
    surfaceContainer = Immersive.Raised,
    surfaceContainerHigh = Immersive.Raised,
    surfaceContainerHighest = Immersive.Raised,
    inverseSurface = Immersive.Text,
    inverseOnSurface = Immersive.Page,
    outline = Immersive.Separator,
    outlineVariant = Immersive.Separator,
    error = Immersive.Destructive,
    onError = Color.White,
)

/** Corner radii in the shape of the Immersive cards, so the hub reads as the same app. */
private val archiveTuneShapes = Shapes().copy(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

/**
 * Inter, the Immersive font, for every Material style. Material 3 1.5.0-beta02 has no
 * `Typography(defaultFontFamily)` overload, so each style takes the family explicitly (the
 * emphasized styles included: the hub's headings use them).
 */
@Composable
private fun archiveTuneTypography(): Typography {
    val d = Typography()
    fun s(style: androidx.compose.ui.text.TextStyle) = style.copy(fontFamily = ImmersiveSans)
    return d.copy(
        displayLarge = s(d.displayLarge),
        displayMedium = s(d.displayMedium),
        displaySmall = s(d.displaySmall),
        headlineLarge = s(d.headlineLarge),
        headlineMedium = s(d.headlineMedium),
        headlineSmall = s(d.headlineSmall),
        titleLarge = s(d.titleLarge),
        titleMedium = s(d.titleMedium),
        titleSmall = s(d.titleSmall),
        bodyLarge = s(d.bodyLarge),
        bodyMedium = s(d.bodyMedium),
        bodySmall = s(d.bodySmall),
        labelLarge = s(d.labelLarge),
        labelMedium = s(d.labelMedium),
        labelSmall = s(d.labelSmall),
        displayLargeEmphasized = s(d.displayLargeEmphasized),
        displayMediumEmphasized = s(d.displayMediumEmphasized),
        displaySmallEmphasized = s(d.displaySmallEmphasized),
        headlineLargeEmphasized = s(d.headlineLargeEmphasized),
        headlineMediumEmphasized = s(d.headlineMediumEmphasized),
        headlineSmallEmphasized = s(d.headlineSmallEmphasized),
        titleLargeEmphasized = s(d.titleLargeEmphasized),
        titleMediumEmphasized = s(d.titleMediumEmphasized),
        titleSmallEmphasized = s(d.titleSmallEmphasized),
        bodyLargeEmphasized = s(d.bodyLargeEmphasized),
        bodyMediumEmphasized = s(d.bodyMediumEmphasized),
        bodySmallEmphasized = s(d.bodySmallEmphasized),
        labelLargeEmphasized = s(d.labelLargeEmphasized),
        labelMediumEmphasized = s(d.labelMediumEmphasized),
        labelSmallEmphasized = s(d.labelSmallEmphasized),
    )
}

/**
 * Wraps a transplanted ArchiveTune screen: the Material scheme, type and shapes it expects, and
 * the reduce-motion flag. Nested inside SUNAA's own theme on purpose, so nothing outside the
 * Immersive ArchiveTune screens changes.
 */
@Composable
fun ArchiveTuneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = archiveTuneColorScheme(),
        typography = archiveTuneTypography(),
        shapes = archiveTuneShapes,
    ) {
        CompositionLocalProvider(
            LocalAnimationsDisabled provides rememberReduceMotion(),
            content = content,
        )
    }
}

/**
 * The image loader of the transplanted screens. ArchiveTune draws with Coil; SUNAA ships Glide,
 * so every cover and avatar of the transplant goes through this one function instead.
 */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun ArchiveTuneImage(
    url: String?,
    contentDescription: String?,
    contentScale: ContentScale,
    modifier: Modifier = Modifier,
) {
    if (url.isNullOrBlank()) return
    GlideImage(
        model = url,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
    )
}
