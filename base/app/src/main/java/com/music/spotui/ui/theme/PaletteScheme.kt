/*
 * SUNAA (2026), transplanted into SUNAA.
 * Original GPL-3.0 source attribution is preserved in THIRD_PARTY_NOTICES.md (in the SUNAA source).
 * This file contains SUNAA modifications.
 * SUNAA is a fork of Myspoti (https://github.com/kota-zo/myspoti), GPL-3.0.
 */
package com.music.spotui.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.kyant.m3color.hct.Hct
import com.kyant.m3color.scheme.SchemeMonochrome
import com.kyant.m3color.scheme.SchemeNeutral
import com.kyant.m3color.scheme.SchemeTonalSpot

// SUNAA's scheme generation (ui/theme/Theme.kt): each seed slot gets its own
// Material scheme, chosen by the seed's chroma, and the slots are merged.
private fun m3Scheme(seedColor: Color, isDark: Boolean, contrastLevel: Double) =
    Hct.fromInt(seedColor.toArgb()).let { hct ->
        when {
            hct.chroma < 4.0 -> SchemeMonochrome(hct, isDark, contrastLevel)
            hct.chroma < 12.0 -> SchemeNeutral(hct, isDark, contrastLevel)
            else -> SchemeTonalSpot(hct, isDark, contrastLevel)
        }
    }

private fun Int.toComposeColor(): Color = Color(this.toLong() and 0xFFFFFFFFL)

fun paletteColorScheme(palette: ThemeSeedPalette, isDark: Boolean = true): ColorScheme {
    val primaryScheme = m3Scheme(palette.primary, isDark, 0.0)
    val secondaryScheme = m3Scheme(palette.secondary, isDark, 0.0)
    val tertiaryScheme = m3Scheme(palette.tertiary, isDark, 0.0)
    val neutralScheme = m3Scheme(palette.neutral, isDark, 0.0)

    return ColorScheme(
        primary = primaryScheme.primary.toComposeColor(),
        onPrimary = primaryScheme.onPrimary.toComposeColor(),
        primaryContainer = primaryScheme.primaryContainer.toComposeColor(),
        onPrimaryContainer = primaryScheme.onPrimaryContainer.toComposeColor(),
        inversePrimary = primaryScheme.inversePrimary.toComposeColor(),
        secondary = secondaryScheme.primary.toComposeColor(),
        onSecondary = secondaryScheme.onPrimary.toComposeColor(),
        secondaryContainer = secondaryScheme.primaryContainer.toComposeColor(),
        onSecondaryContainer = secondaryScheme.onPrimaryContainer.toComposeColor(),
        tertiary = tertiaryScheme.primary.toComposeColor(),
        onTertiary = tertiaryScheme.onPrimary.toComposeColor(),
        tertiaryContainer = tertiaryScheme.primaryContainer.toComposeColor(),
        onTertiaryContainer = tertiaryScheme.onPrimaryContainer.toComposeColor(),
        background = neutralScheme.background.toComposeColor(),
        onBackground = neutralScheme.onBackground.toComposeColor(),
        surface = neutralScheme.surface.toComposeColor(),
        onSurface = neutralScheme.onSurface.toComposeColor(),
        surfaceVariant = neutralScheme.surfaceVariant.toComposeColor(),
        onSurfaceVariant = neutralScheme.onSurfaceVariant.toComposeColor(),
        inverseSurface = neutralScheme.inverseSurface.toComposeColor(),
        inverseOnSurface = neutralScheme.inverseOnSurface.toComposeColor(),
        surfaceBright = neutralScheme.surfaceBright.toComposeColor(),
        surfaceDim = neutralScheme.surfaceDim.toComposeColor(),
        surfaceContainer = neutralScheme.surfaceContainer.toComposeColor(),
        surfaceContainerLow = neutralScheme.surfaceContainerLow.toComposeColor(),
        surfaceContainerLowest = neutralScheme.surfaceContainerLowest.toComposeColor(),
        surfaceContainerHigh = neutralScheme.surfaceContainerHigh.toComposeColor(),
        surfaceContainerHighest = neutralScheme.surfaceContainerHighest.toComposeColor(),
        outline = neutralScheme.outline.toComposeColor(),
        outlineVariant = neutralScheme.outlineVariant.toComposeColor(),
        error = primaryScheme.error.toComposeColor(),
        onError = primaryScheme.onError.toComposeColor(),
        errorContainer = primaryScheme.errorContainer.toComposeColor(),
        onErrorContainer = primaryScheme.onErrorContainer.toComposeColor(),
        scrim = neutralScheme.scrim.toComposeColor(),
        surfaceTint = primaryScheme.surfaceTint.toComposeColor(),
    )
}

fun ColorScheme.pureBlack(apply: Boolean) =
    if (apply) copy(surface = Color.Black, background = Color.Black) else this

// SUNAA animates every colour of the scheme at once on a short spring, so a
// new palette fades the whole app over instead of jumping.
@Composable
fun animatePaletteColorScheme(target: ColorScheme): ColorScheme {
    val spec = spring<Color>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
    @Composable fun anim(c: Color, label: String) = animateColorAsState(c, spec, label = label).value
    return ColorScheme(
        primary = anim(target.primary, "primary"), onPrimary = anim(target.onPrimary, "onPrimary"),
        primaryContainer = anim(target.primaryContainer, "primaryContainer"),
        onPrimaryContainer = anim(target.onPrimaryContainer, "onPrimaryContainer"),
        inversePrimary = anim(target.inversePrimary, "inversePrimary"),
        secondary = anim(target.secondary, "secondary"), onSecondary = anim(target.onSecondary, "onSecondary"),
        secondaryContainer = anim(target.secondaryContainer, "secondaryContainer"),
        onSecondaryContainer = anim(target.onSecondaryContainer, "onSecondaryContainer"),
        tertiary = anim(target.tertiary, "tertiary"), onTertiary = anim(target.onTertiary, "onTertiary"),
        tertiaryContainer = anim(target.tertiaryContainer, "tertiaryContainer"),
        onTertiaryContainer = anim(target.onTertiaryContainer, "onTertiaryContainer"),
        background = anim(target.background, "background"), onBackground = anim(target.onBackground, "onBackground"),
        surface = anim(target.surface, "surface"), onSurface = anim(target.onSurface, "onSurface"),
        surfaceVariant = anim(target.surfaceVariant, "surfaceVariant"),
        onSurfaceVariant = anim(target.onSurfaceVariant, "onSurfaceVariant"),
        surfaceTint = anim(target.surfaceTint, "surfaceTint"),
        inverseSurface = anim(target.inverseSurface, "inverseSurface"),
        inverseOnSurface = anim(target.inverseOnSurface, "inverseOnSurface"),
        error = anim(target.error, "error"), onError = anim(target.onError, "onError"),
        errorContainer = anim(target.errorContainer, "errorContainer"),
        onErrorContainer = anim(target.onErrorContainer, "onErrorContainer"),
        outline = anim(target.outline, "outline"), outlineVariant = anim(target.outlineVariant, "outlineVariant"),
        scrim = anim(target.scrim, "scrim"),
        surfaceBright = anim(target.surfaceBright, "surfaceBright"), surfaceDim = anim(target.surfaceDim, "surfaceDim"),
        surfaceContainer = anim(target.surfaceContainer, "surfaceContainer"),
        surfaceContainerLow = anim(target.surfaceContainerLow, "surfaceContainerLow"),
        surfaceContainerLowest = anim(target.surfaceContainerLowest, "surfaceContainerLowest"),
        surfaceContainerHigh = anim(target.surfaceContainerHigh, "surfaceContainerHigh"),
        surfaceContainerHighest = anim(target.surfaceContainerHighest, "surfaceContainerHighest"),
    )
}
